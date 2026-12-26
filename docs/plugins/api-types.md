# Plugin API types

API version 1. Every value a plugin and EmbyEx exchange exists twice: as an AIDL parcelable on the wire, whose name ends in `Parcel`, and as the Kotlin class you use from the SDK. The SDK converts between them, so you only write the Kotlin side. The tables below show both, so you can also read the AIDL files.

For the calls that use these types, see [api-reference.md](api-reference.md).

## Contents

- [Conventions](#conventions)
- [What EmbyEx accepts](#what-embyex-accepts)
- Results: [PluginInfo](#plugininfo), [AccountState](#accountstate), [AccountInfo](#accountinfo), [Header](#header), [ServerSummary](#serversummary), [ItemPage](#itempage), [MediaItem](#mediaitem), [ArtworkRef](#artworkref), [UserData](#userdata), [MediaSource](#mediasource), [MediaStream](#mediastream), [Person](#person), [PlaybackInfo](#playbackinfo), [StreamTicket](#streamticket), [HomeLayout](#homelayout)
- [Requests](#requests)
- [Enums](#enums)
- [Errors](#errors)

## Conventions

| Topic | On the wire | In the SDK |
|---|---|---|
| Unknown values | A sentinel: `-1`, `0`, `null` or a special constant, as each field says | `null` |
| Durations | `long` milliseconds, in fields ending in `Ms` | `kotlin.time.Duration` |
| Dates | `long` milliseconds since 1970-01-01 UTC | `kotlin.time.Instant` |
| Lists | `@nullable` arrays; `null` means empty | `List` or `Set`, empty by default |
| Ids | `String` | `String`, opaque to EmbyEx |

- **Ids** are yours. EmbyEx never parses them, but stores them and sends them back, so they must stay the same for an account.
- **URLs** are absolute `http` or `https`, with no spaces.
- **Text** shown on one line, such as names and ids, must not contain line breaks or other control characters.
- **Never put secrets in text.** Names, overviews and error messages may be shown and logged. Credentials belong only in `Header` values, and only for the servers that need them.

## What EmbyEx accepts

Plugins are untrusted, so EmbyEx checks what they send.

- **A list entry** that breaks a rule is dropped, and the rest of the list is kept. This applies to items in pages, and to streams, sources, people, artwork and headers.
- **A single result** that breaks a rule fails the whole call. This applies to the item from `getItem`, a ticket, playback info, an account and a Home layout.
- **Too much** is cut: longer text is shortened, and longer lists keep their first entries.

| What | Limit |
|---|---|
| Ids | 256 characters |
| Names: plugin, version, account, server, user, person, genre | 80 characters |
| Item, series and season titles, and source names | 300 characters |
| Overviews and other free text | 10,000 characters |
| URLs | 4,096 characters |
| Libraries | 100 |
| Genres per item | 20 |
| People per item | 100 |
| Streams per item or source | 64 |
| Sources per item | 16 |
| Headers per ticket, and image headers per account | 16, the first of each name |
| Header names | 128 characters, an HTTP token (RFC 9110) |
| Header values | 4,096 characters, one line |
| Image origins per account | 16 |
| Home layout | 65,536 characters |
| Items per page | The request's `limit` |

## Results

### PluginInfo

Your plugin's name, version and features. The SDK builds it from your service's properties; you never create one. See [getInfo](api-reference.md#getinfo-0).

| Wire (`PluginInfoParcel`) | SDK (`PluginInfo`) | Meaning |
|---|---|---|
| `int apiVersion = 0` | `apiVersion: Int` | The contract version, `PluginContract.API_VERSION` |
| `String displayName` | `displayName: String` | The name EmbyEx shows |
| `@nullable String versionName` | `versionName: String?` | The version EmbyEx shows next to the name |
| `@nullable PluginCapabilityParcel[] capabilities` | `capabilities: Set<PluginCapability>` | The optional features you implement |

### AccountState

The answer to `verifyAccount`. A sealed interface in the SDK. On the wire, an `AccountStateParcel` with two fields: `AccountStatusParcel status = UNAVAILABLE` and `@nullable AccountInfoParcel account`.

| Wire | SDK |
|---|---|
| `status = CONNECTED`, `account` set | `AccountState.Connected(account: AccountInfo)` |
| `status = SIGN_IN_REQUIRED` | `AccountState.SignInRequired` |
| `status = WRONG_SERVER` | `AccountState.WrongServer` |
| `status = UNAVAILABLE` | `AccountState.Unavailable` |

`CONNECTED` without an account is malformed and fails the call. See [verifyAccount](api-reference.md#verifyaccount-10) for when to answer each state.

### AccountInfo

Describes a connected account.

| Wire (`AccountInfoParcel`) | SDK (`AccountInfo`) | Meaning |
|---|---|---|
| `String accountId` | `accountId: String` | Must equal the id EmbyEx asked about |
| `String serverId` | `serverId: String` | Your server's id. Must not change for the account. |
| `String userId` | `userId: String` | The user's id on that server. Must not change for the account. |
| `String serverName` | `serverName: String` | Shown as the server's name |
| `String userName` | `userName: String` | Shown as the signed-in user |
| `@nullable String userImageUrl` | `userImageUrl: String? = null` | The user's picture |
| `@nullable HeaderParcel[] imageHeaders` | `imageHeaders: List<Header> = emptyList()` | Headers EmbyEx sends when it loads images |
| `@nullable String[] imageOrigins` | `imageOrigins: List<String> = emptyList()` | The servers that receive `imageHeaders` |

Artwork and the user's picture load straight from their URLs. When your server needs credentials for images:

- Put them in `imageHeaders`, and list your servers in `imageOrigins`, each as `scheme://host:port` with no path, such as `https://media.example.com:8443`. The port may be left out when it is the scheme's default.
- EmbyEx sends the headers only to those origins: never to other servers, never on a redirect to another origin, and never with Emby credentials.
- EmbyEx keeps them in memory only, and replaces them each time it calls `verifyAccount`.
- Prefer a credential that can only read images, if your server offers one.

`toString()` hides `userImageUrl` and the header values.

### Header

One HTTP header for EmbyEx to send.

| Wire (`HeaderParcel`) | SDK (`Header`) | Meaning |
|---|---|---|
| `String name` | `name: String` | An HTTP token (RFC 9110), such as `Authorization` |
| `String value` | `value: String` | One line, without CR or LF |

`toString()` hides the value. Never log headers yourself.

### ServerSummary

Details of the account's server, for [getServerInfo](api-reference.md#getserverinfo-12). Every field is optional.

| Wire (`ServerSummaryParcel`) | SDK (`ServerSummary`) | Meaning |
|---|---|---|
| `@nullable String name` | `name: String? = null` | The server's name |
| `@nullable String productName` | `productName: String? = null` | The server software, such as "Acme Media Server" |
| `@nullable String version` | `version: String? = null` | The server software's version |
| `@nullable String operatingSystem` | `operatingSystem: String? = null` | The server's operating system |
| `@nullable String localAddress` | `localAddress: String? = null` | The address on the local network |
| `@nullable String remoteAddress` | `remoteAddress: String? = null` | The address from outside |

### ItemPage

One page of a list.

| Wire (`ItemPageParcel`) | SDK (`ItemPage`) | Meaning |
|---|---|---|
| `@nullable MediaItemParcel[] items` | `items: List<MediaItem>` | At most the request's `limit` items |
| `int totalCount = -1` | `totalCount: Int? = null` | How many items the whole list has. `-1` or `null` means unknown. |

### MediaItem

One library, folder, collection, movie, series, season, episode or video.

| Wire (`MediaItemParcel`) | SDK (`MediaItem`) | Meaning |
|---|---|---|
| `String id` | `id: String` | Required. Stable for the account. |
| `ItemKindParcel kind = UNKNOWN` | `kind: ItemKind` | What the item is |
| `String name` | `name: String` | Required. The title. |
| `LibraryKindParcel libraryKind = UNKNOWN` | `libraryKind: LibraryKind = UNKNOWN` | For libraries: what the library holds |
| `boolean isFolder = false` | `isFolder: Boolean = false` | Whether it contains items. EmbyEx decides from `kind`, and uses this only for `UNKNOWN`. |
| `@nullable String overview` | `overview: String? = null` | The description |
| `@nullable String[] genres` | `genres: List<String> = emptyList()` | Genre names |
| `int productionYear = 0` | `productionYear: Int? = null` | `0` means unknown |
| `@nullable String officialRating` | `officialRating: String? = null` | The age rating, such as "PG-13" |
| `float communityRating = -1.0f` | `communityRating: Float? = null` | 0 to 10. A negative value means unknown. |
| `long runtimeMs = -1` | `runtime: Duration? = null` | `-1` means unknown |
| `long premiereDateMs = UNKNOWN_DATE_MS` | `premiereDate: Instant? = null` | When it was first released. Dates before 1970 are negative, so unknown is `MediaItemParcel.UNKNOWN_DATE_MS`, `Long.MIN_VALUE`. |
| `@nullable String parentId` | `parentId: String? = null` | The library, folder or season it is in |
| `@nullable String seriesId` | `seriesId: String? = null` | For seasons and episodes |
| `@nullable String seriesName` | `seriesName: String? = null` | For seasons and episodes |
| `@nullable String seasonId` | `seasonId: String? = null` | For episodes |
| `@nullable String seasonName` | `seasonName: String? = null` | For episodes |
| `int indexNumber = -1` | `indexNumber: Int? = null` | The episode or season number. `-1` means unknown. |
| `int parentIndexNumber = -1` | `parentIndexNumber: Int? = null` | An episode's season number. `-1` means unknown. |
| `@nullable String container` | `container: String? = null` | The file format, such as `mkv` |
| `@nullable ArtworkRefParcel[] artwork` | `artwork: List<ArtworkRef> = emptyList()` | Images, at most one of each kind |
| `@nullable UserDataParcel userData` | `userData: UserData? = null` | The user's progress, watched state and favorite |
| `@nullable MediaStreamParcel[] streams` | `streams: List<MediaStream> = emptyList()` | The video, audio and subtitle streams of the default source |
| `@nullable MediaSourceParcel[] sources` | `sources: List<MediaSource> = emptyList()` | The item's files |
| `@nullable PersonParcel[] people` | `people: List<Person> = emptyList()` | Cast and crew |
| `boolean canDownload = false` | `canDownload: Boolean = false` | Whether the user may download it |

- **In lists**, leave `streams`, `sources` and `people` empty to keep pages small. `getItem` fills them.
- **Folders.** `LIBRARY`, `FOLDER`, `COLLECTION`, `SERIES` and `SEASON` items contain other items; EmbyEx opens them with `getChildren`. `MOVIE`, `EPISODE` and `VIDEO` items play.
- **Episodes** need `seriesId`, `seasonId` (or `parentId`), `indexNumber` and `parentIndexNumber` for Up next to find the next episode.

### ArtworkRef

One image of an item.

| Wire (`ArtworkRefParcel`) | SDK (`ArtworkRef`) | Meaning |
|---|---|---|
| `ArtworkKindParcel kind = PRIMARY` | `kind: ArtworkKind` | Which image |
| `String url` | `url: String` | An absolute `http` or `https` URL |

EmbyEx keeps the first image of each kind. For images that need credentials, see [AccountInfo](#accountinfo). `toString()` hides the URL.

### UserData

The signed-in user's state for one item.

| Wire (`UserDataParcel`) | SDK (`UserData`) | Meaning |
|---|---|---|
| `long positionMs = 0` | `position: Duration? = null` | The resume position. `0` or `null` means none. |
| `boolean played = false` | `played: Boolean = false` | Watched |
| `boolean favorite = false` | `favorite: Boolean = false` | A favorite |
| `int playCount = -1` | `playCount: Int? = null` | How often it was played. `-1` means unknown. |
| `long lastPlayedAtMs = 0` | `lastPlayedAt: Instant? = null` | When it was last played. `0` means unknown. |

### MediaSource

One playable version of an item, usually one file.

| Wire (`MediaSourceParcel`) | SDK (`MediaSource`) | Meaning |
|---|---|---|
| `String id` | `id: String` | Required. Sent back as `mediaSourceId`. |
| `@nullable String name` | `name: String? = null` | Shown when an item has several versions, such as "4K" |
| `@nullable String container` | `container: String? = null` | The file format |
| `long sizeBytes = -1` | `sizeBytes: Long? = null` | `-1` means unknown |
| `long runtimeMs = -1` | `runtime: Duration? = null` | `-1` means unknown |
| `@nullable MediaStreamParcel[] streams` | `streams: List<MediaStream> = emptyList()` | Its streams |

### MediaStream

One video, audio or subtitle stream of a source.

| Wire (`MediaStreamParcel`) | SDK (`MediaStream`) | Meaning |
|---|---|---|
| `StreamKindParcel kind = UNKNOWN` | `kind: StreamKind` | Video, audio or subtitle |
| `int index = -1` | `index: Int? = null` | Your server's index for the stream. `-1` means unknown. |
| `@nullable String codec` | `codec: String? = null` | Such as `h264`, `aac` or `subrip` |
| `@nullable String language` | `language: String? = null` | An ISO 639 code, such as `eng` |
| `@nullable String displayLanguage` | `displayLanguage: String? = null` | The language's name to show |
| `@nullable String title` | `title: String? = null` | The stream's title, such as "Commentary" |
| `int width = 0` | `width: Int? = null` | Pixels. `0` means unknown. |
| `int height = 0` | `height: Int? = null` | Pixels. `0` means unknown. |
| `boolean isDefault = false` | `isDefault: Boolean = false` | Chosen by default |
| `boolean isForced = false` | `isForced: Boolean = false` | Forced subtitles |
| `boolean isExternal = false` | `isExternal: Boolean = false` | A separate file, such as an `.srt` next to the video |
| `boolean isText = false` | `isText: Boolean = false` | Text subtitles, as opposed to images such as PGS |
| `@nullable String format` | `format: String? = null` | The subtitle format, such as `srt` or `ass` |

### Person

One cast or crew member.

| Wire (`PersonParcel`) | SDK (`Person`) | Meaning |
|---|---|---|
| `String id` | `id: String` | Required |
| `String name` | `name: String` | Required |
| `@nullable String role` | `role: String? = null` | The character, for actors |
| `PersonKindParcel kind = OTHER` | `kind: PersonKind = OTHER` | Actor, director and so on |
| `@nullable String imageUrl` | `imageUrl: String? = null` | An absolute `http` or `https` URL |

`toString()` hides `imageUrl`.

### PlaybackInfo

How to stream an item, for [resolvePlayback](api-reference.md#resolveplayback-30).

| Wire (`PlaybackInfoParcel`) | SDK (`PlaybackInfo`) | Meaning |
|---|---|---|
| `StreamTicketParcel stream` | `stream: StreamTicket` | What EmbyEx plays |
| `@nullable String playSessionId` | `playSessionId: String? = null` | Your server's session, sent back in `reportPlayback` |
| `@nullable String mediaSourceId` | `mediaSourceId: String? = null` | The source you chose, sent back in `reportPlayback` |

### StreamTicket

Short-lived access to one HTTP or HTTPS resource: a stream, or a file to download.

| Wire (`StreamTicketParcel`) | SDK (`StreamTicket`) | Meaning |
|---|---|---|
| `String url` | `url: String` | An absolute `http` or `https` URL, at most 4,096 characters |
| `@nullable HeaderParcel[] headers` | `headers: List<Header> = emptyList()` | Headers EmbyEx sends with each request for this URL |
| `long expiresAtMs = 0` | `expiresAt: Instant? = null` | When the access ends. `0` means unknown. |

EmbyEx never stores tickets, never reuses one for another playback, and never logs the URL or headers. `toString()` hides the URL and shows only the number of headers.

### HomeLayout

EmbyEx's Home layout, which your server stores without reading it. See [Home layout calls](api-reference.md#home-layout-calls).

| Wire (`HomeLayoutParcel`) | SDK | Meaning |
|---|---|---|
| `@nullable String layout` | `HomeLayout?`, with `value: String` | The stored layout. `null` means none is stored. |

## Requests

Every request parcel starts with `long requestId = 0`, chosen by EmbyEx and unique per call; the SDK uses it to cancel calls, and leaves it out of the request classes. Every request except `InfoRequestParcel` carries `String accountId`.

| Wire | SDK | Other fields |
|---|---|---|
| `InfoRequestParcel` | none: the SDK answers | |
| `VerifyAccountRequestParcel` | `VerifyAccountRequest` | |
| `SignOutRequestParcel` | `SignOutRequest` | |
| `ServerInfoRequestParcel` | `ServerInfoRequest` | |
| `LibrariesRequestParcel` | `LibrariesRequest` | |
| `SectionRequestParcel` | `SectionRequest` | `section: HomeSection`, from the wire's `SectionKindParcel kind` and `@nullable String libraryId`; `startIndex: Int` (wire default `0`); `limit: Int` (wire default `50`) |
| `ChildrenRequestParcel` | `ChildrenRequest` | `parentId: String`; `startIndex: Int`; `limit: Int` |
| `SearchRequestParcel` | `SearchRequest` | `term: String`; `startIndex: Int`; `limit: Int` |
| `ItemRequestParcel` | `ItemRequest` | `itemId: String` |
| `UserStateRequestParcel` | `UserStateRequest` | `itemId: String`; `kind: UserStateKind`; `value: Boolean` |
| `PlaybackRequestParcel` | `PlaybackRequest` | `itemId: String`; `mediaSourceId: String?`; `startPosition: Duration`, from the wire's `long startPositionMs` |
| `PlaybackReportRequestParcel` | `PlaybackReportRequest` | `itemId: String`; `event: PlaybackEvent`; `position: Duration`, from `long positionMs`; `paused: Boolean`; `playSessionId: String?`; `mediaSourceId: String?` |
| `TransferRequestParcel` | `TransferRequest` | A sealed type, from the wire's `TransferKindParcel kind`; see below |
| `UserDataRequestParcel` | `UserDataRequest` | `itemId: String` |
| `SetUserDataRequestParcel` | `SetUserDataRequest` | `itemId: String`; `userData: UserData` |
| `HomeLayoutRequestParcel` | `HomeLayoutRequest` | |
| `SetHomeLayoutRequestParcel` | `SetHomeLayoutRequest` | `layout: HomeLayout`, from the wire's `String layout` |

### HomeSection

Which Home row a `SectionRequest` asks for.

| Wire `kind` | `libraryId` | SDK |
|---|---|---|
| `CONTINUE_WATCHING` | not used | `HomeSection.ContinueWatching` |
| `LATEST_IN_LIBRARY` | required | `HomeSection.LatestInLibrary(libraryId: String)` |
| `FAVORITES` | not used | `HomeSection.Favorites` |

### TransferRequest

Which file a `resolveTransfer` call asks for.

| Wire `kind` | Wire fields used | SDK |
|---|---|---|
| `MEDIA` | `itemId`, `mediaSourceId` | `TransferRequest.Media(accountId, itemId, mediaSourceId: String?)` |
| `SUBTITLE` | `itemId`, `streamIndex`, `mediaSourceId` | `TransferRequest.Subtitle(accountId, itemId, streamIndex: Int, mediaSourceId: String?)` |
| `ARTWORK` | `itemId`, `artworkKind` | `TransferRequest.Artwork(accountId, itemId, kind: ArtworkKind)` |

## Enums

On the wire, enums are AIDL `int` enums with fixed numbers, named with a `Parcel` suffix (`ItemKindParcel`). The SDK has a Kotlin `enum class` of the same name without the suffix. Values are only ever added, so each enum says what happens to a value a side doesn't know yet.

### ItemKind

| Value | Number | Meaning |
|---|---|---|
| `UNKNOWN` | 0 | Not known. EmbyEx uses `isFolder` to decide whether it contains items. |
| `MOVIE` | 1 | A movie |
| `SERIES` | 2 | A TV series; contains seasons |
| `SEASON` | 3 | A season; contains episodes |
| `EPISODE` | 4 | An episode |
| `LIBRARY` | 5 | A top-level library |
| `FOLDER` | 6 | A folder |
| `VIDEO` | 7 | Any other video |
| `COLLECTION` | 8 | A collection of items |

Unknown values mean `UNKNOWN`.

### LibraryKind

| Value | Number |
|---|---|
| `UNKNOWN` | 0 |
| `MOVIES` | 1 |
| `TV_SHOWS` | 2 |
| `HOME_VIDEOS` | 3 |
| `MIXED` | 4 |
| `COLLECTIONS` | 5 |
| `MUSIC_VIDEOS` | 6 |

Unknown values mean `UNKNOWN`.

### ArtworkKind

| Value | Number | Meaning |
|---|---|---|
| `PRIMARY` | 0 | The poster or main image |
| `BACKDROP` | 1 | A wide background image |
| `LOGO` | 2 | The title as a logo |
| `THUMB` | 3 | A wide thumbnail, such as an episode still |

Artwork with an unknown kind is dropped.

### PersonKind

| Value | Number |
|---|---|
| `OTHER` | 0 |
| `ACTOR` | 1 |
| `DIRECTOR` | 2 |
| `WRITER` | 3 |
| `PRODUCER` | 4 |
| `GUEST_STAR` | 5 |

Unknown values mean `OTHER`.

### StreamKind

| Value | Number |
|---|---|
| `UNKNOWN` | 0 |
| `VIDEO` | 1 |
| `AUDIO` | 2 |
| `SUBTITLE` | 3 |

Unknown values mean `UNKNOWN`.

### PluginCapability

| Value | Number | Lets EmbyEx call |
|---|---|---|
| `SEARCH` | 1 | `search` |
| `FAVORITES` | 2 | `setUserState` with `FAVORITE`, and `getSection` for Favorites |
| `PLAYED_STATE` | 3 | `setUserState` with `PLAYED` |
| `HIDE_FROM_RESUME` | 4 | `setUserState` with `HIDDEN_FROM_RESUME` |
| `PROGRESS` | 5 | `reportPlayback` |
| `DOWNLOADS` | 6 | `resolveTransfer` |
| `USER_DATA_SYNC` | 7 | `getUserData` and `setUserData` |
| `HOME_LAYOUT_SYNC` | 8 | `getHomeLayout` and `setHomeLayout` |
| `SERVER_INFO` | 9 | `getServerInfo` |

Numbers start at 1. Unknown values are ignored.

### AccountStatus

Wire only; the SDK uses the sealed [AccountState](#accountstate).

| Value | Number |
|---|---|
| `UNAVAILABLE` | 0 |
| `CONNECTED` | 1 |
| `SIGN_IN_REQUIRED` | 2 |
| `WRONG_SERVER` | 3 |

Unknown values mean `UNAVAILABLE`.

### Request enums

EmbyEx sends these. A value newer than your SDK is answered `UNSUPPORTED` before your code runs.

| Enum | Values |
|---|---|
| `SectionKind` (wire only; see [HomeSection](#homesection)) | `CONTINUE_WATCHING` 0, `LATEST_IN_LIBRARY` 1, `FAVORITES` 2 |
| `TransferKind` (wire only; see [TransferRequest](#transferrequest)) | `MEDIA` 0, `SUBTITLE` 1, `ARTWORK` 2 |
| `PlaybackEvent` | `STARTED` 0, `PROGRESS` 1, `STOPPED` 2 |
| `UserStateKind` | `FAVORITE` 0, `PLAYED` 1, `HIDDEN_FROM_RESUME` 2 |

## Errors

### PluginException

Throw it from any `MediaPluginService` method to report an expected failure.

```kotlin
public class PluginException(
    public val code: ErrorCode,
    message: String? = null,
    public val retryAfter: Duration = Duration.ZERO,
    cause: Throwable? = null,
) : Exception(message, cause)
```

- `message` may be shown to the user and may be logged. Write it for the user, and never put tokens or URLs in it.
- `retryAfter` says how long to wait before trying again. `Duration.ZERO` means no advice.
- `cause` stays in your process. Only `code`, `message` and `retryAfter` reach EmbyEx.

On the wire it is a `PluginErrorParcel`: `ErrorCodeParcel code = INTERNAL`, `@nullable String message`, and `long retryAfterMs = 0`.

### Other exceptions

The SDK reports any other exception without its message, because messages from libraries can contain URLs or tokens:

| Thrown | EmbyEx receives |
|---|---|
| `kotlinx.coroutines.TimeoutCancellationException`, for example from your own `withTimeout` | `TIMEOUT` |
| `java.io.IOException` | `NETWORK` |
| Anything else | `INTERNAL` |
| `CancellationException` after EmbyEx cancelled the call | Nothing. EmbyEx isn't waiting. |

Override `onRequestFailed(exception)` to log failures. It sees every failure except cancellation.

### ErrorCode

| Code | Number | Throw it when |
|---|---|---|
| `INTERNAL` | 0 | Your plugin has a bug or reaches a state it can't handle |
| `AUTH_REQUIRED` | 1 | The account's credentials no longer work |
| `NOT_FOUND` | 2 | The item or account doesn't exist |
| `NETWORK` | 3 | The server can't be reached |
| `SERVER` | 4 | The server answered with an error |
| `UNSUPPORTED` | 5 | You don't support this call, or one of its values |
| `RATE_LIMITED` | 6 | The server asked you to slow down. Set `retryAfter` when it says how long. |
| `WRONG_SERVER` | 7 | A server answered, but not the one this account belongs to |
| `ACCESS_DENIED` | 8 | Not for your code: the SDK sends it to callers that aren't EmbyEx |
| `RESPONSE_TOO_LARGE` | 9 | Not for your code: the SDK sends it when an answer doesn't fit in a Binder transaction. Return smaller pages. |
| `INVALID_REQUEST` | 10 | A request is missing a value or has an invalid one. The SDK checks the usual cases for you. |
| `TIMEOUT` | 11 | The request took too long, on your server or in your plugin |

Unknown codes mean `INTERNAL`.

What EmbyEx does with an error:

- `AUTH_REQUIRED` from any call asks the user to sign in to the account again.
- From `verifyAccount`, `NOT_FOUND` also asks for a new sign-in, and `WRONG_SERVER` tells the user the account belongs to another server.
- Any other error fails the call. The screen that asked shows that it couldn't load, and a Home row shows "Couldn't load" in its place.
- This version of EmbyEx doesn't wait for `retryAfter` yet. It is part of the contract so a later version can.
