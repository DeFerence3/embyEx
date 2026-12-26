# AIDL contract rules (`:pluginsdk`)

Read this before adding or changing any `.aidl` file. The contract is public: third-party plugins compile against it, so a mistake ships into every plugin built on that version.

Until the first plugin ships, v1 may still change. After that, the evolution rules below are binding.

## Where AIDL lives

- AIDL lives only in `pluginsdk/src/main/aidl`.
  - `:pluginsdk` is a plain `com.android.library`.
  - `:shared` can't hold AIDL: the KMP Android library plugin does not compile it.
- Folders must match packages. Packages are split by kind under `app.deference.embyex.plugin`:

  | Package | Holds | Example |
  |---|---|---|
  | `service` | Interfaces bound as a service or registered as a listener | `IMediaPlugin`, `IPluginEvents` |
  | `callback` | One-shot result callbacks | `IItemCallback` |
  | `request` | One input parcelable per `IMediaPlugin` data method | `ItemRequestParcel` |
  | `model` | Result parcelables and the parcelables nested in them | `MediaItemParcel` |
  | `enums` | `@Backing(type="int")` enums | `ItemKindParcel` |

- One type per file.
- Import every non-built-in type by its full name, including types from the same package. AOSP warns that omitting the package can cause ambiguous imports.
- Never edit generated Java in `pluginsdk/build/generated/aidl_source_output_dir`. Read it when you need to know what the Java backend produced.

## Naming

- Parcelables and enums end in `Parcel`. Interfaces start with `I` and take no suffix. The public Kotlin twin drops the suffix (see [plugin-sdk.md](plugin-sdk.md)).
- Casing:
  - Types use UpperCamelCase.
  - Methods, fields and arguments use lowerCamelCase.
  - Enum values and constants use UPPER_SNAKE_CASE without a type prefix: `ItemKindParcel.MOVIE`, not `ITEM_KIND_MOVIE`.
- Put the unit in the name. Milliseconds use the `Ms` suffix, for example `positionMs`.
- Document a timestamp's reference point: "Milliseconds since the Unix epoch (UTC)".

## Interfaces and methods

- **Every interface is `oneway` as a whole.** Never mix oneway and two-way methods (AOSP lint `-Wmixed-oneway`).
  - A blocking call would let a slow or hostile plugin freeze EmbyEx's binder threads.
  - Results come back through a callback.
- **Pin every transaction id** with `= n`.
  - Ids are grouped in tens: `0–9` plugin, `10–19` account, `20–29` catalogue, `30–39` playback, `40–49` offline, `50–59` Home layout.
  - Append within a group's range, or open the next free range of ten for a new group.
  - Never change or reuse an id.
- **Data methods take `(in XxxRequestParcel request, IXxxCallback callback)`.**
  - One request parcelable per method (AOSP "unique requests"). New inputs then become new fields instead of new methods.
  - Each request parcelable starts with `long requestId`. Every one except `InfoRequestParcel` follows it with `String accountId`.
  - Plain arguments are allowed only for calls that will not grow: `cancel(long requestId)`, `registerEvents(IPluginEvents)`, `unregisterEvents(IPluginEvents)`, and the `IPluginEvents` methods. This was a project decision.
- **Callbacks** declare `onResult(in XxxParcel …) = 0`, or `onSuccess() = 0` when there is no data, and `onError(in PluginErrorParcel error) = 1`.
  - The callee calls exactly one of them, once.
  - Add a new callback only for a new result type.
- **Errors** travel through `onError` with an `ErrorCodeParcel`. AOSP suggests `ServiceSpecificException` for synchronous methods, but a oneway method can't return one.
- Never use `out` or `inout` parameters, and never use `FileDescriptor`. Use `ParcelFileDescriptor` if a file must cross.
- Prefer binder objects to guessable ids for anything only one caller may use. Running requests are keyed by the caller's uid, so one caller can't cancel another's work.

## Parcelables

- Structured parcelables only. No hand-written Java `Parcelable`.
- **Give a field an explicit default** whenever its zero value is not the natural "absent".
  - Document each sentinel on the field: `-1` for unknown, `0` for none, `UNKNOWN_DATE_MS` for dates.
  - Give enum fields an explicit default value.
- Mark optional reference fields `@nullable`.
  - In the Java backend this is documentation only: any reference field can arrive as null.
  - The Kotlin mappers null-check every field.
- **Lists** are arrays of parcelables (`FooParcel[]`).
  - No parallel arrays and no maps.
  - No JSON or other serialized strings. The single exception is the opaque Home layout, which plugins store unchanged.
- **Keep results small.** A Binder transaction holds about 1 MB, and the oneway buffer is smaller.
  - Page every list.
  - Leave heavy nested lists (streams, sources, people) to `getItem`.
- The AIDL compiler can't parse `-9223372036854775808`. Write `Long.MIN_VALUE` as `-9223372036854775807 - 1`.
- Do not add `@JavaDerive(toString = true)`, because generated `toString` would print tokens from tickets and headers. `equals` and `hashCode` aren't derived either.
- Avoid unions. An older receiver fails to read a member it doesn't know (Java throws `IllegalArgumentException`), and oneway calls lose that failure silently.

## Enums

- Always `@Backing(type="int")`, with an explicit value for every member.
  - The Java backend turns each enum into an `@interface` of int constants.
  - Generated fields and arrays are therefore `int` and `int[]`.
- EmbyEx owns each enum as a closed set. Append members only, and never add count members such as `NUM_KINDS`.
- The doc comment of every enum says what a receiver does with a value it doesn't know: fall back to a named member, drop the entry, or answer `UNSUPPORTED`.
- Prefer an enum to a boolean for anything that may gain a third state.

## Evolving the contract

After release, only these changes are allowed (AOSP stable AIDL):

- Append a method with a new id.
- Append a field at the end of a parcelable, with a default.
- Append an enum member.
- Add a constant.

Every other change breaks published plugins:
- renaming, reordering or removing anything;
- changing a type, a default or an id;
- moving a type to another package. The interface descriptor contains the package and name.

When methods are added:

- Bump `PluginContract.API_VERSION`.
- EmbyEx must never call a method above the plugin's `apiVersion`, or outside its declared capabilities. A oneway call to an unknown id is dropped silently and only times out, and AIDL's default implementations don't apply to oneway calls.
- A peer built against an older contract sends no new fields, so the receiver sees their defaults.

## Checks

Run these after any AIDL change, Android only for now:

```
./gradlew :pluginsdk:assembleDebug :pluginsdk:assembleRelease :pluginsdk:lintDebug :androidApp:assembleDebug
```

## Sources

- [AIDL API guidelines](https://source.android.com/docs/core/architecture/aidl/stable-aidl-apis): naming, unique requests, oneway, structured data, enums, errors.
- [AIDL language](https://source.android.com/docs/core/architecture/aidl/aidl-language): packages, imports, enums, unions, constants.
- [Stable AIDL](https://source.android.com/docs/core/architecture/aidl/stable-aidl): permitted changes, defaults, unknown values.
- [AIDL annotations](https://source.android.com/docs/core/architecture/aidl/aidl-annotations): `@Backing`, `@nullable`, `@JavaDerive`.
- [Android AIDL guide](https://developer.android.com/develop/background-work/services/aidl).
