# EmbyEx plugin contract (API version 1)

A plugin is a separate Android app that connects EmbyEx to another media server, such as Jellyfin or Plex. EmbyEx finds the plugin, binds to its service over AIDL, and shows that server's libraries the same way it shows Emby's. The plugin talks to its server. EmbyEx does the browsing UI, playback, downloads and offline storage.

The contract lives in the `:pluginsdk` module. Plugin authors use only its Kotlin API in `app.deference.embyex.plugin.sdk`:

| Package | What it holds |
|---|---|
| `sdk` | `MediaPluginService` (extend it), `PluginException`, `ErrorCode`, `PluginContract`, `PluginSetup` |
| `sdk.model` | Results such as `MediaItem`, `ItemPage`, `AccountState`, `PlaybackInfo` and `StreamTicket`, plus their enums |
| `sdk.request` | One input type per method, such as `ItemRequest` and `SectionRequest` |
| `sdk.client` | `MediaPluginClient`, which EmbyEx uses. Plugins don't need it. |

The AIDL interfaces and `*Parcel` classes in `app.deference.embyex.plugin.service`, `.callback`, `.request`, `.model` and `.enums` are the wire format. The SDK converts them for you; don't use them directly.

## Documentation

This page is the overview. The details are in:

| Page | What it covers |
|---|---|
| [getting-started.md](getting-started.md) | Building a first plugin, step by step, and troubleshooting |
| [api-reference.md](api-reference.md) | Every AIDL method: when EmbyEx calls it, its request and answer, and an example |
| [api-types.md](api-types.md) | Every result, request, enum and error code, with EmbyEx's limits |
| [example-plugin.md](example-plugin.md) | A complete plugin for a fictional server |

## Declaring a plugin

```xml
<service
    android:name=".JellyfinPluginService"
    android:exported="true"
    android:permission="app.deference.embyex.permission.BIND_MEDIA_PLUGIN">
    <intent-filter>
        <action android:name="app.deference.embyex.plugin.action.MEDIA_SERVER" />
    </intent-filter>
    <meta-data android:name="app.deference.embyex.plugin.API_VERSION" android:value="1" />
    <meta-data
        android:name="app.deference.embyex.plugin.SETUP_ACTIVITY"
        android:value="com.example.jellyfin.SetupActivity" />
</service>

<activity android:name=".SetupActivity" android:exported="true" />
```

- `android:permission` is required. EmbyEx defines that permission with `signature` protection, so only EmbyEx can bind to the service.
- The plugin does not need `<uses-permission>` for it.
- The setup Activity must be exported, because EmbyEx starts it by its explicit name.

## Writing the service

```kotlin
class JellyfinPluginService : MediaPluginService() {
    override val displayName = "Jellyfin"
    override val capabilities = setOf(PluginCapability.SEARCH)

    override suspend fun getItem(request: ItemRequest): MediaItem =
        api.item(account = request.accountId, id = request.itemId).toMediaItem()

    override suspend fun search(request: SearchRequest): ItemPage =
        api.search(account = request.accountId, term = request.term).toItemPage()

    // … the other required methods
}
```

## Sign-in

1. EmbyEx starts the setup Activity for a result, with action `ACTION_SETUP_ACCOUNT`.
   - For a new sign-in there is no extra.
   - To sign an account in again, `EXTRA_ACCOUNT_ID` carries its id. Read it with `PluginSetup.requestedAccountId(intent)`.
2. The Activity signs the user in and keeps the credentials itself. Call `PluginSetup.isStartedByHost(this)` first, because any app can start an exported Activity.
3. The Activity returns `setResult(RESULT_OK, PluginSetup.resultIntent(accountId))`. The account id is the plugin's own opaque id for that sign-in.
4. EmbyEx calls `verifyAccount`. The account is added only when the answer is `AccountState.Connected`.

EmbyEx never receives passwords or long-lived tokens. For playback, downloads and protected artwork it receives short-lived **tickets** (`StreamTicket`: a URL plus headers). It never stores them, and asks again for each playback, download attempt or resume.

Artwork and the user's picture (`AccountInfo.userImageUrl`) load straight from their URLs. When they need credentials, put headers in `AccountInfo.imageHeaders` and list the servers in `imageOrigins`, each as `scheme://host:port` with no path.

- EmbyEx keeps them in memory only, refreshed each time it calls `verifyAccount`: at sign-in, app start and reconnect.
- It sends them only to those origins, never on a redirect to another origin, and never together with Emby credentials.
- It accepts at most 16 origins, and the same header limits as for streams.
- Prefer a credential that can only read images, if the server offers one.

## Methods

| Method | Input | Result | Required | Capability |
|---|---|---|---|---|
| `verifyAccount` | `VerifyAccountRequest` | `AccountState` | yes | |
| `getLibraries` | `LibrariesRequest` | `ItemPage` | yes | |
| `getSection` | `SectionRequest` | `ItemPage` | yes | |
| `getChildren` | `ChildrenRequest` | `ItemPage` | yes | |
| `getItem` | `ItemRequest` | `MediaItem` | yes | |
| `resolvePlayback` | `PlaybackRequest` | `PlaybackInfo` | yes | |
| `signOut` | `SignOutRequest` | | no | none. EmbyEx forgets the account either way. |
| `getServerInfo` | `ServerInfoRequest` | `ServerSummary` | no | `SERVER_INFO` |
| `search` | `SearchRequest` | `ItemPage` | no | `SEARCH` |
| `setUserState` | `UserStateRequest` | | no | `FAVORITES`, `PLAYED_STATE`, `HIDE_FROM_RESUME` |
| `reportPlayback` | `PlaybackReportRequest` | | no | `PROGRESS` |
| `resolveTransfer` | `TransferRequest` | `StreamTicket` | no | `DOWNLOADS` |
| `getUserData` / `setUserData` | `UserDataRequest` / `SetUserDataRequest` | `UserData` | no | `USER_DATA_SYNC` |
| `getHomeLayout` / `setHomeLayout` | `HomeLayoutRequest` / `SetHomeLayoutRequest` | `HomeLayout?` | no | `HOME_LAYOUT_SYNC` |

