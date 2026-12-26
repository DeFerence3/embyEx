# MVVM and clean architecture rules

These rules apply to new and changed features in `:shared` and `:coreui`. They expand AGENTS.md §6 and §8, which win when the two disagree. The Android architecture guide is the source; where this repository names things differently, the repository's names are used.

## Layers

```
UI (Compose)  →  ViewModel  →  domain contracts and models  ←  data implementations
```

| Layer | Where | May depend on | Must not depend on |
|---|---|---|---|
| UI | `ui/screens/<feature>/`, `ui/core/components/`, `:coreui` | ViewModel state and actions, theme, resources | Repositories, data sources, Koin lookups below the route |
| ViewModel | `ui/screens/<feature>/<Feature>ViewModel.kt` | Domain contracts (repositories, use cases) | Data sources, DAOs, HTTP or plugin clients, `Context`, `Activity`, `Resources`, `Application`, other ViewModels |
| Domain | `domain/model`, `domain/repository` | Kotlin and coroutines only | Compose, Android, Ktor, Room, Koin, AIDL, `:pluginsdk` |
| Data | `data/…`; platform parts in `androidMain`, `jvmMain` and `iosMain` | Domain contracts, transport, storage | UI |

- Platform data code sits behind a common interface, bound by Koin per platform. An example is `PlatformOfflineFileStore.*.kt`.
- **Plugins:**
  - `:pluginsdk` types appear only in `shared/src/androidMain` data code.
  - ViewModels and the domain see app-owned models such as `PluginId`, `Plugin` and `PluginStatus`.

## Screen files

Each screen has this set of files, matching existing screens such as `home` and `settings`:

| File | Role |
|---|---|
| `XxxScreen.kt` | Route. Resolves `koinViewModel()`, collects `state` with `collectAsStateWithLifecycle()`, and passes `state` and `onAction` down |
| `XxxScreenContent` | Stateless content. Renders `state` and forwards user input as actions |
| `XxxViewModel.kt` | `@KoinViewModel`, constructor injection |
| `XxxState.kt` | Immutable data class. Loading, empty, error and content are explicit |
| `XxxAction.kt` | `sealed interface` of user and system actions |
| `XxxUiMapper.kt` | Optional. Domain models to display models |
| `components/` | `internal` pieces of a large screen |

## ViewModel

