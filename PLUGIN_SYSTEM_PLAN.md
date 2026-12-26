# EmbyEx plugin system (Android, AIDL): implementation plan

## Context

EmbyEx only talks to Emby today. The goal is to let separately installed plugin APKs connect EmbyEx to other media servers (Jellyfin, Plex, …). Each plugin is a small Android app that exposes an AIDL bound service. EmbyEx finds it, binds to it, and gets the same features it has with Emby: browsing, playback, progress, favorites, downloads, offline playback and sync, and Home layout sync.

Decisions you made:
- **Third-party ready.** Anyone may write a plugin, so EmbyEx must treat plugin code and data as untrusted.
- **Plugin-owned sign-in.** EmbyEx launches a setup screen inside the plugin. Credentials never leave the plugin.
- **Full parity.** Plugin accounts get everything an Emby account has, downloads and offline included.
- **No reference plugin yet.** This plan builds the host side and the SDK only.
- **Android host first.** Plugins run on Android over AIDL. Their UI and contracts are shared, so desktop and iOS show the same screens with an empty plugin list until they get a host (updated with you on 2026-12-22).
- **Verification is Android-only for now.** New `expect` declarations get iOS and JVM actuals, but those source sets are not compiled or tested in this work. The iOS build already fails on `AppUpdater.ios.kt`, which predates this work.

Your in-progress work: `androidApp/src/main/aidl/app/deference/embcl/IPluginService.aidl` (the IDE template) and `aidl = true` in `androidApp/build.gradle.kts`. The plan moves AIDL into its own module (see Hurdle 1), so both are replaced there.

Observation, not part of this change: the staged `applicationIdSuffix = ".dev"` line sits after the `offlineVerification` line, so it overrides `.offlinecheck`.

---

## Step 0: tooling (runs first after approval)

| What | Why | How |
|---|---|---|
| **Google's official Android skills** (`android/skills`) | Security and quality skills that fit this work: *Android Intent security*, *Audit and fix permission security* (IPC components), *Audit R8 configuration*, *Audit and fix ANRs* (to catch binder calls on the main thread), *Set up Navigation 3* | `claude plugin marketplace add android/skills`, then `claude plugin install android-skills@android-skills`. If the CLI form fails, you run `/plugin marketplace add android/skills` and `/plugin install android-skills@android-skills`. They load in the next session. |
| **klibs.io MCP** | AGENTS.md §5 requires klibs verification before adding a KMP dependency | `claude mcp add --transport http klibs https://api.klibs.io/mcp`. This plan adds no common dependency, so it is only a safeguard. |
| **Already installed, will be used** | JetBrains `kotlin-agent-skills` 1.1.0 plus the kotlinlang MCP and the `kotlin-*` skills | Each checkpoint loads the matching skill: `kotlin-project-feature-implementation`, `kotlin-project-modularization`, `kotlin-platform-kmp-bridges`, `kotlin-data-kmp-data-layer`, `kotlin-ui-compose-multiplatform`, `kotlin-navigation-compose-multiplatform`, and `kotlin-kmp-code-review` after each checkpoint |
| Android CLI | Optional, skipped | Android Studio already covers it, and its `curl … \| bash` binary installer does not run on NixOS without nix-ld or an FHS environment |

No Android architecture skill exists in Google's set. The architecture rules come from AGENTS.md and the `kotlin-*` skills.

---

## What has to change: Emby is built into these places

| Coupling | Where | Why it blocks plugins |
|---|---|---|
| Global `Session` holds only Emby state (URL, token, userId) and builds Emby URLs | `core/session/Session.kt` | No idea of a backend, and no plugin account |
| The domain model builds Emby image URLs | `EmbyItem.imageUrl()` (`/Items/{id}/Images`), `EmbyPerson.kt` | Plugin items need absolute artwork URLs. `artwork` + `useServerArtwork=false` already provide that path. |
| The image HttpClient adds `X-Emby-Token` to **every** request, and `urlInterceptor()` rewrites **every** host to the Emby server | `core/di/NetworkModule.kt` (`image_client`), `core/networking/KtorPlugins.kt` | Plugin images would be sent to the Emby host and would **leak the Emby token** to other origins |
| The player hard-codes the auth header | `ui/screens/player/EmbyPlayerContent.kt:79` (`"X-Emby-Token"`) | Jellyfin and Plex use different headers |
| The playback request carries Emby credentials | `EmbyPlaybackRequest(serverUrl, userId, accessToken)` | Plugin playback needs plugin-supplied headers and a session id |
| Downloads assume an Emby URL plus a token | `DownloadConnection` (requires `accessToken`), `DownloadRequests.kt`, `EmbyDownloadSourceResolver`, `EmbyDownloadTransferEngine`, `EmbyDownloadAssetFetcher`, `EmbyOfflineSyncRemote`, `OfflineServerConnectorImpl` | No plugin path |
| Home layout sync uses Emby DisplayPreferences | `data/repository/home/HomeLayoutRepositoryImpl.kt` | Has to become an optional plugin capability |
| Sign-in uses Emby discovery and auth | `SignInViewModel`, `AuthRepoImpl`, `ServerFinderRepoImpl` | Plugins sign in their own way |

What helps: every ViewModel already depends on the domain interfaces (`EmbyRepository`, `DownloadsRepo`, `HomeLayoutRepository`, `OfflineUiSession`). `EmbyRepositoryImpl` is already an offline decorator around a remote source. If routing is added under those interfaces, **ViewModels need almost no changes**.

**Naming decision:** keep `EmbyItem` and `EmbyRepository` as the app's catalogue model and port in this work. Renaming them to `Media*` is mechanical and is a separate rename-only PR afterwards. Mixing it in would bury the real changes (AGENTS: avoid unrelated rewrites). Superseded on 2026-12-21: the rename became the last commit of checkpoint 4, step 5.