- Required methods are `abstract` in `MediaPluginService`.
- Optional methods answer `UNSUPPORTED` unless you override them. EmbyEx only calls one when `capabilities` lists it.
- `SectionRequest.section` and `TransferRequest` are sealed types, so a `when` over them must handle every case.

### What EmbyEx does when a capability is missing

| Missing | EmbyEx |
|---|---|
| `HOME_LAYOUT_SYNC` | Saves the Home layout on the device, per account, and Settings says so. If a plugin update adds the capability, changes made in the meantime are sent to the server first. |
| `HIDE_FROM_RESUME` | Keeps a hidden-items list on the device |
| `SERVER_INFO` | Builds the screen from `PluginInfo` and `AccountInfo` |
| Others | Hides the action |

EmbyEx builds the up-next queue itself, from the season's episodes.

## Rules

- **Threading.** Every request runs as a coroutine on `Dispatchers.IO`. EmbyEx cancels requests it no longer needs, and their coroutines are cancelled too. EmbyEx gives up on a call after 30 seconds by default.
- **Errors.** Throw `PluginException(code = ErrorCode.X, message = …)` for expected failures. EmbyEx may show the message, so never put tokens or URLs in it.
  - Other exceptions are reported without their messages: `TIMEOUT` for `TimeoutCancellationException`, `NETWORK` for I/O, and `INTERNAL` for everything else.
  - Override `onRequestFailed` to log them. Never log tokens.
- **Size.** A binder transaction holds about 1 MB.
  - Respect the `limit` of each request.
  - Leave `streams`, `sources` and `people` empty in listings; `getItem` fills them.
  - An answer that does not fit is reported as `RESPONSE_TOO_LARGE`.
- **Values.**
  - Positions and runtimes are `kotlin.time.Duration`, and dates are `kotlin.time.Instant`.
  - `null` means unknown.
  - Ids are opaque strings that stay stable per account.
- **What EmbyEx accepts.**
  - Ids and names must not be blank and must not contain control characters.
  - URLs must be absolute `http` or `https`, with no spaces.
  - Header names must be HTTP tokens (RFC 9110), and values one line of at most 4,096 characters. EmbyEx keeps at most 16 headers per stream, the first of each name.
  - A Home layout is at most 65,536 characters.
  - In lists, EmbyEx drops entries that break these rules and keeps the rest. A single result that breaks them (an item, a ticket, playback info, a Home layout) fails the call.
- **Playback.** EmbyEx calls `resolvePlayback` each time an item starts playing, including the next episode, and never reuses a ticket.
  - `startPosition` is a hint for servers that transcode. The stream's timeline must still begin at the item's start, because EmbyEx seeks to the position itself.
  - Without `PROGRESS`, EmbyEx doesn't report playback and keeps no progress of its own for the account.
- **Events.** Call `notifyChanged(accountId)` when server content changes, and `notifyAccountInvalid(accountId)` when credentials stop working.
  - EmbyEx listens while it is visible and one of your accounts is active, which keeps your service bound meanwhile. It registers again, after a growing delay, when your process restarts.
  - It reloads at most once every 5 seconds, however often you call `notifyChanged`.

## Versioning

- The contract only grows. Methods are appended with new fixed transaction codes, parcelables gain fields at the end, and enums gain values. Nothing is renamed, reordered or removed.
- Each side ignores the other's newer additions. A request value newer than the plugin's SDK is answered `UNSUPPORTED`. EmbyEx calls only methods that exist in the lower of its own API version and the plugin's.
- Declare `PluginContract.API_VERSION` from the SDK version you build against in the `API_VERSION` meta-data.

## Security

- **Only EmbyEx gets answers.** On every call, `MediaPluginService` checks that the caller holds the bind permission and is signed with EmbyEx's release certificate (`PluginContract.EMBYEX_CERTIFICATES_SHA256`).
  - The permission alone is not enough. An app installed before EmbyEx can declare the same permission name with weaker protection ("permission squatting").
  - To test with a debug EmbyEx signed with your own key, set `trustSameSignerHost = true` and sign the plugin with that key. Turn it off in published builds.
  - `trustedHostCertificates` replaces the pinned list; a malformed digest makes binding fail.
- **The user approves each plugin.** EmbyEx shows the plugin's package name and signing-certificate fingerprint, and pins that certificate. An update signed with a different key is disabled until the user approves it again.
- **EmbyEx treats plugin data as untrusted.** Beyond the checks above, it caps sizes. It also scopes each plugin's server and user ids to that plugin, so a plugin cannot reach another account's downloads or settings.
- **Secrets stay out of logs.** `Header`, `StreamTicket`, `ArtworkRef`, `Person` and `AccountInfo` hide URLs and header values in `toString()`.
