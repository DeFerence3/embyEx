# Plugin API reference

API version 1. This page describes every call EmbyEx makes to a plugin: the AIDL method on the wire, the `MediaPluginService` method you override, when EmbyEx calls it, and what it does with your answer. Every type it mentions is described in [api-types.md](api-types.md). To build a first working plugin, start with [getting-started.md](getting-started.md).

The examples come from the [complete example plugin](example-plugin.md), a plugin for a fictional "Acme" media server. They use its helpers:

| Name | What it is |
|---|---|
| `api` | `AcmeApi`, a small HTTP client for the Acme server |
| `store` | `AccountStore`, where the plugin keeps signed-in accounts |
| `account(id)` | Reads an account from `store`, or throws `AUTH_REQUIRED` |
| `page(startIndex, limit)` | Turns paging values into Acme query parameters |
| `toItemPage`, `toMediaItem`, `text` | Read Acme JSON into SDK models |

## Contents

- [How a call works](#how-a-call-works)
- [Method index](#method-index)
- [Plugin calls](#plugin-calls): `getInfo`, `registerEvents`, `unregisterEvents`, `cancel`
- [Account calls](#account-calls): `verifyAccount`, `signOut`, `getServerInfo`
- [Catalogue calls](#catalogue-calls): `getLibraries`, `getSection`, `getChildren`, `search`, `getItem`, `setUserState`
- [Playback calls](#playback-calls): `resolvePlayback`, `reportPlayback`
- [Offline calls](#offline-calls): `resolveTransfer`, `getUserData`, `setUserData`
- [Home layout calls](#home-layout-calls): `getHomeLayout`, `setHomeLayout`
- [Events](#events)
- [Callbacks](#callbacks)

## How a call works

### Binding

1. EmbyEx looks for services with the action `app.deference.embyex.plugin.action.MEDIA_SERVER`, and reads their `API_VERSION` and `SETUP_ACTIVITY` meta-data.
2. The user reviews and trusts the plugin on the Plugins page. EmbyEx pins its signing certificate.
3. EmbyEx binds to the service with `BIND_AUTO_CREATE` the first time it needs it, and waits up to 10 seconds for the connection.
4. It calls `getInfo` once per binding to read your name, version and capabilities.
5. It unbinds one minute after its last call ends. While it listens for [events](#events), it stays bound.

If your process dies, EmbyEx's calls in progress fail, and it binds again on the next call.

### One request, one answer

`IMediaPlugin` is a `oneway` interface. EmbyEx sends a call and doesn't wait for the Binder transaction to return. Each call carries a callback, and the plugin answers by calling exactly one method on it, once: `onResult` (`onSuccess` for calls without a result) or `onError`.

```text
EmbyEx                                              Plugin
  |  getItem(ItemRequestParcel{requestId = 42}, IItemCallback)
  | ------------------------------------------------> |
  |                                                   |  MediaPluginService.getItem(ItemRequest)
  |                                                   |  runs as a coroutine on Dispatchers.IO
  |  IItemCallback.onResult(MediaItemParcel)          |
  | <------------------------------------------------ |
```

With the SDK you never see the callback. You return the result from a `suspend` function, or throw `PluginException`. The SDK reads the request parcel, runs your function, writes the result parcel and calls the callback.

### Request ids and cancelling

- Every request parcel starts with `long requestId`, chosen by EmbyEx and unique per call.
- EmbyEx calls `cancel(requestId)` when it no longer needs an answer, for example when the user leaves a screen or the call times out. The SDK cancels that call's coroutine and sends no answer.
- A call whose id is still running gets `INVALID_REQUEST`.
- Cancelling only helps if your work notices it. Suspending calls do. Wrap blocking I/O in `runInterruptible` so cancelling interrupts it, as `AcmeApi` does.

### Time limits

EmbyEx waits up to 30 seconds for each answer. After that it cancels the call and treats it as `TIMEOUT`. Keep your own network timeouts shorter, so your error reaches EmbyEx first.

### Size limits and paging

A Binder transaction holds about 1 MB, shared by every transaction your process has in flight. Lists therefore come in pages. These are the page sizes EmbyEx asks for today:

| Call | `limit` |
|---|---|
| `getChildren` | 100 |
| `search` | 60 |
| `getSection` for Continue watching | 20 |
| `getSection` for New in a library | 24 |
| `getSection` for Favorites | 24 |
| `getLibraries` | No paging. EmbyEx keeps the first 100. |

- Return at most `limit` items, starting at `startIndex`. EmbyEx ignores any extra items.
- Set `totalCount` when you know it. Without it EmbyEx can't tell whether more pages exist.
- Leave `streams`, `sources` and `people` empty in lists. `getItem` fills them.
- An answer that doesn't fit is reported to EmbyEx as `RESPONSE_TOO_LARGE`.

### Threading

Each call runs as its own coroutine on `Dispatchers.IO`, so calls run at the same time. EmbyEx asks for Home's rows in parallel, for example. Protect state your calls share. The SDK cancels every coroutine when the service is destroyed.

### Who may call

On every call, the SDK checks that the caller holds the bind permission and is signed with EmbyEx's release certificate. Any other caller gets `ACCESS_DENIED`, and its `registerEvents` and `cancel` calls are ignored. To test with your own build of EmbyEx, see [Every call fails](getting-started.md#every-call-fails-or-sign-in-never-finishes).

### What the SDK does before your code runs

- Answers `getInfo`, and handles `registerEvents`, `unregisterEvents` and `cancel`.
- Checks the request. A blank id or search term, a negative `startIndex` or a `limit` below 1 gets `INVALID_REQUEST`.
- Answers `UNSUPPORTED` for enum values newer than your SDK, such as a section kind added in a later version.
- Turns exceptions into errors. See [Errors](api-types.md#errors).

## Method index

Ids are the AIDL transaction codes. They are permanent: a method keeps its id forever.

| Id | AIDL method | Override | Required | Capability | EmbyEx calls it today |
|---|---|---|---|---|---|
| 0 | `getInfo` | handled by the SDK | | | yes |
| 1 | `registerEvents` | handled by the SDK | | | yes |
| 2 | `unregisterEvents` | handled by the SDK | | | yes |
| 3 | `cancel` | handled by the SDK | | | yes |
| 10 | `verifyAccount` | `verifyAccount` | yes | | yes |
| 11 | `signOut` | `signOut` | no | none needed | not yet |
| 12 | `getServerInfo` | `getServerInfo` | no | `SERVER_INFO` | yes |
| 20 | `getLibraries` | `getLibraries` | yes | | yes |
| 21 | `getSection` | `getSection` | yes | `FAVORITES` for the Favorites row | yes |
| 22 | `getChildren` | `getChildren` | yes | | yes |
| 23 | `search` | `search` | no | `SEARCH` | yes |
| 24 | `getItem` | `getItem` | yes | | yes |
| 25 | `setUserState` | `setUserState` | no | `FAVORITES`, `PLAYED_STATE`, `HIDE_FROM_RESUME` | yes |
| 30 | `resolvePlayback` | `resolvePlayback` | yes | | yes |
| 31 | `reportPlayback` | `reportPlayback` | no | `PROGRESS` | yes |
| 40 | `resolveTransfer` | `resolveTransfer` | no | `DOWNLOADS` | not yet |
| 41 | `getUserData` | `getUserData` | no | `USER_DATA_SYNC` | not yet |
| 42 | `setUserData` | `setUserData` | no | `USER_DATA_SYNC` | not yet |
| 50 | `getHomeLayout` | `getHomeLayout` | no | `HOME_LAYOUT_SYNC` | yes |
| 51 | `setHomeLayout` | `setHomeLayout` | no | `HOME_LAYOUT_SYNC` | yes |

Ids 0 to 9 are for the plugin itself, 10 to 19 for accounts, 20 to 29 for the catalogue, 30 to 39 for playback, 40 to 49 for offline use and 50 to 59 for the Home layout. Later versions add methods in the free ids of each group.

- **Required** methods are `abstract` in `MediaPluginService`.
- **Optional** methods answer `UNSUPPORTED` until you override them. EmbyEx calls one only when your `capabilities` list its capability. Override the method and add the capability together.
- **Not yet** means the method is part of the contract, but this version of EmbyEx doesn't call it. Implement it if you can, so your plugin is ready when EmbyEx does.

## Plugin calls

### getInfo (0)

```aidl
void getInfo(in InfoRequestParcel request, IInfoCallback callback) = 0;
```

The SDK answers it from your properties. You don't override the method.

| `PluginInfo` field | Comes from |
|---|---|
| `apiVersion` | `PluginContract.API_VERSION` of the SDK you build with |
| `displayName` | Your `displayName` |
| `versionName` | Your `versionName` |
| `capabilities` | Your `capabilities` |

EmbyEx shows the name and version on the Plugins page, cut to 80 characters each, and uses `capabilities` to choose which features to offer. It reads them once per binding, and an update of your app restarts your process, so a new version takes effect on the next binding.

```kotlin
override val displayName = "Acme Media Server"
override val versionName = "1.0"
override val capabilities = setOf(
    PluginCapability.SEARCH,
    PluginCapability.FAVORITES,
    PluginCapability.PLAYED_STATE,
    PluginCapability.PROGRESS,
)
```

### registerEvents (1) and unregisterEvents (2)

```aidl
void registerEvents(IPluginEvents events) = 1;
void unregisterEvents(IPluginEvents events) = 2;
```

The SDK keeps the listeners EmbyEx registers. You send events with `notifyChanged` and `notifyAccountInvalid`; see [Events](#events).

### cancel (3)

```aidl
void cancel(long requestId) = 3;
```

The SDK cancels the coroutine of the call with that `requestId`, if the same caller sent it, and sends no answer for it. Your code sees a `CancellationException` at its next suspension point. Let it pass: a `catch (e: Exception)` or `runCatching` would catch it too, so rethrow it first.

```kotlin
/** The server's announcement, or null when it can't be read. Never hides a cancellation. */
private suspend fun announcementOrNull(account: AcmeAccount): String? = try {
    api.get(account = account, path = listOf("api", "announcement")).text("message")
} catch (exception: CancellationException) {
    throw exception
} catch (_: Exception) {
    null
}
```

## Account calls

An account is one sign-in to your server. Your setup activity creates it and gives EmbyEx its id; see [Sign-in](plugin-contract.md#sign-in). EmbyEx stores the id and sends it with every call, as `accountId`. Your plugin keeps the credentials.

### verifyAccount (10)

```aidl
void verifyAccount(in VerifyAccountRequestParcel request, IAccountCallback callback) = 10;
```

```kotlin
protected abstract suspend fun verifyAccount(request: VerifyAccountRequest): AccountState
```

Required. Checks that an account still works, and describes it.

**When EmbyEx calls it.** Right after your setup activity returns an account id, at app start for the active account, and each time EmbyEx reconnects.

**Request.**

| Wire field | SDK field | Meaning |
|---|---|---|
| `long requestId` | | Set by EmbyEx; the SDK uses it. |
| `String accountId` | `accountId: String` | The id your setup activity returned |

**Answer.** An `AccountState`:

| State | Answer it when | EmbyEx then |
|---|---|---|
| `Connected(account)` | The credentials work | Uses the account and refreshes its image access |
| `SignInRequired` | The credentials stopped working, or you don't know the id | Asks the user to sign in again |
| `WrongServer` | A server answered, but not this account's | Tells the user and asks them to sign in again |
| `Unavailable` | You can't tell now, for example when the server is unreachable | Keeps the account and reports that it can't reach the server |

Rules for `Connected`:

- `account.accountId` must equal the request's `accountId`. Otherwise EmbyEx treats the answer as `Unavailable`.
- `serverId` and `userId` must be non-blank, at most 256 characters, without control characters. They must stay the same for the account: when they change on a reconnect, EmbyEx answers a different `serverId` with "wrong server" and a different `userId` with a new sign-in.
- `serverName` and `userName` are shown on one line, cut to 80 characters.
- `imageHeaders`, `imageOrigins` and `userImageUrl` give EmbyEx access to protected artwork. See [AccountInfo](api-types.md#accountinfo).

You can also throw: `AUTH_REQUIRED` and `NOT_FOUND` count as `SignInRequired`, `WRONG_SERVER` as `WrongServer`, and every other error as `Unavailable`.

```kotlin
override suspend fun verifyAccount(request: VerifyAccountRequest): AccountState {
    val account = store.get(id = request.accountId) ?: return AccountState.SignInRequired
    val me = try {
        api.get(account = account, path = listOf("api", "me"))
    } catch (exception: PluginException) {
        if (exception.code == ErrorCode.AUTH_REQUIRED) return AccountState.SignInRequired
        throw exception
    }
    if (me.getString("serverId") != account.serverId) return AccountState.WrongServer
    return AccountState.Connected(
        account = AccountInfo(
            accountId = account.id,
            serverId = account.serverId,
            userId = me.getString("userId"),
            serverName = me.getString("serverName"),
            userName = me.getString("userName"),
            userImageUrl = me.text("avatar")?.let { path -> account.absoluteUrl(path) },
            imageHeaders = listOf(Header(name = "Authorization", value = "Bearer ${me.getString("imageToken")}")),
            imageOrigins = listOf(account.origin),
        ),
    )
}
```

### signOut (11)

```aidl
void signOut(in SignOutRequestParcel request, IStatusCallback callback) = 11;
```

```kotlin
protected open suspend fun signOut(request: SignOutRequest): Unit
```

Optional, and needs no capability. EmbyEx doesn't call it yet.

**Contract.** EmbyEx calls it when the user removes an account. Forget the account's credentials, and end its session on the server if your server has sessions. EmbyEx forgets the account whatever you answer, so forget it locally first.

**Request.** `accountId`.

```kotlin
override suspend fun signOut(request: SignOutRequest) {
    val account = store.get(id = request.accountId) ?: return
    store.remove(id = account.id)
    api.send(account = account, method = "DELETE", path = listOf("api", "sessions", "current"))
}
```

### getServerInfo (12)

```aidl
void getServerInfo(in ServerInfoRequestParcel request, IServerCallback callback) = 12;
```

```kotlin
protected open suspend fun getServerInfo(request: ServerInfoRequest): ServerSummary
```

Capability: `SERVER_INFO`.

**When EmbyEx calls it.** When it shows the server's details. Without the capability, EmbyEx builds them from `AccountInfo.serverName` and your plugin's name and version.

**Request.** `accountId`.

**Answer.** A `ServerSummary`. Every field is optional. EmbyEx shows each on one line: names and versions cut to 80 characters, addresses to 300. Never put credentials in an address.

```kotlin
override suspend fun getServerInfo(request: ServerInfoRequest): ServerSummary {
    val account = account(id = request.accountId)
    val server = api.get(account = account, path = listOf("api", "server"))
    return ServerSummary(
        name = server.text("name"),
        productName = "Acme Media Server",
        version = server.text("version"),
        operatingSystem = server.text("os"),
        remoteAddress = account.serverUrl,
    )
}
```

## Catalogue calls

Catalogue calls return `MediaItem`s: libraries, folders, movies, series, seasons, episodes and videos. Ids are your own opaque strings. Keep them stable for an account: EmbyEx stores them in progress, downloads and the Home layout.

### getLibraries (20)

```aidl
void getLibraries(in LibrariesRequestParcel request, IItemPageCallback callback) = 20;
```

```kotlin
protected abstract suspend fun getLibraries(request: LibrariesRequest): ItemPage
```

Required.

**When EmbyEx calls it.** When it builds Home, which has a New in row per library, and when the user opens the Libraries tab.

**Request.** `accountId`. There is no paging: return every library. EmbyEx keeps the first 100.

**Answer.** An `ItemPage` of items with `kind = ItemKind.LIBRARY`. Set `libraryKind` to what the library holds, such as `MOVIES` or `TV_SHOWS`.

```kotlin
override suspend fun getLibraries(request: LibrariesRequest): ItemPage {
    val account = account(id = request.accountId)
    return api.get(account = account, path = listOf("api", "libraries")).toItemPage(account = account)
}
```

### getSection (21)

```aidl
void getSection(in SectionRequestParcel request, IItemPageCallback callback) = 21;
```

```kotlin
protected abstract suspend fun getSection(request: SectionRequest): ItemPage
```

Required. One page of a Home row.

**When EmbyEx calls it.** When it builds Home, once per visible row and in parallel, starting at index 0. A row that fails shows "Couldn't load" in its place and doesn't stop the others. When every row fails, EmbyEx reports that the server isn't available. When the user opens a row's See all screen, EmbyEx asks for the following pages.

**Request.**

| Wire field | SDK field | Meaning |
|---|---|---|
| `long requestId` | | Set by EmbyEx; the SDK uses it. |
| `String accountId` | `accountId: String` | The account |
| `SectionKindParcel kind` and `String libraryId` | `section: HomeSection` | Which row; see below |
| `int startIndex` | `startIndex: Int` | Index of the first item, from 0 |
| `int limit` | `limit: Int` | The most items to return |

| `HomeSection` | The row | Return | Asked for |
|---|---|---|---|
| `ContinueWatching` | Continue watching | Items the user started and didn't finish, most recent first | Always |
| `LatestInLibrary(libraryId)` | New in *library name* | The newest items added to that library, newest first | For each library shown on Home |
| `Favorites` | Favorites | The user's favorites | Only with the `FAVORITES` capability |

Without `HIDE_FROM_RESUME`, EmbyEx keeps a list of items the user removed from Continue watching on the device, and filters your answer with it.

`HomeSection` is a sealed type, so a `when` over it must handle every case:

```kotlin
override suspend fun getSection(request: SectionRequest): ItemPage {
    val account = account(id = request.accountId)
    val (endpoint, filter) = when (val section = request.section) {
        HomeSection.ContinueWatching -> "resume" to emptyMap()
        is HomeSection.LatestInLibrary -> "latest" to mapOf("library" to section.libraryId)
        HomeSection.Favorites -> "favorites" to emptyMap()
    }
    return api.get(
        account = account,
        path = listOf("api", endpoint),
        query = filter + page(startIndex = request.startIndex, limit = request.limit),
    ).toItemPage(account = account)
}
```

### getChildren (22)

```aidl
void getChildren(in ChildrenRequestParcel request, IItemPageCallback callback) = 22;
```

```kotlin
protected abstract suspend fun getChildren(request: ChildrenRequest): ItemPage
```

Required. One page of the items inside a library, folder, collection, series or season.

**When EmbyEx calls it.**

- When the user opens a library, folder or collection: the items in it.
- When the user opens a series: its seasons.
- When the user opens a season: its episodes.
- When an episode starts playing, to build the Up next queue: the episode's season (`seasonId`, or `parentId` when there is no season), then the series (`seriesId`) to find the next season, then that season.

**Request.**

| Wire field | SDK field | Meaning |
|---|---|---|
| `long requestId` | | Set by EmbyEx; the SDK uses it. |
| `String accountId` | `accountId: String` | The account |
| `String parentId` | `parentId: String` | The id of the library, folder, collection, series or season |
| `int startIndex` | `startIndex: Int` | Index of the first item, from 0 |
| `int limit` | `limit: Int` | The most items to return. EmbyEx asks for 100. |

**Answer.** An `ItemPage` in the order to show. For Up next, set each season's `indexNumber`, and each episode's `indexNumber`, `parentIndexNumber` and `seasonId` or `parentId`: EmbyEx orders the queue by them. Throw `NOT_FOUND` when the parent doesn't exist.

```kotlin
override suspend fun getChildren(request: ChildrenRequest): ItemPage {
    val account = account(id = request.accountId)
    return api.get(
        account = account,
        path = listOf("api", "items"),
        query = mapOf("parent" to request.parentId) + page(startIndex = request.startIndex, limit = request.limit),
    ).toItemPage(account = account)
}
```

### search (23)

```aidl
void search(in SearchRequestParcel request, IItemPageCallback callback) = 23;
```

```kotlin
protected open suspend fun search(request: SearchRequest): ItemPage
```

Capability: `SEARCH`. Without it, EmbyEx can't search the account.

**When EmbyEx calls it.** When the user searches in the Search tab. EmbyEx trims the term and asks for the first 60 results.

**Request.**

| Wire field | SDK field | Meaning |
|---|---|---|
| `long requestId` | | Set by EmbyEx; the SDK uses it. |
| `String accountId` | `accountId: String` | The account |
| `String term` | `term: String` | What the user typed. Never blank. |
| `int startIndex` | `startIndex: Int` | Index of the first item, from 0 |
| `int limit` | `limit: Int` | The most items to return |

**Answer.** An `ItemPage` of matching items, best match first. EmbyEx groups them by kind: movies, shows, seasons and episodes.

```kotlin
override suspend fun search(request: SearchRequest): ItemPage {
    val account = account(id = request.accountId)
    return api.get(
        account = account,
        path = listOf("api", "search"),
        query = mapOf("q" to request.term) + page(startIndex = request.startIndex, limit = request.limit),
    ).toItemPage(account = account)
}
```

### getItem (24)

```aidl
void getItem(in ItemRequestParcel request, IItemCallback callback) = 24;
```

```kotlin
protected abstract suspend fun getItem(request: ItemRequest): MediaItem
```

Required. One item, complete.

**When EmbyEx calls it.** When the user opens an item's details page, which is also where playback starts.

**Request.** `accountId` and `itemId`.

**Answer.** A `MediaItem` with everything you have: `overview`, `genres`, `people`, `userData`, and the `sources` and `streams` that list the item's files and their audio and subtitle tracks. Throw `NOT_FOUND` when the item doesn't exist.

```kotlin
override suspend fun getItem(request: ItemRequest): MediaItem {
    val account = account(id = request.accountId)
    return api.get(account = account, path = listOf("api", "items", request.itemId)).toMediaItem(account = account)
}
```

### setUserState (25)

```aidl
void setUserState(in UserStateRequestParcel request, IStatusCallback callback) = 25;
```

```kotlin
protected open suspend fun setUserState(request: UserStateRequest): Unit
```

Capabilities: one per kind of state.

**When EmbyEx calls it.**

| `kind` | When | Capability | Without it, EmbyEx |
|---|---|---|---|
| `FAVORITE` | The user adds or removes a favorite | `FAVORITES` | Hides the action and the Favorites row |
| `PLAYED` | The user marks an item watched or unwatched | `PLAYED_STATE` | Hides the action |
| `HIDDEN_FROM_RESUME` | The user removes an item from Continue watching | `HIDE_FROM_RESUME` | Keeps the hidden items on the device |

**Request.** `accountId`, `itemId`, `kind` and `value`: `true` sets the state, `false` clears it.

`UserStateKind` is an enum, so the `when` must also handle kinds you don't declare. EmbyEx never sends those, so answer `UNSUPPORTED`:

```kotlin
override suspend fun setUserState(request: UserStateRequest) {
    val account = account(id = request.accountId)
    val state = when (request.kind) {
        UserStateKind.FAVORITE -> "favorite"
        UserStateKind.PLAYED -> "watched"
        UserStateKind.HIDDEN_FROM_RESUME -> throw PluginException(code = ErrorCode.UNSUPPORTED)
    }
    api.send(
        account = account,
        method = if (request.value) "PUT" else "DELETE",
        path = listOf("api", "items", request.itemId, state),
    )
}
```

## Playback calls

### resolvePlayback (30)

```aidl
void resolvePlayback(in PlaybackRequestParcel request, IPlaybackCallback callback) = 30;
```

```kotlin
protected abstract suspend fun resolvePlayback(request: PlaybackRequest): PlaybackInfo
```

Required. Tells EmbyEx how to stream an item.

**When EmbyEx calls it.** Each time an item starts playing, including each next episode from Up next. EmbyEx asks only for the item that plays, never for the whole queue, and never reuses an answer.

**Request.**

| Wire field | SDK field | Meaning |
|---|---|---|
| `long requestId` | | Set by EmbyEx; the SDK uses it. |
| `String accountId` | `accountId: String` | The account |
| `String itemId` | `itemId: String` | The item to play |
| `String mediaSourceId` | `mediaSourceId: String?` | The file to play. `null` lets you choose; EmbyEx sends `null` today. |
| `long startPositionMs` | `startPosition: Duration` | Where playback will start, such as the resume point |

`startPosition` is a hint for servers that transcode. The stream's timeline must still start at the beginning of the item, because EmbyEx seeks to the position itself.

**Answer.** A `PlaybackInfo`:

- `stream`: a `StreamTicket`, the URL EmbyEx plays plus the headers it sends. The URL must be absolute `http` or `https`, at most 4,096 characters, or the call fails. EmbyEx keeps at most 16 headers.
- `playSessionId` and `mediaSourceId`: optional. EmbyEx sends them back in `reportPlayback`.

Use credentials that only open this stream and expire, not the account's own token. Prefer a header to a token in the URL. EmbyEx never stores tickets and never logs their URLs or headers.

```kotlin
override suspend fun resolvePlayback(request: PlaybackRequest): PlaybackInfo {
    val account = account(id = request.accountId)
    val body = JSONObject().put("startSeconds", request.startPosition.inWholeSeconds)
    request.mediaSourceId?.let { fileId -> body.put("fileId", fileId) }
    val play = api.send(
        account = account,
        method = "POST",
        path = listOf("api", "items", request.itemId, "play"),
        body = body,
    )
    return PlaybackInfo(
        stream = StreamTicket(
            url = account.absoluteUrl(play.getString("streamUrl")),
            headers = listOf(Header(name = "Authorization", value = "Bearer ${play.getString("streamToken")}")),
            expiresAt = Instant.fromEpochSeconds(play.getLong("expiresAt")),
        ),
        playSessionId = play.getString("sessionId"),
        mediaSourceId = play.getString("fileId"),
    )
}
```

### reportPlayback (31)

```aidl
void reportPlayback(in PlaybackReportRequestParcel request, IStatusCallback callback) = 31;
```

```kotlin
protected open suspend fun reportPlayback(request: PlaybackReportRequest): Unit
```

Capability: `PROGRESS`. Without it, EmbyEx reports nothing and keeps no progress of its own for the account.

**When EmbyEx calls it.**

| `event` | Sent |
|---|---|
| `STARTED` | Once per stream, just before its first `PROGRESS` |
| `PROGRESS` | When playback starts, every 10 seconds while the player is open, after a seek, when playback pauses or resumes, and with `paused = true` when EmbyEx goes to the background |
| `STOPPED` | When the player closes, or moves to another item. EmbyEx then reloads Home, so Continue watching shows the new position. |

**Request.**

| Wire field | SDK field | Meaning |
|---|---|---|
| `long requestId` | | Set by EmbyEx; the SDK uses it. |
| `String accountId` | `accountId: String` | The account |
| `String playSessionId` | `playSessionId: String?` | From your `PlaybackInfo` |
| `String itemId` | `itemId: String` | The item playing |
| `String mediaSourceId` | `mediaSourceId: String?` | From your `PlaybackInfo` |
| `PlaybackEventParcel event` | `event: PlaybackEvent` | See above |
| `long positionMs` | `position: Duration` | The playback position |
| `boolean paused` | `paused: Boolean` | Whether playback is paused |

```kotlin
override suspend fun reportPlayback(request: PlaybackReportRequest) {
    val account = account(id = request.accountId)
    val state = when (request.event) {
        PlaybackEvent.STARTED -> "started"
        PlaybackEvent.PROGRESS -> "playing"
        PlaybackEvent.STOPPED -> "stopped"
    }
    val body = JSONObject()
        .put("state", state)
        .put("positionSeconds", request.position.inWholeSeconds)
        .put("paused", request.paused)
    request.playSessionId?.let { sessionId -> body.put("sessionId", sessionId) }
    api.send(
        account = account,
        method = "POST",
        path = listOf("api", "items", request.itemId, "progress"),
        body = body,
    )
}
```

## Offline calls

These calls let EmbyEx download from your server and sync progress made offline. EmbyEx doesn't download from plugin accounts yet, so it doesn't make them today.

### resolveTransfer (40)

```aidl
void resolveTransfer(in TransferRequestParcel request, ITicketCallback callback) = 40;
```

```kotlin
protected open suspend fun resolveTransfer(request: TransferRequest): StreamTicket
```

Capability: `DOWNLOADS`. Gives EmbyEx short-lived access to one file to download. EmbyEx asks again for each download attempt and each resume.

**Request.** A sealed `TransferRequest`, built from the wire field `TransferKindParcel kind`:

| SDK type | Wire `kind` | Fields | The file |
|---|---|---|---|
| `TransferRequest.Media` | `MEDIA` | `itemId`, `mediaSourceId` (`null` lets you choose) | The media file |
| `TransferRequest.Subtitle` | `SUBTITLE` | `itemId`, `streamIndex`, `mediaSourceId` | An external subtitle file, by its `MediaStream.index` |
| `TransferRequest.Artwork` | `ARTWORK` | `itemId`, `kind` (`ArtworkKind`) | One image |

**Answer.** A `StreamTicket` with the same limits as for playback. Set `MediaItem.canDownload` on items the user may download.

```kotlin
override suspend fun resolveTransfer(request: TransferRequest): StreamTicket {
    val account = account(id = request.accountId)
    val path = when (request) {
        is TransferRequest.Media -> listOf("api", "items", request.itemId, "download")
        is TransferRequest.Subtitle -> listOf("api", "items", request.itemId, "subtitles", request.streamIndex.toString())
        is TransferRequest.Artwork -> listOf("api", "items", request.itemId, "images", request.kind.name.lowercase())
    }
    val grant = api.send(account = account, method = "POST", path = path)
    return StreamTicket(
        url = account.absoluteUrl(grant.getString("url")),
        headers = listOf(Header(name = "Authorization", value = "Bearer ${grant.getString("token")}")),
        expiresAt = Instant.fromEpochSeconds(grant.getLong("expiresAt")),
    )
}
```

### getUserData (41)

```aidl
void getUserData(in UserDataRequestParcel request, IUserDataCallback callback) = 41;
```

```kotlin
protected open suspend fun getUserData(request: UserDataRequest): UserData
```

Capability: `USER_DATA_SYNC`. The user's state for one item, so EmbyEx can merge it with progress made offline.

**Request.** `accountId` and `itemId`.

```kotlin
override suspend fun getUserData(request: UserDataRequest): UserData {
    val account = account(id = request.accountId)
    val state = api.get(account = account, path = listOf("api", "items", request.itemId, "state"))
    return UserData(
        position = state.optLong("progressSeconds").takeIf { it > 0 }?.seconds,
        played = state.optBoolean("watched"),
        favorite = state.optBoolean("favorite"),
        playCount = state.optInt("playCount", -1).takeIf { it >= 0 },
        lastPlayedAt = state.optLong("lastPlayed").takeIf { it > 0 }?.let { seconds -> Instant.fromEpochSeconds(seconds) },
    )
}
```

### setUserData (42)

```aidl
void setUserData(in SetUserDataRequestParcel request, IStatusCallback callback) = 42;
```

```kotlin
protected open suspend fun setUserData(request: SetUserDataRequest): Unit
```

Capability: `USER_DATA_SYNC`. Replaces the user's state for one item with `userData`, for example to upload progress made offline.

**Request.** `accountId`, `itemId` and `userData`.

```kotlin
override suspend fun setUserData(request: SetUserDataRequest) {
    val account = account(id = request.accountId)
    val data = request.userData
    val body = JSONObject()
        .put("progressSeconds", data.position?.inWholeSeconds ?: 0)
        .put("watched", data.played)
        .put("favorite", data.favorite)
    api.send(
        account = account,
        method = "PUT",
        path = listOf("api", "items", request.itemId, "state"),
        body = body,
    )
}
```

## Home layout calls

The Home layout is which rows Home shows, and in which order. EmbyEx writes it as a string in its own format. With `HOME_LAYOUT_SYNC`, your server keeps it per account, so it follows the user across devices.

Without the capability, EmbyEx saves the layout on the device, per account, and Settings says so. When an update of your plugin adds the capability, EmbyEx first sends your server the changes the user made on the device in the meantime.

### getHomeLayout (50)

```aidl
void getHomeLayout(in HomeLayoutRequestParcel request, IHomeLayoutCallback callback) = 50;
```

```kotlin
protected open suspend fun getHomeLayout(request: HomeLayoutRequest): HomeLayout?
```

Capability: `HOME_LAYOUT_SYNC`. Return the stored string unchanged, or `null` when none is stored.

**Request.** `accountId`.

```kotlin
override suspend fun getHomeLayout(request: HomeLayoutRequest): HomeLayout? {
    val account = account(id = request.accountId)
    val settings = api.get(account = account, path = listOf("api", "settings", "embyex-home"))
    return settings.text("value")?.let { value -> HomeLayout(value = value) }
}
```

### setHomeLayout (51)

```aidl
void setHomeLayout(in SetHomeLayoutRequestParcel request, IStatusCallback callback) = 51;
```

```kotlin
protected open suspend fun setHomeLayout(request: SetHomeLayoutRequest): Unit
```

Capability: `HOME_LAYOUT_SYNC`. Store `layout.value` exactly as sent. It is at most 65,536 characters. Don't parse it: its format belongs to EmbyEx and may change.

**Request.** `accountId` and `layout`.

```kotlin
override suspend fun setHomeLayout(request: SetHomeLayoutRequest) {
    val account = account(id = request.accountId)
    api.send(
        account = account,
        method = "PUT",
        path = listOf("api", "settings", "embyex-home"),
        body = JSONObject().put("value", request.layout.value),
    )
}
```

## Events

```aidl
oneway interface IPluginEvents {
    void onChanged(String accountId) = 0;
    void onAccountInvalid(String accountId) = 1;
}
```

Events let your plugin tell EmbyEx about changes it didn't ask for. Send them with the `MediaPluginService` methods:

| Method | Send it when | EmbyEx then |
|---|---|---|
| `notifyChanged(accountId)` | Content or user data changed on the server, for example media was added or another device played something | Reloads, at most once every 5 seconds however often you send it |
| `notifyAccountInvalid(accountId)` | The account's credentials stopped working, and you learned it outside a call | Asks the user to sign in again |

- EmbyEx listens while it is visible and one of your accounts is active. It ignores events about your other accounts.
- When your process restarts, EmbyEx registers again, after a growing delay.
- Events are hints. Under load Binder may drop them, so never rely on one arriving.
- A call that fails with `AUTH_REQUIRED` already makes EmbyEx ask for a new sign-in. You don't need to send `notifyAccountInvalid` as well.

```kotlin
/** Called by your connection to the server, such as a WebSocket, when the server reports a change. */
private fun onServerEvent(accountId: String, type: String) {
    when (type) {
        "library-updated", "user-data-changed" -> notifyChanged(accountId = accountId)
        "session-revoked" -> notifyAccountInvalid(accountId = accountId)
    }
}
```

## Callbacks

Each call's last argument is a callback. With the SDK you never call one yourself; this is what the SDK does for you.

| Callback | Success | Result | Used by |
|---|---|---|---|
| `IInfoCallback` | `onResult` | `PluginInfoParcel` | `getInfo` |
| `IAccountCallback` | `onResult` | `AccountStateParcel` | `verifyAccount` |
| `IServerCallback` | `onResult` | `ServerSummaryParcel` | `getServerInfo` |
| `IItemPageCallback` | `onResult` | `ItemPageParcel` | `getLibraries`, `getSection`, `getChildren`, `search` |
| `IItemCallback` | `onResult` | `MediaItemParcel` | `getItem` |
| `IPlaybackCallback` | `onResult` | `PlaybackInfoParcel` | `resolvePlayback` |
| `ITicketCallback` | `onResult` | `StreamTicketParcel` | `resolveTransfer` |
| `IUserDataCallback` | `onResult` | `UserDataParcel` | `getUserData` |
| `IHomeLayoutCallback` | `onResult` | `HomeLayoutParcel` | `getHomeLayout` |
| `IStatusCallback` | `onSuccess` | none | `signOut`, `setUserState`, `reportPlayback`, `setUserData`, `setHomeLayout` |

Every callback also has `onError(in PluginErrorParcel error) = 1`. Success methods have id 0.

- The plugin calls exactly one method of the callback, once.
- After `cancel`, it calls none.
- Callbacks are `oneway` too. When EmbyEx's process has died, the call fails with `RemoteException`, and the SDK ignores it because nobody is waiting.