---

## Target architecture

```
UI (Compose, commonMain)     ViewModels inject the same domain ports as today (+ new PluginsViewModel)
        │
Domain (commonMain)          existing ports + NEW: Plugin/PluginStatus, PluginCapability,
        │                    PluginRepository; AccountConnection is sealed (Emby | Plugin)
        │
Data (commonMain)            MediaRepositoryImpl (offline decorator, unchanged role)
                               └─ CatalogRouter : MediaRepository  ← routes by the active account's backend
                                    ├─ RemoteEmbyRepository        (Emby, unchanged)
                                    └─ PluginCatalogRepository ──► PluginBackend (data-source interface, common types)
                             Same pattern for downloads, sync, connection check, layout sync
        │
Data (androidMain)           AidlPluginBackend · PluginConnectionManager · AndroidPluginDiscovery
        │                    AndroidPluginTrust · PluginParcelMapper / PluginInputValidator
        │   Binder IPC (contract from :pluginsdk)
        ▼
Plugin APK (third party)     extends MediaPluginService (SDK) → talks to Jellyfin/Plex itself
```

Layer rules:
- AIDL and `android.*` types appear only in `:pluginsdk` and `shared/src/androidMain`.
- Domain and the common adapters stay pure Kotlin and testable on JVM.
- JVM and iOS bind a "no plugins" implementation.

---

## The plugin contract: new `:pluginsdk` module

**Why a new module:** third-party plugins must compile against the contract, so it has to ship as its own artifact. Also, the `com.android.kotlin.multiplatform.library` plugin used by `:shared` **cannot compile AIDL**. The module is a plain `com.android.library`; AGP 9's built-in Kotlin needs no extra plugin. Catalog additions: `android-library` plugin alias, and `kotlinx-coroutines-android` at the pinned `1.11.0` (Android-only; its version is verified on Maven Central).

**Permanent names** (they become a public API, and renaming them later breaks every plugin):
- Packages:
  - AIDL wire types live under `app.deference.embyex.plugin`, split by kind into `service`, `callback`, `request`, `model` and `enums`.
  - The Kotlin API lives in `app.deference.embyex.plugin.sdk`, with sub-packages `model`, `request`, `client` and `internal`.
- Service action: `app.deference.embyex.plugin.action.MEDIA_SERVER`
- Bind permission: `app.deference.embyex.permission.BIND_MEDIA_PLUGIN`
- Meta-data keys: `…plugin.API_VERSION`, `…plugin.SETUP_ACTIVITY`

**How a plugin declares itself:**
```xml
<service android:name=".JellyfinPluginService" android:exported="true"
         android:permission="app.deference.embyex.permission.BIND_MEDIA_PLUGIN">
  <intent-filter><action android:name="app.deference.embyex.plugin.action.MEDIA_SERVER"/></intent-filter>
  <meta-data android:name="app.deference.embyex.plugin.API_VERSION" android:value="1"/>
  <meta-data android:name="app.deference.embyex.plugin.SETUP_ACTIVITY" android:value=".SetupActivity"/>
</service>
```

**What the host adds** to `shared/src/androidMain/AndroidManifest.xml`, so `androidApp`'s native config is untouched:
- A `<permission … protectionLevel="signature">` plus `<uses-permission>`. Only an app signed like EmbyEx can hold it, so only EmbyEx can bind to plugins.
- `<queries><intent><action android:name="…MEDIA_SERVER"/></intent></queries>`, for package visibility on Android 11+. No `QUERY_ALL_PACKAGES`.

**AIDL surface (v1).** The rules are in `docs/agents/aidl-contract.md`.
- `IMediaPlugin` is a **fully oneway** interface, so a slow plugin can never block EmbyEx.
  - `getInfo` is oneway too, and the API version comes back inside `PluginInfoParcel`.
  - The manifest `API_VERSION` lets EmbyEx filter plugins before binding.
- **One request parcelable per data method.** Each starts with `requestId` and `accountId`, so new inputs become new fields rather than new methods.
  - Example: `getItem(in ItemRequestParcel request, IItemCallback callback)`.
  - `cancel(long requestId)`, `registerEvents(IPluginEvents)` and `unregisterEvents(IPluginEvents)` keep plain arguments.
- `cancel(requestId)` makes coroutine cancellation work across processes.
- Transaction codes are pinned and grouped, with gaps left for appending:
  - `0–9` plugin: getInfo, registerEvents, unregisterEvents, cancel
  - `10–19` account: verifyAccount, signOut, getServerInfo
  - `20–29` catalogue: getLibraries, getSection, getChildren, search, getItem, setUserState (favorite / played / hide-from-resume)
  - `30–39` playback: resolvePlayback (returns `PlaybackInfoParcel` with a `StreamTicketParcel`), reportPlayback
  - `40–49` offline: resolveTransfer (media / subtitle / artwork, returns a ticket), getUserData, setUserData
  - `50–59` optional: getHomeLayout, setHomeLayout (opaque string)
- **Wire types** are structured parcelables and `@Backing(type="int")` enums declared in `.aidl`, all named with a `Parcel` suffix. They grow by appending fields and members.
- `ErrorCodeParcel`: INTERNAL, AUTH_REQUIRED, NOT_FOUND, NETWORK, SERVER, UNSUPPORTED, RATE_LIMITED, WRONG_SERVER, ACCESS_DENIED, RESPONSE_TOO_LARGE, INVALID_REQUEST, TIMEOUT.
- **Units:** times are in **milliseconds** on the wire (`…Ms`), and EmbyEx converts them to `kotlin.time.Duration`. Ids are opaque strings.
- **Capabilities** (`PluginCapability`): the SDK supports every feature, but a plugin may not. The host hides unsupported actions instead of failing.
- **Events** (`IPluginEvents`, oneway): `onChanged(accountId)` and `onAccountInvalid(accountId)`. They feed `MediaRepository.changes` and auth expiry.