- **Scope:** one ViewModel per screen or navigation entry. Never scope one to the whole app.
- **State:** expose one `val state: StateFlow<XxxState>`.
  - For simple state, back it with a private `MutableStateFlow` and `asStateFlow()`.
  - For state built from repository streams, use `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.
  - Update with `_state.update { }`, and keep the lambda free of side effects.
- **Actions:** receive input through `fun onAction(action: XxxAction)`. Handle sealed actions exhaustively, without `else`.
- **Coroutines and errors:**
  - Do work in `viewModelScope`.
  - Rethrow `CancellationException`.
  - Turn failures into state. Never turn them into empty or success results.
- **Logic placement:** business logic belongs in repositories or use cases. UI logic belongs in the UI, meaning formatting with resources, navigation, snackbars and focus.
- **No one-off events in new code.** Do not add a `Channel` or `SharedFlow` for messages, errors or navigation.
  - Put the outcome in state.
  - The UI acts on it, then sends an acknowledgement action, for example `HomeAction.DismissNotice`.
  - Existing `events` channels, such as the one in `SignInViewModel`, stay until their screen is reworked (AGENTS §8).
- **Navigation:**
  - When the user starts it, the route receives a callback lambda.
  - When the ViewModel starts it, it sets a state field. The route observes the field, navigates, then acknowledges.

## UI

- **No ViewModels below the route.** Never pass a ViewModel to content or components. Pass state slices and lambdas instead.
- **Element state:** UI element state (expanded, selected tab, scroll) stays in Compose.
  - Use `rememberSaveable` where the state should survive.
  - Reusable components use plain state holders, never ViewModels.
- **Event parameters** are named `on` + verb + target: `onRetryClick`, `onPluginSelected`.
- **Lists:** lazy lists use stable keys and receive callbacks as lambdas.
- **Composition:** no IO or coroutine launches in composition. Use keyed `LaunchedEffect`, `DisposableEffect` and `rememberUpdatedState` as AGENTS §8 describes.

## Domain

- The domain layer is optional. Add a use case only when several ViewModels share logic, or a ViewModel's logic grows too complex.
- A use case:
  - is named `VerbNounUseCase`;
  - exposes `operator fun invoke`;
  - holds no mutable state;
  - is main-safe.
- Do not add pass-through use cases (AGENTS §2).
- Domain contracts describe behaviour in app-owned models, and their failures in existing project types.
- **Catalogue models** (items, streams, people, user data, artwork) carry no server's wire format. Confirmed with the user on 2026-12-21:
  - Kinds are enums and times are `kotlin.time.Duration`; a server's type strings and time units stay in its mapper.
  - Artwork is an `Artwork` value per `ArtworkKind` that gives a URL for a requested width, so screens keep their image sizes without knowing any server's URL scheme.
  - Stored formats don't change with the domain model: the data layer keeps its own storage models, so a model change never needs a Room migration on its own.
  - Features that exist only for one server, such as Emby sign-in, may keep that server's name and models.
- **The active account.** Confirmed with the user on 2026-12-22:
  - ViewModels and composables never read the global `Session` object. They read the active account through the `AccountSession` port (account, signed-in state, local-files mode, address, sign out). The app root injects it at the app boundary.
  - Signing in makes the account active inside the repository: `AuthRepo.signIn` for Emby, `PluginRepository.signIn` for plugins. The ViewModel only reacts to success or failure, so sign-in results never reach the UI.
  - The port exposes data, not labels: screens choose their own text, such as "Local files", from Compose resources.
- **Names.** Confirmed with the user on 2026-12-22:
  - Domain and UI types that every backend shares get neutral names: `MediaItem`, `MediaRepository`, `PlaybackRequest`, `AccountConnection`, `AccountSession`, `UserData`, `Person`, and screens such as `DetailsScreen` and `LibraryScreen`.
  - Code for one server keeps that server's name: Emby's data classes (`RemoteEmbyRepository`, `EmbyDownload*`, the DTOs, `EmbyModelMapper`), Emby sign-in (`EmbySignInScreen`, `EmbyServer`, `EmbyUser`), and the app's own name (`EmbyExApp`, `EmbyExNav`).
  - Player screen types start with `PlayerScreen` (`PlayerScreenState`, `PlayerScreenViewModel`), so none shares a name with `:player`'s `PlayerState`.
  - Where an SDK model has the same name as a domain model, the Android mapper imports the SDK one with an `Sdk` prefix (`MediaItem as SdkMediaItem`).

## Data

- One repository per data type. It is the single source of truth for that data and hides its data sources.
- **Data sources** wrap exactly one source each: network, disk, or a plugin process.
  - Name them by the data and the kind of source (`PluginCatalogRemoteDataSource`), never by the library behind them.
  - Follow the surrounding feature's existing names.
- **Threading:** repositories and data sources are main-safe. Inject dispatchers for blocking work.
- **Returns:** use `suspend` for one result and `Flow` for observations.
- **Models:** expose immutable models, and map transport or storage models at the boundary.
- **Errors and lifetime:**
  - Catch at the boundary and map to domain failures. Rethrow cancellation.
  - Work that must outlive a screen uses an injected application scope.
- **Data-source interfaces stay in the data layer.** An interface that only repositories and other data classes call is `internal`, in the repository's own package. Examples are `HomeLayoutRemote` and `DownloadMediaRequests`. This way no ViewModel can bypass the repository. Existing ports in `domain/repository`, such as `OfflineSyncRemote`, stay where they are. The Koin compiler plugin accepts `internal` `@Single` classes; the build checked this on 2026-12-21.
- **Adding a backend:** use branch by abstraction.
  - First move the Emby-specific code behind an `internal` interface whose only implementation is the Emby code, with no behaviour change.
  - Add the plugin implementation and the routing with the code that first creates a plugin account.

## Plugin feature map

Domain decisions confirmed with the user:
- **Package layout:** plugin domain models live in `domain/model/plugin/`, following the existing per-area packages such as `download` and `home`. `PluginRepository` lives in `domain/repository/`.
- **Identity:** `PluginId` is a value class holding the plugin app's package name, which allows one plugin per app. It is stored with accounts and downloads, so it never changes.
- **Results:** expected outcomes are sealed types (`PluginApprovalResult`, `PluginSignInResult`), not `DataState` strings. ViewModels map each case to a localized message with an exhaustive `when`.
- **Approval:** approving pins only the certificate fingerprint the user was shown. If the installed key changed in the meantime, the result is `CertificateChanged` and nothing is pinned.
- **Status:** `PluginStatus` covers trust and installation only. Connection failures of a running plugin surface as call errors, never as a status.
- **No speculative types:** types like the domain `PluginCapability` are added with the first code that uses them.
- **Routing by account:** code that must tell Emby and plugin accounts apart reads the sealed `AccountConnection` from `DownloadEnvironment.connection` (Emby or Plugin, with the plugin and account ids). There is no separate `AccountBackend` or `ActiveAccount` type (confirmed with the user on 2026-12-21).
- **Activity results stay in the UI:** the sign-in screen's result is an Activity result, so its type belongs to the UI layer, not the domain.

- **UI:** `PluginsScreen` (route), `PluginsScreenContent`, `PluginsViewModel`, `PluginsState` and `PluginsAction` in `ui/screens/plugins/`, plus `components/` for rows and the approval dialog.
- **Repository:** `PluginsViewModel` depends on the domain `PluginRepository`, implemented once in common code by `PluginRepositoryImpl`.
  - It reaches plugins through the `internal` `PluginBackend` data source. `AidlPluginBackend` on Android combines discovery, trust and the connection manager. `NoPluginBackend` on JVM and iOS reports no plugins (confirmed with the user on 2026-12-21).
  - It writes the active account through the `internal` `PluginAccountSession` port, not the `Session` object.
  - Revoking the plugin of the active account also signs out (confirmed with the user on 2026-12-21).
  - Stored plugin server ids are namespaced as `plugin:<package>:<server id>`, so one plugin can never address another's accounts or downloads.
- **Catalogue:** plugin accounts are routed beneath the existing ports (`CatalogRouter : MediaRepository`), so existing ViewModels don't change.
  - `PluginCatalogRepository` applies EmbyEx's defaults for missing features, and `PluginModelMapper` maps SDK models onto the domain models, through `PluginTrustPolicy`.
  - A missing feature without a default is hidden, never shown as empty: without `FAVORITES` the Favorites row is left out of Home (confirmed with the user on 2026-12-21).
  - Plugin events: `PluginEventListener` listens while the app is visible and a plugin account is active. It is started from the app root with the same visibility signal as the reconnect loop (confirmed with the user on 2026-12-22, replacing the 2026-12-21 choice to listen only during playback).
  - `CHANGED` reloads through `MediaRepository.changes`, at most once every 5 seconds. `ACCOUNT_INVALID` expires the account and empties its image access.
- **Playback** (confirmed with the user on 2026-12-22):
  - A `PlaybackRequest` holds its queue, a `PlaybackStream` for the selected item only, and the `AccountConnection` that started it. `MediaRepository.playAt` makes the stream for another item, because a plugin's stream can expire. Emby builds its address locally, so it works as before.
  - Playback calls go to the account that started the request, and fail once another account is active.
  - The resume point goes to the plugin as `startPosition`, a hint: the player seeks to it itself.
  - Stream headers go only to the stream. Artwork headers travel separately (`PlaybackItem.artworkHeaders`, `PlayerSource.artworkHeaders`), because a plugin's artwork can be on another host.
  - Without `PROGRESS`, progress isn't reported and nothing is kept locally, as the plan's feature table says.
- **Home layout:** `HomeLayoutRouter : HomeLayoutRemote` routes beneath `HomeLayoutRepositoryImpl`, which keeps this device's copy, the pending flag and conflict handling for every account.
  - A plugin with `HOME_LAYOUT_SYNC` stores `HomeLayoutCodec.encodeToString`'s string, the format of this device's copy.
  - Without it, `HomeLayoutRemote.isSupported` is false and the repository reports `HomeLayoutSync.DeviceOnly`. The ViewModel shows that even offline, because the capability comes from the plugin, not its server.
- **Images** (confirmed with the user on 2026-12-22):
  - `ImageRequestAuthorizer` in `core/networking` decides each image request's headers by the active `AccountConnection`, on every redirect hop. The Emby token and host rewrite apply only while no plugin account is active.
  - A plugin account's `imageHeaders` go only to its `imageOrigins`. They live in memory only, in `PluginImageAccessStore`, and are refreshed by every account check.
  - Before the first check since the app started, `PluginImageAccessProvider` makes one check, and every image waits for it.
  - `MediaRepository.userImageUrl()` stays a one-shot read. Shell and Settings read it again when `AccountSession.connected` changes.
- **Plugin access:** `AidlPluginBackend` wraps `MediaPluginClient`. It applies EmbyEx's trust policy and maps `sdk.model` types to domain models.
- **Platforms** (confirmed with the user on 2026-12-22): plugins will come to desktop and iOS too, so plugin screens, ViewModels and domain contracts live in commonMain and stay platform-neutral. Only the transport differs per platform: AIDL on Android today. There is no "plugins supported" flag: desktop and iOS show the same Plugins page, with an empty list until they get a host.
- **Starting a plugin sign-in** (confirmed with the user on 2026-12-22):
  - The ViewModel asks `PluginRepository.signInScreen(id)` for a `PluginSignInScreen`. Its `address` means something only to the platform: on Android it is the setup activity's flattened component name. It is returned only for a plugin that is trusted, installed, compatible and still signed with the pinned key.
  - The ViewModel puts the screen in its state. The route opens it with `rememberPluginSignInLauncher` (an `expect` function), acknowledges, and sends back what the screen returned as an action. `PluginSignInOutcome` is a UI type, like the Activity result it comes from.
  - On Android the launcher builds the intent and reads the result with the data layer's `PluginSetupIntents`, so `:pluginsdk` stays out of UI code.
  - When an account is already active, the Plugins page asks first, because the plugin account replaces it and the old account needs a new sign-in.
- **Settings** (confirmed with the user on 2026-12-22):
  - Settings is a list of categories, each opening its own page. It uses Material 3's list-detail pane for Navigation 3, `ListDetailSceneStrategy` from `org.jetbrains.compose.material3.adaptive:adaptive-navigation3` (1.3.0, verified on klibs.io and Maven Central for Android, desktop and both iOS targets). The API is experimental, so every use of it and its opt-in stay in `settings/SettingsPanes.kt`; `EmbyExNav` calls those helpers without opting in.
  - The list is `SettingsScreen` with `listPane` metadata. Each page is a `SettingsPageScreen(page)` entry with `detailPane` metadata and its own route, in its own package under `settings/`.
  - The categories are Home, Plugins, Playback (where the platform has it), Appearance, Server and About. About holds the update check and the beta-updates toggle; there is no separate Updates page. The app version sits centered at the bottom of the list.
  - A page gets a ViewModel only when it has presentation logic: Server (refresh) and About (changelog) do, as do Plugins and Edit Home. Appearance reads the app-wide `SettingsPreferences` in its route, and About sends update actions to the app-wide `AppUpdateVM`, which owns the update dialog.
  - On two panes the detail pane is never empty: when only the list is on the back stack, `SettingsRoute` opens the first category beside it.
  - Grouped cards take their corner shape from `ItemPosition` in `ui/core/components` (`ItemPosition.of(index, lastIndex).shape`). Its `shape` is a getter: a stored property in the sealed base class would be computed while each data object is still being constructed, and `when` would throw.
  - A category row has selection semantics only while a page is shown beside the list, as a navigation drawer item does (`Role.Tab`, so only the open page is announced as selected). On one pane it is a plain button.
  - The theme mode (Light, Dark, System, confirmed with the user on 2026-12-22) is `ThemeMode` in `SettingsPreferences`, saved as `theme_mode` = `light`/`dark`/`system` like erp-frontend-ayurware's. The platform entry points apply it through `isAppInDarkTheme()` instead of `isSystemInDarkTheme()`; the Appearance page picks it with the shared `SettingsChoiceGroup`. erp-frontend-ayurware sets the theme with Koin lookups and custom CompositionLocals inside the theme, which this repository's rules exclude.
  - On Android, `MainActivity` passes the mode to `enableEdgeToEdge` through `SystemBarStyle.auto(detectDarkMode)`, so status-bar icons stay readable when the app's mode differs from the system's. androidx.activity re-runs the first call's styles on every configuration change, so `detectDarkMode` reads the saved mode each time instead of capturing it, and the call is repeated when the mode changes in the app.
  - Choosing a category while a page is shown beside the list replaces that page (`Navigator.replaceTop`) instead of stacking pages. The list’s back button closes Settings together with its page (`Navigator.leave`).
  - Pages also opened from elsewhere keep a plain screen with no pane metadata: `PluginsScreen` from the sign-in screen, `HomeLayoutSettingsScreen` from Home. A detail entry without the list beneath it would show an empty list pane.
  - A page hides its back button while `LocalListDetailSceneScope` is set, meaning it is shown beside the list.
  - Going from two panes to one keeps the page that was shown beside the list on top, even when Settings opened it by itself; Back then returns to the list (confirmed with the user on 2026-12-22).

## Sources

- [Now in Android architecture learning journey](https://github.com/android/nowinandroid/blob/main/docs/ArchitectureLearningJourney.md): each repository has its own models, and repositories are the only access to app data.
- [`SystemBarStyle` reference](https://developer.android.com/reference/kotlin/androidx/activity/SystemBarStyle): `auto(lightScrim, darkScrim, detectDarkMode)`, whose `detectDarkMode` lets an app use its own dark-mode setting. The re-run on configuration changes was read from the androidx.activity 1.13.0 sources (`EdgeToEdge.kt`).
- [`SingleChoiceSegmentedButtonRow` reference](https://developer.android.com/reference/kotlin/androidx/compose/material3/SingleChoiceSegmentedButtonRow.composable): the row for segmented buttons that allow one value, with the matching semantics.
- [Domain modeling with value classes](https://sitharaj88.github.io/android-engineering-curriculum/docs/architecture/domain-modeling) and [type-safe unhappy paths](https://proandroiddev.com/considering-all-unhappy-paths-in-a-type-safe-way-in-modern-android-bc41e9aaa55): typed ids and sealed results. These are community articles, not official guidance.
- [Branch by abstraction](https://martinfowler.com/bliki/BranchByAbstraction.html): put an abstraction in front of the existing implementation, move callers to it, then add the new implementation.
- [Recommendations for Android architecture](https://developer.android.com/topic/architecture/recommendations)
- [UI layer](https://developer.android.com/topic/architecture/ui-layer)
- [State holders and UI state](https://developer.android.com/topic/architecture/ui-layer/stateholders)
- [UI events](https://developer.android.com/topic/architecture/ui-layer/events)
- [Domain layer](https://developer.android.com/topic/architecture/domain-layer)
- [Data layer](https://developer.android.com/topic/architecture/data-layer)
- [Material list-detail recipe for Navigation 3](https://developer.android.com/guide/navigation/navigation-3/recipes/material-listdetail) and the [`ListDetailSceneStrategy` reference](https://developer.android.com/reference/kotlin/androidx/compose/material3/adaptive/navigation3/ListDetailSceneStrategy): list and detail entries are marked with metadata, and the strategy shows them side by side when the window is wide enough.
