# Plugin SDK rules (`:pluginsdk` Kotlin API)

Read this before changing the plugin SDK, or EmbyEx code that talks to plugins. The AIDL rules are in [aidl-contract.md](aidl-contract.md). The author-facing contract is in [docs/plugins/plugin-contract.md](../plugins/plugin-contract.md).

## Two layers

| Layer | Package | Who uses it |
|---|---|---|
| Wire | `app.deference.embyex.plugin.service`, `.callback`, `.request`, `.model`, `.enums` (AIDL-generated Java) | Only `sdk.internal` and the two entry points below |
| Public | `app.deference.embyex.plugin.sdk` | Plugin authors and EmbyEx |

The public layer has these packages:

| Package | Holds | Visibility |
|---|---|---|
| `sdk` | `MediaPluginService`, `PluginException`, `ErrorCode`, `PluginContract`, `PluginSetup` | public |
| `sdk.model` | Immutable data classes, enums and sealed types for results | public |
| `sdk.request` | One input type per method | public |
| `sdk.client` | `MediaPluginClient`, `PluginEvent`, which EmbyEx uses | public |
| `sdk.internal` | Parcel mappers, validation, request tracking, callback adapters | `internal` only |

- Plugin code and `:shared` never import wire types.
- EmbyEx enters the SDK through `MediaPluginClient.from(binder)`. Plugins enter it by extending `MediaPluginService`.
- Why there is a wrapper:
  - openpgp-api (`OpenPgpApi`), Shizuku (`Shizuku` helper) and DashClock (`DashClockExtension`) all hide their AIDL behind a Kotlin or Java layer.
  - The wrapper lets the SDK validate data and change the wire format without breaking plugins.

## Naming

- A Kotlin type takes its wire type's name without the `Parcel` suffix: `MediaItem` ↔ `MediaItemParcel`.
- Exceptions, where Kotlin models closed alternatives as sealed types or the name reads better:

  | Kotlin | Wire |
  |---|---|
  | `AccountState` (sealed) | `AccountStateParcel` + `AccountStatusParcel` |
  | `SectionRequest.section: HomeSection` (sealed) | `SectionRequestParcel.kind` + `libraryId` |
  | `TransferRequest` (sealed) | `TransferRequestParcel` + `TransferKindParcel` |
  | `HomeLayout.value` | `HomeLayoutParcel.layout` |
  | `sdk.ErrorCode`, `PluginException` | `ErrorCodeParcel`, `PluginErrorParcel` |

- The wire `requestId` never appears in the Kotlin API.
- Mapper names:

  | Function | Side | Behaviour |
  |---|---|---|
  | `Model.toParcel()` | either | Always succeeds |
  | `Request.toParcel(requestId)` | EmbyEx | Always succeeds |
  | `Parcel.toModel()` | either | Always valid result |
  | `Parcel.toModelOrNull()` | EmbyEx | null when the parcel breaks the contract |
  | `Parcel.toRequest()` | plugin | Throws `PluginException` |
  | `Int.toXxx()` | either | Wire enum value to Kotlin enum |

## Public model rules

- The module uses `explicitApi()`, so every public declaration states its visibility.
- Use data classes with `val`s and read-only `List`/`Set`.
  - Optional properties have defaults, so plugin authors only set what they know.
  - Append new properties at the end with a default.
- `null` means unknown. Sentinels such as `-1`, `0` and `UNKNOWN_DATE_MS` exist only on the wire.
- Time values:
  - `kotlin.time.Duration` for positions and runtimes.
  - `kotlin.time.Instant` for timestamps.
  - The wire stays in milliseconds.
- Use sealed types for alternatives that carry different data. Write `when` over them without `else`.
- **Redaction:** every type holding a plugin-supplied URL or header value overrides `toString()` to hide it.
  - Today that is `Header`, `StreamTicket`, `ArtworkRef`, `Person` and `AccountInfo`.
  - New types with URLs or secrets must do the same.
- **Wire enum values newer than the SDK:**
  - In results, map to the documented fallback (`UNKNOWN`, `OTHER`, `INTERNAL`, `Unavailable`) or drop the entry (artwork, capabilities).
  - In requests, answer `UNSUPPORTED`.

## Validation: structure in the SDK, trust in EmbyEx

The SDK enforces only the contract's structure. EmbyEx owns trust decisions.

**EmbyEx side** (`MediaPluginClient` mappers):
- Ids and names must be single-line and not blank.
- URLs must be absolute `http`/`https` with no whitespace.
- Header names must be tokens, and header values must not contain CR or LF.
- Numbers must be in range.
- On failure:
  - List entries that fail are dropped.
  - A single result that fails throws `PluginException(INTERNAL)`.

**Plugin side** (`MediaPluginService`):
- A missing or invalid request value answers `INVALID_REQUEST`.
- An enum value newer than the SDK answers `UNSUPPORTED`.

**EmbyEx trust policy** stays in `shared/src/androidMain` data code:
- plugin approval and certificate pinning;
- size caps;
- account namespacing;
- which origins may receive which headers.

## `MediaPluginService`

- Overridable methods are `protected`. Plugins implement them; nothing calls them in-process.
- Required methods are `abstract`.
- Optional methods are `open`.
  - Their bodies throw `UNSUPPORTED`.
  - Their KDoc names the `PluginCapability` that enables them.
- Each binder method:
  1. Builds the reply from the callback, and ignores the call if the callback is null.
  2. Calls `handle`, which checks `isHost()` and captures `Binder.getCallingUid()` on the binder thread.