**Kotlin API.** The AIDL stays hidden, the way openpgp-api, Shizuku and DashClock hide theirs. The rules are in `docs/agents/plugin-sdk.md`.
- **Models and requests** are immutable data classes and sealed types in `sdk.model` and `sdk.request`.
  - They use `Duration` and `Instant`, and `null` means unknown.
  - Mappers in `sdk.internal` convert them to and from the wire.
- **`MediaPluginService`** is the abstract `Service` plugins extend.
  - It runs each request as a `suspend` function on a service-owned `SupervisorJob + Dispatchers.IO` scope.
  - It handles `cancel`, maps exceptions to `PluginErrorParcel`, keeps a `RemoteCallbackList` of event listeners, and re-checks the caller with `checkCallingPermission`.
- **Required methods are `protected abstract`**, so a plugin that leaves one out does not compile. These are catalogue browsing, `getItem`, `resolvePlayback` and `verifyAccount`.
- **Optional methods are `protected open`, with a default body** that throws `PluginException(UNSUPPORTED)`. A plugin overrides only what its server can do, and lists those features in `capabilities`. See the next section for what EmbyEx does when a feature is missing.
  ```kotlin
  abstract class MediaPluginService : Service() {
      protected abstract val capabilities: Set<PluginCapability>
      protected abstract suspend fun getLibraries(request: LibrariesRequest): ItemPage                // required
      protected open suspend fun getHomeLayout(request: HomeLayoutRequest): HomeLayout? = unsupported() // optional
      protected open suspend fun setHomeLayout(request: SetHomeLayoutRequest): Unit = unsupported()
  }
  ```
- **`MediaPluginClient`** (`sdk.client`) is what EmbyEx uses.
  - It provides one suspend function per method, with request ids, cancellation and a per-call timeout (`TIMEOUT`).
  - `events()` returns a `Flow`.
  - It enforces the contract's structure. A malformed list entry is dropped; a malformed single result fails the call with `INTERNAL`.
- `PluginSetup`: helpers for the setup Activity (`requestedAccountId`, `resultIntent`, `isStartedByHost`).
- Consumer keep rules.
- Developer docs in `docs/plugins/`. The README stays unchanged until a real plugin ships (AGENTS §12).

---

## Optional features: EmbyEx default, plugin override

Not every server can do everything. Example: Emby stores the Home layout on the server (DisplayPreferences), and many servers have no equivalent. The rule for every optional feature:

> **EmbyEx has a built-in default, usually saved in EmbyEx's local preferences. If the plugin declares the capability, its remote version is used on top of that.**

The defaults live in **EmbyEx (the host), not in the plugin**, because:
- Every plugin gets them without writing any code.
- The data survives a plugin reinstall or uninstall.
- Behavior is the same across plugins and works offline.
- It matches how Emby's Home layout already works. `HomeLayoutRepositoryImpl` always saves to the local `home_layout:<server>:<user>` key first and then pushes to the server.

How the defaults behave:
- **Local is the source of truth for the screen.** When the plugin supports a feature, the remote copy is a mirror, using the existing pattern: save locally → mark pending → push.
- **Conflicts** follow the existing `pending` rule. Unsent local changes win, otherwise the server's copy wins. So a plugin update that adds sync later uploads the local layout the first time.
- **Plugin says it can, then says it can't.** If a plugin declares a capability but answers UNSUPPORTED at runtime, EmbyEx marks the capability missing for that connection and quietly uses the default.
- **Host-local data is keyed by the namespaced plugin account** (checkpoint 6), so plugins never see one another's data.

| Feature | Plugin override (capability) | EmbyEx default when the plugin lacks it | When |
|---|---|---|---|
| **Home layout** | `HOME_LAYOUT_SYNC`: getHomeLayout / setHomeLayout | Saved in EmbyEx's local preferences per account. The status reads **"Saved on this device"** | Checkpoint 3 |
| Hide from Continue watching | `HIDE_FROM_RESUME` | A local hidden-items list per account, filtered out of the Continue watching section | Checkpoint 4 |
| Up-next queue | none needed | EmbyEx builds the queue from the season's episodes, as `RemoteEmbyRepository.play()` already does for Emby | Checkpoint 4 |
| Next-season opener | `ADJACENT_EPISODES` | EmbyEx walks the series' seasons and queues the first episode of the next one | Checkpoint 4 |
| Server info screen | `SERVER_INFO` | Built from `PluginInfo` (plugin name and version) and the account's server and user names | Checkpoint 4 |
| Favorites, watch progress / played | `FAVORITES`, `PROGRESS`, `PLAYED_STATE` | *Possible* as local lists or overlays, but **not recommended for v1**. Almost every server supports these natively, and a local copy would quietly never reach the server. Without the capability, these actions are hidden. | After v1 |
| Search, downloads | `SEARCH`, `DOWNLOADS` | No sensible default, so the actions are hidden | — |

---

## Implementation checkpoints (each one is a reviewable PR)

### 1. `:pluginsdk` and contract v1
- `settings.gradle.kts` include; `pluginsdk/build.gradle.kts`; catalog aliases.
- AIDL files split by kind, Kotlin models and requests, mappers, `MediaPluginService`, `MediaPluginClient`, `PluginSetup`, `consumer-rules.pro`.
- Agent guides in `docs/agents/` (`aidl-contract.md`, `plugin-sdk.md`, `mvvm-architecture.md`), linked from AGENTS.md §13.
- Move the staged `IPluginService.aidl` template out of `androidApp`, and remove `aidl = true` there.
- `shared` androidMain gets `implementation(project(":pluginsdk"))`.

