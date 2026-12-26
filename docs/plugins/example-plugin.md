# A complete example plugin

This page builds a complete plugin, step by step. It connects EmbyEx to **Acme Media Server**, a server invented for this guide, so the code can be complete without depending on a real product's API. To write a plugin for your own server, keep the structure and replace the Acme requests with your server's.

The plugin:

- signs in with a server address, a user name and a password, and keeps the token in app-private storage;
- lists libraries, fills Home's Continue watching, New in and Favorites rows, and browses folders, series and seasons;
- searches;
- shows item details with files, audio and subtitle tracks;
- plays with a stream token that expires, instead of the account's own token;
- reports playback progress, and syncs favorites and watched state;
- loads protected artwork with a read-only image token, sent only to the Acme server.

Read [getting-started.md](getting-started.md) first if you haven't built a plugin yet. For every call and type used here, see [api-reference.md](api-reference.md) and [api-types.md](api-types.md).

## Files

| File | Role |
|---|---|
| `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts` | Gradle setup |
| `app/src/main/AndroidManifest.xml` | Declares the service and the sign-in screen |
| `app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml` | Keep tokens out of backups |
| `AcmeAccount.kt` | One signed-in account |
| `AccountStore.kt` | Stores accounts on the device |
| `AcmeApi.kt` | Talks to the Acme server |
| `AcmeMapping.kt` | Turns Acme JSON into SDK models |
| `SetupActivity.kt` | The sign-in screen EmbyEx opens |
| `AcmePluginService.kt` | Answers EmbyEx |

The Kotlin files are in `app/src/main/kotlin/com/example/acmeplugin/`. The plugin uses only the SDK, Kotlin coroutines and the Android platform: `HttpURLConnection` for HTTP and `org.json` for JSON. A real plugin would likely use the HTTP and JSON libraries you already know.

## The Acme API

Acme is a JSON REST API. Every request after sign-in sends `Authorization: Bearer <token>`.

| Request | Answer |
|---|---|
| `POST /api/sessions` with `{"user", "password"}` | `{"token", "serverId"}` |
| `DELETE /api/sessions/current` | Ends the session |
| `GET /api/me` | `{"serverId", "serverName", "userId", "userName", "avatar", "imageToken"}` |
| `GET /api/libraries` | A page of libraries |
| `GET /api/items?parent=&start=&limit=` | A page of the items in a library, folder, series or season |
| `GET /api/items/{id}` | One item, with its `files` |
| `GET /api/search?q=&start=&limit=` | A page of search results |
| `GET /api/resume`, `/api/latest?library=`, `/api/favorites`, each with `start` and `limit` | A page for a Home row |
| `PUT` or `DELETE /api/items/{id}/favorite`, `/api/items/{id}/watched` | Sets or clears the state |
| `POST /api/items/{id}/play` with `{"startSeconds", "fileId"}` | `{"sessionId", "fileId", "streamUrl", "streamToken", "expiresAt"}` |
| `POST /api/items/{id}/progress` with `{"state", "positionSeconds", "paused", "sessionId"}` | Saves progress |

A page is `{"items": [ … ], "total": 120}`. An item looks like this; lists leave out `files`:

```json
{
  "id": "ep-1-3",
  "type": "episode",
  "title": "The Third One",
  "overview": "Things happen.",
  "year": 2024,
  "runtimeSeconds": 2700,
  "parentId": "season-1",
  "seriesId": "show-1",
  "seriesTitle": "Example Show",
  "seasonId": "season-1",
  "seasonTitle": "Season 1",
  "number": 3,
  "seasonNumber": 1,
  "genres": ["Drama"],
  "images": { "poster": "/images/ep-1-3/poster.jpg", "backdrop": "/images/ep-1-3/backdrop.jpg" },
  "progressSeconds": 1200,
  "watched": false,
  "favorite": true,
  "files": [
    {
      "id": "file-1",
      "name": "1080p",
      "container": "mkv",
      "sizeBytes": 2147483648,
      "tracks": [
        { "index": 0, "type": "video", "codec": "h264", "width": 1920, "height": 1080 },
        { "index": 1, "type": "audio", "codec": "aac", "language": "eng", "default": true },
        { "index": 2, "type": "subtitle", "codec": "subrip", "language": "eng", "title": "English" }
      ]
    }
  ]
}
```