- **Caller check (`isHost()`):** the caller must hold `PERMISSION_BIND` and pass `HostVerifier`. `HostVerifier` requires the caller's UID to be signed with a digest in `trustedHostCertificates`, or with the plugin's own key when `trustSameSignerHost` is set.
  - API 28+ uses `hasSigningCertificate(uid, digest, CERT_INPUT_SHA256)`, which includes signing history. API 24–27 compares SHA-256 digests of `GET_SIGNATURES`.
  - `onBind` builds the verifier, so a malformed digest fails at bind time instead of on every call.
  - A permission check alone is unsafe: an app installed before EmbyEx can squat the permission name.
  - Oneway calls carry no caller PID, but libbinder sets the calling UID from the transaction's `sender_euid` for every transaction. UID checks therefore work for oneway calls; this comes from reading the AOSP code, not from documentation.
  - EmbyEx is visible to the plugin because it binds the service, so the lookups work under package visibility.
  3. Parses the request, then launches the work.
- **Work scope:** work runs in `SupervisorJob() + Dispatchers.IO`, cancelled in `onDestroy`.
  - Requests are keyed by caller uid plus `requestId`.
  - A duplicate id answers `INVALID_REQUEST`.
- **Cancellation:** a `CancellationException` is rethrown when EmbyEx cancelled the request (`ensureActive`).
  - Otherwise it is a failure, for example `TIMEOUT` from plugin code's own `withTimeout`.
- **Error messages:** only `PluginException` messages leave the process. Other exception messages may contain URLs with tokens.
- **Reply failures:**
  - `TransactionTooLargeException` while replying is sent as `RESPONSE_TOO_LARGE`.
  - A `RemoteException` while replying means EmbyEx is gone, so the reply is dropped.

## `MediaPluginClient`

- There is one suspend function per method, and `events()` returns a `Flow`.
- Every call is main-safe: it sends a oneway transaction and suspends until the callback arrives.
- **Timeouts:** each call has its own timeout, 30 s by default, which throws `PluginException(TIMEOUT)`. A timeout or cancellation of an enclosing scope propagates unchanged.
- **Cancellation:** cancelling a call sends `cancel(requestId)` to the plugin.
- **Resume once:** `PendingCall` resumes the caller only once, then releases the continuation.
- **Transport failures:** `RemoteException` and `DeadObjectException` propagate unchanged, so EmbyEx's connection manager can rebind.
- **Request ids:** one `AtomicLong` seeded from `SystemClock.elapsedRealtimeNanos()`. The ids stay unique across rebinds and EmbyEx restarts.
- **`events()`** is a `callbackFlow`.
  - It registers on collect and unregisters on cancel.
  - It fails with `DeadObjectException` when the plugin process dies.
  - Events are hints and may be dropped when the buffer is full.

## Adding a method

1. In `service/IMediaPlugin.aidl`, append the method with the next free id in its range.
2. Add the wire types:
   - `request/XxxRequestParcel.aidl`, starting with `requestId` and `accountId`.
   - Any new result parcelables in `model/`.
   - A callback in `callback/`, only for a new result type.
3. Add the Kotlin request in `sdk.request` and any new models in `sdk.model`.
4. In `sdk.internal`, add:
   - both mapping directions;
   - a `reply()` adapter (plugin side);
   - a callback stub (EmbyEx side).
5. In `MediaPluginService`, add a `protected open suspend fun` that throws `UNSUPPORTED`, plus its binder override.
6. Add a `PluginCapability` on both layers, and the `MediaPluginClient` function.
7. After release, bump `PluginContract.API_VERSION`.
8. Update the plugin docs in `docs/plugins/`, then run the checks in [aidl-contract.md](aidl-contract.md):
   - `plugin-contract.md`, the overview;
   - `api-reference.md`: the method index and a section for the method;
   - `api-types.md`: new fields, types and enum values;
   - `getting-started.md` and `example-plugin.md`, when the change affects them. Their code must still compile against the SDK.

   These pages are for third-party developers who build a plugin for their own server, and they stay in `docs/plugins/` beside `plugin-contract.md` (confirmed with the user on 2026-12-22).

## Dependencies

- `kotlinx-coroutines-android` is an `api` dependency, because the public API exposes suspend functions and `Flow`.
- Anything else is `implementation`, and its types must not appear in the public API.
- Keep the SDK free of Compose, Koin, Ktor and kotlinx-serialization, so plugins choose their own stack.

## Sources

- [Shizuku-API](https://github.com/RikkaApps/Shizuku-API): AIDL in one module, used through a helper class.
- [openpgp-api](https://github.com/open-keychain/openpgp-api): AIDL wrapped by `OpenPgpApi` and `OpenPgpServiceConnection`.
- [DashClock API](https://github.com/romannurik/dashclock): authors extend `DashClockExtension`, and host plumbing sits in `host`/`internal` packages.
- [Android bound services](https://developer.android.com/develop/background-work/services/bound-services) and the [AIDL guide](https://developer.android.com/develop/background-work/services/aidl).
- [Custom permissions risks](https://developer.android.com/privacy-and-security/risks/custom-permissions): permission squatting, and checking the caller's signing certificate.
- [Package visibility: automatically visible apps](https://developer.android.com/training/package-visibility/automatic): an app that binds to your service is visible to you.
- [`PackageManager.hasSigningCertificate`](https://developer.android.com/reference/android/content/pm/PackageManager#hasSigningCertificate(int,%20byte[],%20int)) and [`Binder.getCallingPid`](https://developer.android.com/reference/android/os/Binder#getCallingPid()) (no PID for oneway calls).
- [libbinder `IPCThreadState.cpp`](https://android.googlesource.com/platform/frameworks/native/+/refs/heads/main/libs/binder/IPCThreadState.cpp): `mCallingUid = tr.sender_euid` for each incoming transaction.