### 2. Domain contracts and models (commonMain)
Additive only, with no change to existing code.
- `domain/model/plugin/`:
  - `PluginId`: a value class holding the app's package name. EmbyEx allows one plugin per app.
  - `Plugin(id, name, versionName, certificateSha256, status)`.
  - `PluginStatus` (sealed): NeedsApproval, Approved, Incompatible(`IncompatibleReason`), SignatureChanged, NotInstalled.
  - `IncompatibleReason`: API_TOO_OLD, API_TOO_NEW, NO_SETUP_SCREEN, SEVERAL_SERVICES.
  - `PluginApprovalResult` and `PluginSignInResult` (sealed).
- `domain/repository/PluginRepository`:
  - `plugins: Flow<List<Plugin>>`
  - `approve(id, certificateSha256)`, which pins only the fingerprint the user was shown
  - `revoke(id)`
  - `signIn(id, accountId)`
- Moved out of this checkpoint:
  - `PluginSetupResult` is an Activity result, so it belongs to the UI (checkpoint 5).
  - `AccountBackend` and the sealed `DownloadConnection`/`EmbyPlaybackRequest` changes move to checkpoint 3.
  - The domain `PluginCapability` arrives with the first code that gates on it (checkpoint 4).

### 3. Remove Emby coupling: refactor only, no behavior change for Emby (done)
Following [branch by abstraction](https://martinfowler.com/bliki/BranchByAbstraction.html), each Emby-specific piece moved behind an `internal` data-layer interface whose only implementation is today's Emby code:
- **Home layout:** `HomeLayoutRemote` (`fetch()`, `send(layout)`), implemented by `EmbyHomeLayoutRemote` with the DisplayPreferences code moved unchanged. `HomeLayoutRepositoryImpl` keeps the local store, pending flag, mutex and `synchronize()`.
- **Player:** `EmbyPlaybackRequest.streamHeaders`, filled by `RemoteEmbyRepository.play()`. `EmbyPlayerContent` passes it on and no longer knows Emby's header name. `serverUrl`, `userId` and `accessToken` stay for Emby progress reports until checkpoint 4.
- **Downloads:** `DownloadMediaRequests` (`suspend fun media(connection, key)`), implemented by `EmbyDownloadMediaRequests` over `DownloadRequests.media`. `EmbyDownloadTransferEngine` calls it once per attempt. `EmbyDownloadSourceResolver` stays Emby-only, and plugins get their own resolver.
- **Separate fix:** `HomeLayoutSync.DeviceOnly` ("Saved on this device") is shown in Local files mode, where the layout never syncs.
- Run the Emby regression for Home layout sync, playback and downloads after this checkpoint (see Verification).

### 4. Plugin accounts and the Android plugin data layer (`shared/src/androidMain/.../data/plugin/`)
**Progress**, in the five steps agreed for this checkpoint:
1. Discovery and trust: done (`AndroidPluginDiscovery`, `PluginTrustStore`).
2. Connection: done (`PluginConnectionManager`, and an injected `@Named(APPLICATION_SCOPE)` coroutine scope in `CoroutineModule` for work that outlives a screen).
3. Plugin accounts: done.
   - `DownloadConnection` is sealed (`Emby`, `Plugin`). Emby's download and sync classes refuse plugin accounts: the resolver rejects with `UNSUPPORTED_SOURCE`, sync fails with `UNSUPPORTED`, the asset fetcher skips, and the media request source throws, which is unreachable because the resolver runs first.
   - `Session` stores `plugin_id` and `plugin_account_id`. A stored `plugin_id` marks a plugin account, so there is no separate `backend` key that could disagree with it. `loginPlugin` clears any Emby token. `expirePluginAccount` keeps the offline account, like Emby expiry does.
   - Plugin servers are stored as `plugin:<package>:<server id>` (`pluginServerId`), from this step on rather than from checkpoint 6.
   - `PluginBackend` (common, `internal`) is the one platform-bound data source: `AidlPluginBackend` on Android, `NoPluginBackend` on JVM and iOS (your choice: stubs). `PluginRepositoryImpl` is common, and writes the account through the narrow `PluginAccountSession` port.
   - Revoking the plugin of the active account also signs out (your choice).
   - Reconnection: `OfflineServerConnector` now takes only `DownloadConnection.Emby?`, because only Emby accounts have an address. `OfflineReconnection` verifies plugin accounts through `PluginServerConnector`, which moves checkpoint 6's reconnection item here.
   - Confirmed with you: routing reads the sealed connection (`DownloadEnvironment.connection`), which already says Emby or Plugin and carries the plugin and account ids. There is no `AccountBackend` type and no `ActiveAccount` provider. `DownloadConnection` was renamed to `AccountConnection` in step 5.
   - Not reachable from the UI until checkpoint 5, so Emby behaviour is unchanged.
4. Catalogue: done.
   - `CatalogRouter` (bound to itself only) sends each `EmbyRepository` call to `RemoteEmbyRepository`, or to `PluginCatalogRepository` for a plugin connection. With no connection it goes to Emby, as before. `EmbyRepositoryImpl` wraps the router, so the offline decorator and every ViewModel are unchanged.
   - `PluginBackend` gained the catalogue calls. `AidlPluginBackend` maps every failure to `PluginCallException(PluginFailure)`, an `IOException`, so catalogue callers fall back to saved media as for Emby. The plugin's own error message is never shown.
   - `PluginModelMapper` maps SDK models onto the domain models (Emby's type strings and ticks until step 5), through `PluginTrustPolicy` (one place for all limits: ids up to 256 characters, names 80, titles 300, text 10,000, URLs 4,096, and caps on libraries, genres, people, streams and sources). Pages are cut to the limit asked for.
   - Page sizes match Emby's: Continue watching 20, Latest 24, Favorites 24, libraries 100, search 60.
   - Plugin info (name, version, features) is fetched once per binding in `PluginConnectionManager.info`.
   - EmbyEx defaults: without `HIDE_FROM_RESUME`, `HiddenFromResumeStore` keeps a per-account list (`resume_hidden:<server>:<user>`, at most 500). An item stays hidden while its resume position is unchanged, so watching it again brings it back. Without `SERVER_INFO`, server details come from the account's server name and the plugin's name and version.
   - Confirmed with you: without `FAVORITES`, the Favorites row is left out of Home. Search, favorite and played actions without their feature fail with `UNSUPPORTED`, and the UI hides them in checkpoint 5.
   - When a plugin says the account must sign in again, the account is expired, as a 401 does for Emby.
   - A plugin's absolute person image is the person's `artwork`, as for items.
   - Plugin playback, `streamUrl` and progress reports fail with `UNSUPPORTED` until step 6.
5. Cleanup: strip Emby logic from the domain and UI. Confirmed with you on 2026-12-21: this comes before plugin playback.
   - Catalogue models become app-owned: no Emby JSON names, no image URL building and no `Session` reads in the domain. Emby's JSON stays in data-layer models mapped at the boundary, as the Android data-layer guide recommends.
   - Artwork: an item holds one `Artwork` per `ArtworkKind`, which gives a URL for a requested width. Emby's artwork builds its image URL with that width; a plugin's or a saved file's URL ignores it. Today's image sizes stay the same.
   - Kinds and times: item, library, stream and person kinds become enums, and runtimes and positions become `kotlin.time.Duration`. Emby type strings and ticks exist only in Emby's mapper and in stored formats.
   - Stored data keeps its format. Saved downloads still store Emby-shaped item JSON through a data-layer storage model, so existing downloads open unchanged and no Room migration is needed. The sync journal keeps the raw server user-data document; it is redesigned with plugin sync in checkpoint 6.
   - ViewModels and composables stop reading the global `Session` and use injected domain ports.
   - Wire types that only the data layer uses, such as `AuthenticateRequest` and `EmbyPlaybackReport`, move into the data layer. The Emby sign-in feature stays Emby-only, so its models (`EmbyServer`, `EmbyUser`, server discovery) keep their names.
   - Last, a rename-only commit gives the domain and UI neutral names (`MediaItem`, `MediaRepository`, `PlaybackRequest`, `AccountConnection`, `AccountSession`, the details and player screens). Emby's data classes and the app name keep theirs.
   - Progress:
     - Done: Emby's wire types moved into the data layer, and `ServerInfo` became app-owned.
     - Done: app-owned catalogue models. `EmbyArtwork` (data layer) builds Emby's image URL for the asked width; `FixedArtwork` serves plugin and saved-file URLs. `ArtworkKind.SERIES_PRIMARY` exists only so saved downloads keep falling back to the series poster; screens ignore it.
     - `EmbyModelMapper` maps Emby's DTOs to the domain and back; the reverse direction is only for saved snapshots. The storage models `StoredDownloadSource`, `StoredDownloadSubtitle` and `StoredSyncJournal` reuse Emby's DTOs, so stored JSON is unchanged.
     - Labels for kinds are Compose resources (`media_kind_*`, `media_library_*`, `search_kind_*`, `media_stream_*`). Cards fall back to the library or item kind when there is no episode, season or year line.
     - `HiddenFromResumeStore` now stores positions in milliseconds. No plugin exists yet, so no stored lists are affected.
     - Done: ViewModels and composables stop reading `Session`. Confirmed with you on 2026-12-22: they read the active account through `OfflineUiSession` (renamed `AccountSession` in the rename commit), and `AuthRepo.signIn` makes an Emby account active, as `PluginRepository.signIn` does for plugins. `SettingsPreferences` and the platform entry points still read `Session`.
     - Done: the rename-only commit. Confirmed with you on 2026-12-22, it covers every app-owned type: `MediaItem`, `MediaItemsResult`, `MediaHome`, `UserData`, `MediaStream`, `MediaSource`, `Person`, `PlaybackItem`, `PlaybackEvent`, `PlaybackRequest`, `MediaRepository` (`MediaRepositoryImpl`), `AccountConnection`, `AccountSession` (`AccountSessionImpl`), and the screens `DetailsScreen`, `PlayerScreen`, `LibraryScreen`, `SettingsScreen`, `ShellScreen` and `DownloadsScreen`. Player screen types start with `PlayerScreen`, so none shares a name with `:player`'s `PlayerState`. Emby's data classes, Emby sign-in and the app's own name keep theirs. Sections written before this commit use the old names.
6. Playback and progress, Home layout routing, image client scoping, and plugin events.
   - Confirmed with you: EmbyEx subscribes to plugin events (content changed, account signed out) here, with playback, not earlier. Until then a plugin stays bound only during calls and the one-minute idle window.
   - Confirmed with you on 2026-12-22:
     - A plugin's stream is resolved for each item as it starts playing, the next episode included, never for the whole queue up front.
     - EmbyEx listens for plugin events while it is in the foreground and a plugin account is active. Amended the same day: it uses the app's own visibility signal (the main window started), as the reconnect loop does, instead of AndroidX `ProcessLifecycleOwner`, so no dependency is added.
     - A plugin's image headers and user picture stay in memory only, refreshed whenever EmbyEx checks the account.
     - The resume point goes to the plugin as `startPosition`, a hint for transcoding servers. The stream's timeline still begins at the item's start.
     - Images asked for before EmbyEx has checked a plugin account since the app started wait for one check, made by the first of them.
     - The account picture stays `MediaRepository.userImageUrl()`. Shell and Settings read it again when the connection state changes, because a plugin's picture comes with its account check.
   - Progress:
     - Done: playback and progress.
       - `PlaybackRequest` holds the queue, a `PlaybackStream` for the selected item, and the `AccountConnection` that started it; Emby's credentials no longer travel loose. `MediaRepository.playAt` makes the stream for another queue entry, and `streamUrl` left the port.
       - Emby builds each stream address locally, as before. Plugins resolve one through `resolvePlayback`, and their Up next queue is built by EmbyEx: the season's episodes, then the next season's first episode found by walking the series' seasons.
       - Playback calls go to the account that started the request and fail once another account is active, which for Emby is the old address and token check.
       - Without `PROGRESS`, nothing is reported. With it, reports carry the plugin's play session and media source, and a stop reloads Continue watching as for Emby.
       - `PluginTrustPolicy` keeps at most 16 stream headers with HTTP-token names and one-line values up to 4,096 characters.
       - Security fix in `:player`: the media session fetched lock-screen artwork with the stream's headers. Artwork now has its own headers, so a plugin's stream ticket never reaches an artwork host. Emby still sends its token to its own artwork.
     - Done: Home layout routing.
       - `HomeLayoutRouter` sends the layout to Emby or the plugin, as `CatalogRouter` does for the catalogue. A plugin with `HOME_LAYOUT_SYNC` keeps `HomeLayoutCodec.encodeToString`'s string, the same JSON this device stores.
       - Without the capability, the layout stays on this device and Settings says "Saved on this device", even offline. Changes stay pending, so a plugin update that adds sync uploads them first, as the conflict rule above says.
       - When the plugin can't be reached, Settings says "Saved on this device · syncs when it can", and EmbyEx tries again at the next reconnect.
       - The status now follows the account on a switch, instead of keeping the previous account's.
       - A layout from a plugin is at most 65,536 characters. One EmbyEx can't read counts as none, and the next change replaces it.
       - "Expire the account when the plugin says sign in again" moved from `PluginCatalogRepository` into `expiringWhenSignInRequired`, shared with the layout remote.
       - The plugin contract now states the stream header limits from playback and progress, which it had left at "no line breaks".
     - Done: image client scoping.
       - `ImageRequestAuthorizer` replaces the image client's blanket Emby token and host rewrite. While an Emby account is active, or none, images behave exactly as before. A plugin account's images go to their own address without the Emby token, and get the plugin's `imageHeaders` only at its `imageOrigins`.
       - It decides again on every hop. Ktor's redirect copies all headers except `Authorization`, so headers added on one hop are removed before the next. Headers Ktor refuses to set are skipped.
       - `PluginImageAccessStore` keeps the access of the account checked last, in memory only. Sign-in and every reconnect check refresh it. A check that says the account must sign in again, or belongs to another server, empties it. It stays after sign-out until the app closes or another account is checked, and is only used for that same account.
       - Origins are `http(s)://host[:port]` with nothing after, at most 16, written with explicit ports. Image headers follow the stream header limits.
       - The plugin user picture replaces the empty one. Lock-screen artwork for plugin playback gets the image headers only when its origin is listed.
     - Done: plugin events.
       - `PluginEventListener` listens to the active plugin account's events while the app is visible, started from the app root next to the reconnect loop, with the same visibility signal. No dependency is added.
       - `CHANGED` reloads Home, Libraries and Search through the catalogue's change signal, at most once every 5 seconds, so a plugin can't flood reloads. `ACCOUNT_INVALID` expires the account and empties its image access.
       - When the plugin can't be reached, isn't approved any more, or dies, it listens again after 5 seconds, doubling up to 5 minutes. Listening that lasted a minute starts the delays over.
       - The flow runs inside `PluginConnectionManager.withClient`, so the binding stays while listening and a dead process fails it at once. It is a `channelFlow`, because that call runs its block in a child coroutine.
       - Step 6 is complete.

**Moved here from checkpoint 3**, because nothing can create a plugin account before this checkpoint:
- `DownloadConnection` becomes sealed: `Emby(serverId, userId, baseUrl, token)` and `Plugin(serverId, userId, pluginId, accountId)`. Both keep the "never persist, redacted toString" contract.
- `PlaybackRequest` carries the account connection, and the Emby credentials move into the Emby branch.
- **`Session`:** persist `plugin_id` and `plugin_account_id`; add `loginPlugin(...)`; `publishAccountConnection()` emits the right sealed variant. New code reads the connection through `DownloadEnvironment`, not the `Session` object.
- **Routing:** `CatalogRouter : MediaRepository` (which `MediaRepositoryImpl` wraps instead of `RemoteEmbyRepository`), and backend selection for `HomeLayoutRemote`, `DownloadMediaRequests`, `DownloadSourceResolver`, `OfflineSyncRemote` and `OfflineServerConnector`.
  - Plugin with `HOME_LAYOUT_SYNC` → `PluginHomeLayoutRemote` (get/setHomeLayout; the opaque string is the `HomeLayoutCodec.encode` map as JSON).
  - Plugin without it → no remote, so the layout stays in local preferences and shows `DeviceOnly`.
  - The plugin `DownloadMediaRequests` fetches a fresh `StreamTicket` for each attempt, because tickets expire.
- **Image client:** the Emby token header and the host rewrite apply only while an Emby account is active. Plugin artwork headers come from a per-origin policy registered by the active plugin account.
  - ⚠ This changes `image_client` in `NetworkModule`. It is not the base engine (`clientEngine`), and approving this plan covers it.

**Android data layer:**
- **`AndroidPluginDiscovery`:** `queryIntentServices(ACTION, GET_META_DATA)` and an API-version filter. A `callbackFlow` over PACKAGE_ADDED, REMOVED, REPLACED and CHANGED refreshes the list.
- **`AndroidPluginTrust`:** pins the SHA-256 of the signing certificate when you approve a plugin. It uses `GET_SIGNING_CERTIFICATES` on API 28+ and `GET_SIGNATURES` on 24–27, because minSdk is 24. A changed certificate sets `SignatureChanged` and disables the plugin until you approve it again. Pins are stored in DataStore.
- **`PluginConnectionManager`** (`@Single`): one `ServiceConnection` per plugin, created on the first call and released after an idle timeout. Its state is guarded by a `Mutex`. It handles `onServiceDisconnected`, `onBindingDied` (unbind, then rebind with backoff) and `onNullBinding` (mark the plugin broken), and links a `DeathRecipient`.
- **`AidlPluginBackend : PluginBackend`:**
  - Calls the SDK's `MediaPluginClient`. The client already handles request ids, cancellation, the per-call timeout, single delivery and structural validation: http(s) URLs only, CR/LF-free headers, and single-line non-blank ids.
  - Maps `PluginException`, `RemoteException`, `DeadObjectException` and `SecurityException` to domain failures, and asks `PluginConnectionManager` to rebind after a dead binder.
- **`PluginModelMapper` + `PluginTrustPolicy`** (EmbyEx-only policy on top of the SDK's checks):
  - Caps strings, lists and page sizes.
  - Sends artwork headers only to the account's declared `imageOrigins`.
  - Maps `sdk.model` types to the domain models: SDK kinds to the domain enums, artwork to `FixedArtwork`, and times stay `Duration`.
- **Koin:** `@Single(binds = [PluginBackend::class])` on `AidlPluginBackend` in androidMain, and on `NoPluginBackend` in `NoPluginBackend.jvm.kt` and `NoPluginBackend.ios.kt`. JVM and iOS report no plugins.
- `PluginCatalogRepository` applies the EmbyEx defaults from the table above whenever a capability is missing: local hidden-from-resume list, host-built up-next queue, next-season opener, and server info from `PluginInfo`. The local lists use DataStore keys scoped to the namespaced account, like `home_layout:`.

### 5. UI (commonMain, MVVM per AGENTS §8)
- **`ui/screens/plugins/`:** `PluginsRoute`, `PluginsScreenContent`, `PluginsViewModel`, `PluginsState`, `PluginsAction`, and `PluginsScreen`, the key used outside Settings. Components: `PluginCard`, `ApprovePluginDialog`, `RemoveTrustDialog`, `AccountSwitchDialog` and `PluginsNoticeCard`.
  - The approve dialog shows the package name and certificate fingerprint.
  - There are explicit states for no plugins, needs approval, incompatible, signature changed and unavailable.
- **Platforms** (confirmed with you on 2026-12-22): plugin UI and contracts are shared on every platform, because desktop and iOS plugin hosts are planned. No `pluginsSupported` flag: desktop and iOS show the same Plugins page with an empty list. Builds and tests stay Android-only for now.
- **Settings overhaul** (confirmed with you on 2026-12-22): a list of categories (Home, Plugins, Playback where the platform has it, Appearance, Server, About, with updates inside About), each its own page, shown side by side on wide windows with Material 3's `ListDetailSceneStrategy` (`adaptive-navigation3` 1.3.0, experimental opt-in kept narrow). On two panes the first category opens beside the list, and the app version sits at the bottom of the list. Plugins is one of the pages. Appearance also picks the theme: Light, Dark or System.
- **Sign-in** (confirmed with you on 2026-12-22): trusted plugins get "Sign in" on the Plugins page, and the sign-in screen gets "Sign in with a plugin", which opens the same page.
  - The ViewModel gets a `PluginSignInScreen` from `PluginRepository.signInScreen(id)`; the route opens it with `rememberPluginSignInLauncher` (`expect`/`actual`; Android uses `rememberLauncherForActivityResult` with an explicit intent) and sends the result back as an action.
  - With an account already active, the page asks first, since the plugin account replaces it.
- **Capability-gated actions:** menu entries such as hide-from-resume or download are hidden when the active plugin lacks the capability.
- **Errors:** plugin missing, updating, or needs re-auth, each with Retry and "Open plugin". All strings go in `composeResources`.

### 6. Offline parity for plugin accounts
- **Account isolation:** the host stores a plugin's `serverId` as `plugin:<pluginId>:<serverId>`. A plugin can never address another account's downloads, and the `DownloadKey` shape stays the same.
- **Room v1 → v2:** add `backend` (NOT NULL DEFAULT 'emby') and a nullable `pluginId` to `offline_accounts`. Export `schemas/…/2.json` and register the migration in `buildOfflineDatabase()`.
- **Plugin paths:** source resolution, ticket-based media, subtitle and artwork transfer, and user-data read/write. User data maps to `UserData`, then to `JsonObject`, so the existing `PlaybackSyncJournal` format stays the same.
- **Reconnection:** done in checkpoint 4, step 3: `verifyAccount` replaces the address probe for plugin accounts.
- **Plugin uninstalled:** saved files stay playable locally, sync pauses, and a banner says why.
- **WorkManager:** `DownloadWorker` binds through `PluginConnectionManager` with the application context. The foreground worker keeps the plugin process at a usable priority.

### 7. Docs and wrap-up
- `docs/plugins/`: contract reference, a manifest template, the security model, and the versioning policy.
- Run `kotlin-kmp-code-review` and the Android security skills over the diff.

---

## Hurdles and how we handle them

1. **AIDL cannot live in `:shared`.** The KMP Android library plugin does not compile AIDL. → A plain `com.android.library` `:pluginsdk`, consumed by `shared` androidMain. KMP-to-Android-library consumption has to be confirmed in checkpoint 1.
2. **The contract is permanent.** AIDL descriptors embed the package name, and transaction codes must never change. → Pinned codes, methods only appended, the manifest `API_VERSION` so the host filters before binding (plus `apiVersion` in `getInfo`), and structured parcelables for growth. Confirmed in checkpoint 1: the generated code is minSdk-24 safe.
3. **Binder size limit (~1 MB per process, smaller for oneway calls).** → Paged queries with a host-side page cap, lean listing parcels (people and streams only on `getItem`), and per-section Home calls (`homeSection` already exists).
4. **Blocking binder calls cannot be cancelled and use up thread pools.** → Everything is async, oneway and callback-based, with `cancel(requestId)`. Host timeouts prevent hangs when a plugin never answers.
5. **Plugin process lifecycle.** Crash, force-stop, update (process killed) and uninstall. → The connection manager rebinds with backoff, fails pending calls cleanly, a package receiver refreshes the list, and the UI shows a "plugin unavailable" state rather than empty or success results (AGENTS §6).
6. **Untrusted plugin data.** → URL scheme allowlist, size caps, header sanitizing, plugin messages shown truncated, and host-side namespacing so a plugin cannot spoof other accounts.
7. **Emby token leakage.** The image client attaches the Emby token everywhere today. → Scope it to the Emby origin (checkpoint 3). Make sure no Emby credentials ever reach a plugin or a plugin-supplied URL.
8. **Tokens in logs.** Plex-style URLs carry tokens in the query, and the Coil logger and `Loggin` print URLs. → Redact query strings in log output and never log ticket headers (AGENTS §6).
9. **Trust and signing.** Certificate pinning needs two code paths (API 24–27 and 28+). The bind permission is defined by EmbyEx: if debug (`.dev`) and release builds are **signed with different keys**, the second install fails with `INSTALL_FAILED_DUPLICATE_PERMISSION`. → Sign both with the same key, which the debug config already does when release signing exists, or uninstall one first.
10. **`Session` is a global object with `runBlocking` reads.** → Make it backend-aware with minimal changes. New code depends on an injected provider, and `Session` is not rewritten.
11. **Short-lived credentials.** Plugins hand out stream and download tickets that expire. → Never persist tickets; request a fresh one for each transfer attempt or resume.
12. **Setup Activity round trip.** Launching an Activity from common Compose code, and the process dying during setup. → An `expect`/`actual` launcher. The result is applied through a ViewModel action, and the account counts only after `verifyAccount` succeeds.
13. **Emby-specific assumptions in the UI.** Type strings, ticks and `HomeSectionId`. → `ItemKind` enum and millisecond fields on the wire, mapped at the data boundary only.
14. **R8 in release** (`isMinifyEnabled`, `optimization.enable`). → SDK consumer keep rules for the AIDL and parcelable classes, plus the *Audit R8 configuration* skill.
15. **No reference plugin.** The plugin path cannot be tested end to end in this work (see Verification).
16. **Calling a method an older plugin doesn't have.** A `oneway` call to an unknown transaction is silently dropped, so the callback never comes and the host only finds out at the timeout. AIDL's generated `Default`/`setDefaultImpl()` fallback can't help either: it only applies to synchronous calls, and the network calls here are `oneway`. → EmbyEx never calls a method above the plugin's `apiVersion` or outside its declared capabilities, and uses its own default from the table above instead.

---

## Verification

Commands, with real results reported. Anything that fails or is unavailable is reported as such.
- `./gradlew :pluginsdk:assemble`
- `./gradlew :shared:compileKotlinJvm`
- `./gradlew :shared:allTests`
- `./gradlew :shared:testAndroidHostTest`
- `./gradlew :androidApp:assembleDebug`
- `./gradlew :androidApp:testDebugUnitTest`
- `./gradlew :desktopApp:test`
- `./gradlew check`
- If signing is available: `./gradlew :androidApp:assembleRelease`, to exercise R8.
- iOS: `:shared:linkDebugFrameworkIosSimulatorArm64` needs macOS, so you will be asked to run it.
- Room: `schemas/2.json` must be generated, and the migration must open an existing v1 database without losing data. Install the new build over the current one with saved downloads.
- Lint coverage gap, found in checkpoint 4: `:shared` has no Android lint task for its main sources (only `lintAnalyzeAndroidHostTest`), and `:androidApp:lintDebug` doesn't analyze them. Plugin host code in `:shared` is therefore checked with the IDE's inspections instead. Enabling lint there is a build change that needs your approval.

Manual checks on Android:
- **Emby regression, after checkpoints 3 and 6:**
  - Sign in by discovery and manually.
  - Home sections, libraries, search and details.
  - Playback with resume, up-next, and progress reports.
  - Favorite and played toggles.
  - Image loading, including after a server address change.
  - Download, pause, resume, offline playback, and sync after reconnecting.
  - Local-files mode.
  - Home layout sync: an Emby account still shows "Saved to your account". After you change the layout offline, it shows "Saved on this device · syncs when it can" and uploads after reconnecting.
- **Plugin host with no plugin installed:** Settings → Plugins shows the empty state, the sign-in screen's "Sign in with a plugin" opens the same empty page, and desktop and iOS show the same empty page.
- **End-to-end plugin flows are not verifiable** until a plugin exists. No new tests will be written unless you ask (AGENTS §2). The first plugin you build is the real acceptance test of the contract.

## Out of scope / follow-ups
- Publish `:pluginsdk` (Maven Central or JitPack) once v1 is stable.
- More than one active account at a time. The app keeps its single-account model.
- Desktop/iOS plugin support (it would need a different mechanism than AIDL).

## Sources
- [Android skills repo](https://github.com/android/skills) · [Android skills overview](https://developer.android.com/tools/agents/android-skills) · [Browse skills](https://developer.android.com/tools/agents/android-skills/browse)
- [AIDL guide](https://developer.android.com/develop/background-work/services/aidl) · [Bound services](https://developer.android.com/develop/background-work/services/bound-services)
- [Package visibility: declaring queries](https://developer.android.com/training/package-visibility/declaring) · [Security tips](https://developer.android.com/privacy-and-security/security-tips)
- [Android KMP library plugin (no AIDL support)](https://developer.android.com/kotlin/multiplatform/plugin)
- [Android 17 behavior changes](https://developer.android.com/about/versions/17/behavior-changes-all)