HTTP status `401` means the token no longer works, `404` that the item doesn't exist, and `429` that the client should slow down, with a `Retry-After` header in seconds.

## 1. Gradle

The project has one app module. `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "acme-plugin"
include(":app")
```

The top-level `build.gradle.kts` chooses Kotlin 2.4.20, as [getting-started.md](getting-started.md#1-add-the-sdk) explains:

```kotlin
// build.gradle.kts (top level)
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
    }
}

plugins {
    id("com.android.application") version "9.5.1" apply false
}
```

`app/build.gradle.kts` compiles against Android 37.1 and adds the SDK AAR, copied to `app/libs/`:

```kotlin
plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.acmeplugin"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.acmeplugin"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(files("libs/pluginsdk-release.aar"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
}
```

## 2. Manifest

The manifest declares the service and the sign-in screen as [getting-started.md](getting-started.md#2-declare-the-service-and-the-sign-in-screen) explains, and adds:

- `INTERNET`, to reach the server;
- backup rules, so stored tokens never leave the device in a cloud backup or a transfer to a new phone.

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:allowBackup="false"
        android:dataExtractionRules="@xml/data_extraction_rules"
        android:fullBackupContent="@xml/backup_rules"
        android:label="Acme for EmbyEx">

        <service
            android:name=".AcmePluginService"
            android:exported="true"
            android:permission="app.deference.embyex.permission.BIND_MEDIA_PLUGIN">
            <intent-filter>
                <action android:name="app.deference.embyex.plugin.action.MEDIA_SERVER" />
            </intent-filter>
            <meta-data
                android:name="app.deference.embyex.plugin.API_VERSION"
                android:value="1" />
            <meta-data
                android:name="app.deference.embyex.plugin.SETUP_ACTIVITY"
                android:value="com.example.acmeplugin.SetupActivity" />
        </service>

        <activity
            android:name=".SetupActivity"
            android:exported="true"
            android:label="Sign in to Acme" />
    </application>
</manifest>
```

If your users run the server over plain `http` on their home network, also allow cleartext traffic, for example with `android:usesCleartextTraffic="true"` or a network security config. Android blocks it by default.

The backup rules exclude all shared preferences, where `AccountStore` keeps accounts. `res/xml/backup_rules.xml` covers Android 11 and lower:

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Keeps stored accounts out of backups on Android 11 and lower. -->
<full-backup-content>
    <exclude domain="sharedpref" path="." />
</full-backup-content>
```

`res/xml/data_extraction_rules.xml` covers Android 12 and higher:

```xml
<?xml version="1.0" encoding="utf-8"?>
<!-- Keeps stored accounts out of cloud backups and device-to-device transfers on Android 12 and higher. -->
<data-extraction-rules>
    <cloud-backup>
        <exclude domain="sharedpref" path="." />
    </cloud-backup>
    <device-transfer>
        <exclude domain="sharedpref" path="." />
    </device-transfer>
</data-extraction-rules>
```

## 3. The account

An account is one sign-in: the server's address, the server's id, and the token. Its id is the account id EmbyEx stores and sends with every call.

`toString()` leaves out the token, so printing an account can't leak it. `origin` gives the value EmbyEx needs in `AccountInfo.imageOrigins`, and `absoluteUrl` turns Acme's image paths into the absolute URLs EmbyEx requires.

```kotlin
package com.example.acmeplugin

import java.net.URL

/**
 * One signed-in Acme account. [token] is a secret, so toString() leaves it out
 * and the account can't reach a log by accident.
 */
data class AcmeAccount(
    val id: String,
    val serverUrl: String,
    val serverId: String,
    val token: String,
) {
    /** The server's origin, `scheme://host:port`, for AccountInfo.imageOrigins. */
    val origin: String
        get() {
            val url = URL(serverUrl)
            val port = if (url.port == -1) url.defaultPort else url.port
            return "${url.protocol}://${url.host}:$port"
        }

    /** A path from the server, such as `/images/m42/poster.jpg`, as an absolute URL. */
    fun absoluteUrl(path: String): String = URL(URL(serverUrl), path).toString()

    override fun toString(): String = "AcmeAccount(id=$id, serverId=$serverId)"
}
```

## 4. Storing accounts

`AccountStore` keeps each account as JSON in the app's private `SharedPreferences`. Android's app sandbox stops other apps from reading them, and the backup rules keep them on the device. For more protection, encrypt the token with a key from the Android Keystore before storing it.

The setup activity and the service run in the same process and share one `SharedPreferences` instance, so the service sees an account as soon as the activity saves it.

```kotlin
package com.example.acmeplugin

import android.content.Context
import org.json.JSONObject
import java.util.UUID

/**
 * Keeps signed-in accounts in the app's private storage, which other apps can't
 * read. The manifest turns backup off, so tokens stay on the device.
 */
class AccountStore(context: Context) {
    private val preferences = context.getSharedPreferences("accounts", Context.MODE_PRIVATE)

    fun get(id: String): AcmeAccount? {
        val json = preferences.getString(id, null) ?: return null
        val value = JSONObject(json)
        return AcmeAccount(
            id = id,
            serverUrl = value.getString("serverUrl"),
            serverId = value.getString("serverId"),
            token = value.getString("token"),
        )
    }

    fun save(account: AcmeAccount) {
        val value = JSONObject()
            .put("serverUrl", account.serverUrl)
            .put("serverId", account.serverId)
            .put("token", account.token)
        preferences.edit().putString(account.id, value.toString()).apply()
    }

    fun remove(id: String) {
        preferences.edit().remove(id).apply()
    }

    fun newId(): String = UUID.randomUUID().toString()
}
```

## 5. Talking to the server

`AcmeApi` has one method to sign in, and two generic methods for everything else: `get`, and `send` for other HTTP methods.

Three details matter for a plugin:

- **Cancellation.** `HttpURLConnection` blocks. `runInterruptible` interrupts it when EmbyEx cancels the call, so a cancelled request stops instead of running to the end.
- **Encoding.** Ids come from the server and go back into URLs. `Uri.Builder.appendPath` encodes each segment, so an id can't change the path.
- **Errors.** HTTP failures become `PluginException`s with the matching `ErrorCode`. Their messages may reach the user, so they never contain the URL. An `IOException`, such as a connection that fails, passes through, and the SDK reports it as `NETWORK`.

```kotlin
package com.example.acmeplugin

import android.net.Uri
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.PluginException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * A small client for the Acme REST API. Each request blocks inside
 * runInterruptible, so cancelling the coroutine also stops the request.
 */
class AcmeApi {
    /** Signs in and returns the account to store under [accountId]. */
    suspend fun signIn(
        accountId: String,
        serverUrl: String,
        userName: String,
        password: String,
    ): AcmeAccount {
        val session = request(
            url = url(base = serverUrl, path = listOf("api", "sessions")),
            method = "POST",
            token = null,
            body = JSONObject().put("user", userName).put("password", password),
        )
        return AcmeAccount(
            id = accountId,
            serverUrl = serverUrl,
            serverId = session.getString("serverId"),
            token = session.getString("token"),
        )
    }

    suspend fun get(
        account: AcmeAccount,
        path: List<String>,
        query: Map<String, String> = emptyMap(),
    ): JSONObject = request(
        url = url(base = account.serverUrl, path = path, query = query),
        method = "GET",
        token = account.token,
        body = null,
    )

    suspend fun send(
        account: AcmeAccount,
        method: String,
        path: List<String>,
        body: JSONObject? = null,
    ): JSONObject = request(
        url = url(base = account.serverUrl, path = path),
        method = method,
        token = account.token,
        body = body,
    )

    /** Builds the URL with each path segment and query value encoded, so ids can't change the path. */
    private fun url(
        base: String,
        path: List<String>,
        query: Map<String, String> = emptyMap(),
    ): String {
        val builder = Uri.parse(base).buildUpon()
        path.forEach { segment -> builder.appendPath(segment) }
        query.forEach { (name, value) -> builder.appendQueryParameter(name, value) }
        return builder.build().toString()
    }

    private suspend fun request(
        url: String,
        method: String,
        token: String?,
        body: JSONObject?,
    ): JSONObject = runInterruptible(context = Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 10_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { stream -> stream.write(body.toString().toByteArray()) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                throw failure(
                    status = status,
                    retryAfter = connection.getHeaderField("Retry-After"),
                )
            }
            val text = connection.inputStream.bufferedReader().use { reader -> reader.readText() }
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    /** The error EmbyEx should see. The messages may be shown, so they never contain the URL. */
    private fun failure(
        status: Int,
        retryAfter: String?,
    ): PluginException = when (status) {
        401 -> PluginException(code = ErrorCode.AUTH_REQUIRED)
        404 -> PluginException(code = ErrorCode.NOT_FOUND)
        429 -> PluginException(
            code = ErrorCode.RATE_LIMITED,
            message = "The Acme server is busy. Try again shortly.",
            retryAfter = retryAfter?.toLongOrNull()?.seconds ?: Duration.ZERO,
        )
        else -> PluginException(
            code = ErrorCode.SERVER,
            message = "The Acme server answered with error $status.",
        )
    }
}
```

## 6. Mapping JSON to SDK models

These functions turn Acme JSON into `ItemPage` and `MediaItem`. Two things to notice:

- Unknown values become `null`, never `0` or `""`. `text()` treats a missing field, a JSON `null` and a blank string alike.
- Acme lists leave out `files`, so listed items get no sources or streams, which keeps pages small. The item endpoint includes them, so `getItem` returns them.

```kotlin
package com.example.acmeplugin

import app.deference.embyex.plugin.sdk.model.ArtworkKind
import app.deference.embyex.plugin.sdk.model.ArtworkRef
import app.deference.embyex.plugin.sdk.model.ItemKind
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.LibraryKind
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.MediaSource
import app.deference.embyex.plugin.sdk.model.MediaStream
import app.deference.embyex.plugin.sdk.model.StreamKind
import app.deference.embyex.plugin.sdk.model.UserData
import org.json.JSONArray
import org.json.JSONObject
import kotlin.time.Duration.Companion.seconds

private val TEXT_SUBTITLE_CODECS = setOf("subrip", "ass", "webvtt", "mov_text")

/** A string field, or null when it is missing, JSON null or blank. */
internal fun JSONObject.text(name: String): String? =
    if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }

internal fun JSONObject.toItemPage(account: AcmeAccount): ItemPage {
    val items = getJSONArray("items")
    return ItemPage(
        items = items.objects().map { item -> item.toMediaItem(account = account) },
        totalCount = if (has("total")) getInt("total") else null,
    )
}

/**
 * Lists from Acme leave out `files`, so listed items have no sources or streams.
 * The item endpoint includes them, which fills both for getItem.
 */
internal fun JSONObject.toMediaItem(account: AcmeAccount): MediaItem {
    val kind = when (getString("type")) {
        "library" -> ItemKind.LIBRARY
        "folder" -> ItemKind.FOLDER
        "movie" -> ItemKind.MOVIE
        "series" -> ItemKind.SERIES
        "season" -> ItemKind.SEASON
        "episode" -> ItemKind.EPISODE
        "video" -> ItemKind.VIDEO
        else -> ItemKind.UNKNOWN
    }
    val sources = optJSONArray("files")?.objects()?.map { file -> file.toMediaSource() }.orEmpty()
    return MediaItem(
        id = getString("id"),
        kind = kind,
        name = getString("title"),
        libraryKind = when (text("libraryType")) {
            "movies" -> LibraryKind.MOVIES
            "shows" -> LibraryKind.TV_SHOWS
            "home" -> LibraryKind.HOME_VIDEOS
            else -> LibraryKind.UNKNOWN
        },
        isFolder = kind == ItemKind.LIBRARY ||
            kind == ItemKind.FOLDER ||
            kind == ItemKind.SERIES ||
            kind == ItemKind.SEASON,
        overview = text("overview"),
        genres = optJSONArray("genres")?.strings().orEmpty(),
        productionYear = optInt("year").takeIf { it > 0 },
        runtime = optLong("runtimeSeconds").takeIf { it > 0 }?.seconds,
        parentId = text("parentId"),
        seriesId = text("seriesId"),
        seriesName = text("seriesTitle"),
        seasonId = text("seasonId"),
        seasonName = text("seasonTitle"),
        indexNumber = optInt("number", -1).takeIf { it >= 0 },
        parentIndexNumber = optInt("seasonNumber", -1).takeIf { it >= 0 },
        artwork = artwork(account = account),
        userData = UserData(
            position = optLong("progressSeconds").takeIf { it > 0 }?.seconds,
            played = optBoolean("watched"),
            favorite = optBoolean("favorite"),
        ),
        streams = sources.firstOrNull()?.streams.orEmpty(),
        sources = sources,
    )
}

private fun JSONObject.artwork(account: AcmeAccount): List<ArtworkRef> {
    val images = optJSONObject("images") ?: return emptyList()
    return listOfNotNull(
        images.text("poster")?.let { path -> ArtworkRef(kind = ArtworkKind.PRIMARY, url = account.absoluteUrl(path)) },
        images.text("backdrop")?.let { path -> ArtworkRef(kind = ArtworkKind.BACKDROP, url = account.absoluteUrl(path)) },
    )
}

private fun JSONObject.toMediaSource(): MediaSource = MediaSource(
    id = getString("id"),
    name = text("name"),
    container = text("container"),
    sizeBytes = optLong("sizeBytes", -1).takeIf { it >= 0 },
    streams = optJSONArray("tracks")?.objects()?.map { track -> track.toMediaStream() }.orEmpty(),
)

private fun JSONObject.toMediaStream(): MediaStream {
    val kind = when (text("type")) {
        "video" -> StreamKind.VIDEO
        "audio" -> StreamKind.AUDIO
        "subtitle" -> StreamKind.SUBTITLE
        else -> StreamKind.UNKNOWN
    }
    return MediaStream(
        kind = kind,
        index = optInt("index", -1).takeIf { it >= 0 },
        codec = text("codec"),
        language = text("language"),
        title = text("title"),
        width = optInt("width").takeIf { it > 0 },
        height = optInt("height").takeIf { it > 0 },
        isDefault = optBoolean("default"),
        isForced = optBoolean("forced"),
        isText = kind == StreamKind.SUBTITLE && text("codec") in TEXT_SUBTITLE_CODECS,
    )
}

private fun JSONArray.objects(): List<JSONObject> = List(length()) { index -> getJSONObject(index) }

private fun JSONArray.strings(): List<String> = List(length()) { index -> getString(index) }
```

## 7. The sign-in screen

EmbyEx starts this activity for a result when the user taps **Sign in** on your plugin's card, or when an account needs a new sign-in. It returns the account id with `PluginSetup.resultIntent`.

- `PluginSetup.isStartedByHost` comes first: any app can start an exported activity, and only EmbyEx should get a sign-in.
- `PluginSetup.requestedAccountId` is set when EmbyEx asks to sign an existing account in again. The activity then keeps that id, so EmbyEx keeps the account, and refuses a sign-in to a different server.
- Pressing Back leaves the result as `RESULT_CANCELED`, which tells EmbyEx the user gave up.

The screen builds its views in code to stay short. A real plugin would use a layout or Compose, string resources instead of the inline text, and an app icon.

```kotlin
package com.example.acmeplugin

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.PluginException
import app.deference.embyex.plugin.sdk.PluginSetup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONException
import java.io.IOException

class SetupActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val api = AcmeApi()
    private lateinit var store: AccountStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Any app can start an exported activity. Sign in only for EmbyEx.
        if (!PluginSetup.isStartedByHost(activity = this)) {
            finish()
            return
        }
        store = AccountStore(context = this)
        // Set when EmbyEx asks to sign an existing account in again.
        val requestedId = PluginSetup.requestedAccountId(intent = intent)
        val existing = requestedId?.let { id -> store.get(id = id) }

        val server = EditText(this).apply {
            hint = "Server address, such as https://media.example.com"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            existing?.let { account -> setText(account.serverUrl) }
        }
        val user = EditText(this).apply { hint = "User name" }
        val password = EditText(this).apply {
            hint = "Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val error = TextView(this)
        val signIn = Button(this).apply { text = "Sign in" }
        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 48, 48, 48)
                listOf(server, user, password, signIn, error).forEach { view -> addView(view) }
            },
        )

        signIn.setOnClickListener {
            val serverUrl = server.text.toString().trim().trimEnd('/')
            if (!serverUrl.startsWith("https://") && !serverUrl.startsWith("http://")) {
                error.text = "Enter the address with http:// or https://."
                return@setOnClickListener
            }
            signIn.isEnabled = false
            error.text = null
            scope.launch {
                try {
                    val account = api.signIn(
                        accountId = requestedId ?: store.newId(),
                        serverUrl = serverUrl,
                        userName = user.text.toString(),
                        password = password.text.toString(),
                    )
                    if (existing != null && existing.serverId != account.serverId) {
                        error.text = "This account belongs to a different Acme server."
                    } else {
                        store.save(account = account)
                        setResult(RESULT_OK, PluginSetup.resultIntent(accountId = account.id))
                        finish()
                    }
                } catch (exception: PluginException) {
                    error.text = when (exception.code) {
                        ErrorCode.AUTH_REQUIRED -> "The user name or password is wrong."
                        else -> exception.message ?: "Couldn't sign in. Try again."
                    }
                } catch (_: IOException) {
                    error.text = "Couldn't reach the server. Check the address and your connection."
                } catch (_: JSONException) {
                    error.text = "That address isn't an Acme server."
                } finally {
                    signIn.isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
```

## 8. The service

The service puts it all together. Each method reads the account, asks Acme, and maps the answer. Things to notice:

- **Capabilities.** `SEARCH`, `FAVORITES`, `PLAYED_STATE` and `PROGRESS` are declared because their methods are overridden. Acme has no "hide from Continue watching", so `HIDE_FROM_RESUME` is not declared, and EmbyEx keeps that list on the device instead.
- **Missing accounts.** `account()` throws `AUTH_REQUIRED` when the account isn't stored, for example after the user cleared the plugin's data. EmbyEx then asks the user to sign in again.
- **verifyAccount** answers `SignInRequired` when the token no longer works and `WrongServer` when the address now leads to another Acme server. It hands EmbyEx a read-only image token, limited to the Acme server's origin.
- **resolvePlayback** asks Acme for a stream token that expires, and never gives EmbyEx the account's own token.
- **onRequestFailed** logs only the exception's type, because messages from HTTP and JSON code can contain URLs.

```kotlin
package com.example.acmeplugin

import android.util.Log
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.MediaPluginService
import app.deference.embyex.plugin.sdk.PluginException
import app.deference.embyex.plugin.sdk.model.AccountInfo
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.Header
import app.deference.embyex.plugin.sdk.model.HomeSection
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.PlaybackEvent
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginCapability
import app.deference.embyex.plugin.sdk.model.StreamTicket
import app.deference.embyex.plugin.sdk.model.UserStateKind
import app.deference.embyex.plugin.sdk.request.ChildrenRequest
import app.deference.embyex.plugin.sdk.request.ItemRequest
import app.deference.embyex.plugin.sdk.request.LibrariesRequest
import app.deference.embyex.plugin.sdk.request.PlaybackReportRequest
import app.deference.embyex.plugin.sdk.request.PlaybackRequest
import app.deference.embyex.plugin.sdk.request.SearchRequest
import app.deference.embyex.plugin.sdk.request.SectionRequest
import app.deference.embyex.plugin.sdk.request.SignOutRequest
import app.deference.embyex.plugin.sdk.request.UserStateRequest
import app.deference.embyex.plugin.sdk.request.VerifyAccountRequest
import org.json.JSONObject
import kotlin.time.Instant

class AcmePluginService : MediaPluginService() {
    override val displayName = "Acme Media Server"
    override val versionName = "1.0"
    override val capabilities = setOf(
        PluginCapability.SEARCH,
        PluginCapability.FAVORITES,
        PluginCapability.PLAYED_STATE,
        PluginCapability.PROGRESS,
    )

    private val api = AcmeApi()
    private val store by lazy { AccountStore(context = this) }

    /** The stored account. AUTH_REQUIRED makes EmbyEx ask the user to sign in again. */
    private fun account(id: String): AcmeAccount =
        store.get(id = id) ?: throw PluginException(code = ErrorCode.AUTH_REQUIRED)

    private fun page(
        startIndex: Int,
        limit: Int,
    ): Map<String, String> = mapOf(
        "start" to startIndex.toString(),
        "limit" to limit.toString(),
    )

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
                // A read-only token for images, sent only to this server's origin.
                imageHeaders = listOf(Header(name = "Authorization", value = "Bearer ${me.getString("imageToken")}")),
                imageOrigins = listOf(account.origin),
            ),
        )
    }

    override suspend fun signOut(request: SignOutRequest) {
        val account = store.get(id = request.accountId) ?: return
        store.remove(id = account.id)
        api.send(account = account, method = "DELETE", path = listOf("api", "sessions", "current"))
    }

    override suspend fun getLibraries(request: LibrariesRequest): ItemPage {
        val account = account(id = request.accountId)
        return api.get(account = account, path = listOf("api", "libraries")).toItemPage(account = account)
    }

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

    override suspend fun getChildren(request: ChildrenRequest): ItemPage {
        val account = account(id = request.accountId)
        return api.get(
            account = account,
            path = listOf("api", "items"),
            query = mapOf("parent" to request.parentId) + page(startIndex = request.startIndex, limit = request.limit),
        ).toItemPage(account = account)
    }

    override suspend fun search(request: SearchRequest): ItemPage {
        val account = account(id = request.accountId)
        return api.get(
            account = account,
            path = listOf("api", "search"),
            query = mapOf("q" to request.term) + page(startIndex = request.startIndex, limit = request.limit),
        ).toItemPage(account = account)
    }

    override suspend fun getItem(request: ItemRequest): MediaItem {
        val account = account(id = request.accountId)
        return api.get(account = account, path = listOf("api", "items", request.itemId)).toMediaItem(account = account)
    }

    override suspend fun setUserState(request: UserStateRequest) {
        val account = account(id = request.accountId)
        val state = when (request.kind) {
            UserStateKind.FAVORITE -> "favorite"
            UserStateKind.PLAYED -> "watched"
            // Not in capabilities, so EmbyEx never asks. Kept for an exhaustive when.
            UserStateKind.HIDDEN_FROM_RESUME -> throw PluginException(code = ErrorCode.UNSUPPORTED)
        }
        api.send(
            account = account,
            method = if (request.value) "PUT" else "DELETE",
            path = listOf("api", "items", request.itemId, state),
        )
    }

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
                // A token for this one stream that expires, never the account's own token.
                headers = listOf(Header(name = "Authorization", value = "Bearer ${play.getString("streamToken")}")),
                expiresAt = Instant.fromEpochSeconds(play.getLong("expiresAt")),
            ),
            playSessionId = play.getString("sessionId"),
            mediaSourceId = play.getString("fileId"),
        )
    }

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

    override fun onRequestFailed(exception: Exception) {
        // Only the type: messages from HTTP and JSON code can contain URLs.
        Log.w("AcmePlugin", "Request failed: ${exception::class.java.simpleName}")
    }
}
```

## 9. Run it

1. Build and install the plugin: `./gradlew :app:installDebug`.
2. In EmbyEx, open **Settings › Plugins**, tap **Review** on "Acme Media Server", then **Trust**.
3. Tap **Sign in**, and sign in to your server.
4. Home shows Continue watching, Favorites and a New in row per library. Search, details, playback, favorites and watched state all go through the plugin.

If calls fail with `ACCESS_DENIED`, your EmbyEx build isn't signed with EmbyEx's release key; see [Troubleshooting](getting-started.md#every-call-fails-or-sign-in-never-finishes).

## Next steps

- **Events.** If your server can push changes, for example over a WebSocket, call `notifyChanged` and `notifyAccountInvalid`. See [Events](api-reference.md#events).
- **More capabilities.** `SERVER_INFO`, `HOME_LAYOUT_SYNC` and `HIDE_FROM_RESUME` work today. `DOWNLOADS` and `USER_DATA_SYNC` are ready for when EmbyEx downloads from plugin accounts. The [reference](api-reference.md) has an example for each.
- **Sign out.** `signOut` here forgets the account and ends the server session. EmbyEx doesn't call it yet.
