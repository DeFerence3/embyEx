# Build your first EmbyEx plugin

This guide takes you from an empty Android project to a plugin that EmbyEx lists, trusts and plays from. It uses a small built-in catalogue instead of a real server, so you can see the whole flow working before you write any network code. When it works, replace the catalogue with calls to your server; [example-plugin.md](example-plugin.md) shows a complete plugin that does that.

For the full method and type reference, see [api-reference.md](api-reference.md) and [api-types.md](api-types.md).

## What a plugin does

A plugin is a separate Android app that connects EmbyEx to a media server EmbyEx doesn't know, such as your own. The work is split like this:

| Your plugin | EmbyEx |
|---|---|
| Signs the user in to your server and keeps the credentials | Shows libraries, Home rows, details, search and settings |
| Answers requests for libraries, items, search results and stream addresses | Plays the stream in its own player |
| Reports progress, favorites and watched state to your server, if it supports them | Builds the Up next queue, and keeps local fallbacks for features your server lacks |

EmbyEx talks to your plugin over a bound service using AIDL. You don't write AIDL yourself: you extend `MediaPluginService` from the plugin SDK and override Kotlin `suspend` functions. The SDK converts every call and answer for you.

## Requirements

| What | Version | Why |
|---|---|---|
| Android Gradle Plugin | 9.x | The examples use AGP 9's built-in Kotlin support. |
| Kotlin | 2.4.20 or newer | The SDK is built with Kotlin 2.4.20. Older compilers may not read its metadata. |
| `compileSdk` | Android 37.1 or newer | The SDK is compiled against 37.1, and the AAR requires apps to match. |
| `minSdk` | 24 or higher | The same as EmbyEx. |
| Java | 21 | The SDK's bytecode target. |

You also need a phone or emulator with EmbyEx installed.

## 1. Add the SDK

The SDK is not published to a Maven repository yet. Until it is, build it from the EmbyEx repository and copy the AAR into your project.

```shell
# In the EmbyEx repository
./gradlew :pluginsdk:assembleRelease
# The AAR is written to pluginsdk/build/outputs/aar/pluginsdk-release.aar
```

Copy `pluginsdk-release.aar` to `app/libs/` in your plugin project.

AGP 9.0 to 9.5 compiles Kotlin with Kotlin 2.2.10 unless you choose a version. Choose one in the top-level build file:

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

In the app module, compile against Android 37.1 and add the AAR. A local AAR doesn't bring its dependencies, so also add the SDK's one dependency, Kotlin coroutines:

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.demoplugin"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.demoplugin"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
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

## 2. Declare the service and the sign-in screen

EmbyEx finds plugins by the intent action of their service. Add both components to `AndroidManifest.xml`:

```xml
<application>
    <service
        android:name=".DemoPluginService"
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
            android:value="com.example.demoplugin.SetupActivity" />
    </service>

    <activity
        android:name=".SetupActivity"
        android:exported="true" />
</application>
```

Each line has a job:

| Entry | Why |
|---|---|
| `android:exported="true"` on the service | EmbyEx is another app, so it can only bind to an exported service. |
| `android:permission="…BIND_MEDIA_PLUGIN"` | EmbyEx defines this permission with `signature` protection, so only EmbyEx can bind. EmbyEx refuses a plugin whose service doesn't require it. You don't need `<uses-permission>` for it. |
| The `MEDIA_SERVER` action | How EmbyEx finds your service. Declare exactly one such service per app. |
| `API_VERSION` | The contract version your SDK implements, `PluginContract.API_VERSION`. Today that is `1`. |
| `SETUP_ACTIVITY` | The fully qualified class name of your sign-in activity. |
| `android:exported="true"` on the activity | EmbyEx starts it by its explicit name. |

## 3. Write the service

Extend `MediaPluginService` and override the six required methods. This version serves one library with two videos from a list in memory. Replace the two URLs with video files your phone can reach.

```kotlin
package com.example.demoplugin

import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.MediaPluginService
import app.deference.embyex.plugin.sdk.PluginException
import app.deference.embyex.plugin.sdk.model.AccountInfo
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.HomeSection
import app.deference.embyex.plugin.sdk.model.ItemKind
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.LibraryKind
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginCapability
import app.deference.embyex.plugin.sdk.model.StreamTicket
import app.deference.embyex.plugin.sdk.request.ChildrenRequest
import app.deference.embyex.plugin.sdk.request.ItemRequest
import app.deference.embyex.plugin.sdk.request.LibrariesRequest
import app.deference.embyex.plugin.sdk.request.PlaybackRequest
import app.deference.embyex.plugin.sdk.request.SectionRequest
import app.deference.embyex.plugin.sdk.request.VerifyAccountRequest
import kotlin.time.Duration.Companion.minutes

class DemoPluginService : MediaPluginService() {
    override val displayName = "Demo server"
    override val versionName = "0.1"
    override val capabilities = emptySet<PluginCapability>()

    private val library = MediaItem(
        id = "library-movies",
        kind = ItemKind.LIBRARY,
        name = "Demo movies",
        libraryKind = LibraryKind.MOVIES,
        isFolder = true,
    )

    private val videos = listOf(
        MediaItem(
            id = "movie-1",
            kind = ItemKind.MOVIE,
            name = "First demo video",
            parentId = library.id,
            productionYear = 2024,
            runtime = 10.minutes,
        ),
        MediaItem(
            id = "movie-2",
            kind = ItemKind.MOVIE,
            name = "Second demo video",
            parentId = library.id,
            productionYear = 2025,
            runtime = 12.minutes,
        ),
    )

    private val streamUrls = mapOf(
        "movie-1" to "https://media.example.com/first.mp4",
        "movie-2" to "https://media.example.com/second.mp4",
    )

    override suspend fun verifyAccount(request: VerifyAccountRequest): AccountState =
        AccountState.Connected(
            account = AccountInfo(
                accountId = request.accountId,
                serverId = "demo-server",
                userId = "demo-user",
                serverName = "Demo server",
                userName = "Demo user",
            ),
        )

    override suspend fun getLibraries(request: LibrariesRequest): ItemPage =
        ItemPage(items = listOf(library), totalCount = 1)

    override suspend fun getSection(request: SectionRequest): ItemPage =
        when (val section = request.section) {
            HomeSection.ContinueWatching -> ItemPage(items = emptyList(), totalCount = 0)
            is HomeSection.LatestInLibrary -> videos
                .filter { it.parentId == section.libraryId }
                .page(startIndex = request.startIndex, limit = request.limit)
            HomeSection.Favorites -> ItemPage(items = emptyList(), totalCount = 0)
        }

    override suspend fun getChildren(request: ChildrenRequest): ItemPage {
        if (request.parentId != library.id) throw PluginException(code = ErrorCode.NOT_FOUND)
        return videos.page(startIndex = request.startIndex, limit = request.limit)
    }

    override suspend fun getItem(request: ItemRequest): MediaItem =
        (videos + library).firstOrNull { it.id == request.itemId }
            ?: throw PluginException(code = ErrorCode.NOT_FOUND)

    override suspend fun resolvePlayback(request: PlaybackRequest): PlaybackInfo {
        val url = streamUrls[request.itemId] ?: throw PluginException(code = ErrorCode.NOT_FOUND)
        return PlaybackInfo(stream = StreamTicket(url = url))
    }

    private fun List<MediaItem>.page(startIndex: Int, limit: Int): ItemPage =
        ItemPage(items = drop(startIndex).take(limit), totalCount = size)
}
```

A few things to notice:

- Every method gets a request object and returns a result. Throw `PluginException` with an `ErrorCode` when something fails; the SDK turns it into an error answer.
- `capabilities` is empty, so EmbyEx never calls the optional methods (search, favorites, progress and so on) and hides those actions. Add a capability only when you override its method.
- `getSection` handles every `HomeSection` case, because it is a sealed type. EmbyEx asks for Favorites only when you declare `FAVORITES`, but the compiler still makes you handle it.
- Pages respect `startIndex` and `limit`. EmbyEx asks for small pages and stops when it has `totalCount` items.

## 4. Write the sign-in screen

EmbyEx opens your setup activity to add an account. It expects an account id back. The demo has no credentials, so it returns a fixed id at once. A real plugin shows a form, signs in to its server and stores the credentials first; see [example-plugin.md](example-plugin.md).

```kotlin
package com.example.demoplugin

import android.app.Activity
import android.os.Bundle
import app.deference.embyex.plugin.sdk.PluginSetup

class SetupActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Any app can start an exported activity. Accept sign-ins only from EmbyEx.
        if (!PluginSetup.isStartedByHost(activity = this)) {
            finish()
            return
        }
        // Set when EmbyEx asks to sign an existing account in again.
        val accountId = PluginSetup.requestedAccountId(intent = intent) ?: "demo-account"
        setResult(RESULT_OK, PluginSetup.resultIntent(accountId = accountId))
        finish()
    }
}
```

`PluginSetup.isStartedByHost` only returns true when the activity was started for a result by an app holding EmbyEx's bind permission, so other apps can't use your sign-in screen to collect credentials.

## 5. Try it in EmbyEx

1. Install your plugin on the same device as EmbyEx.
2. In EmbyEx, open **Settings › Plugins**. Your plugin appears under **Waiting for review**.
3. Tap **Review**. EmbyEx shows your package name, version and signing-certificate fingerprint. Tap **Trust**. EmbyEx pins that certificate: an update signed with another key needs a new review.
4. Tap **Sign in** on your plugin's card. EmbyEx opens your setup activity, receives the account id, and calls `verifyAccount`. When it answers `Connected`, the account becomes the active one.
5. Home shows a **New in Demo movies** row, filled by `getSection`, and the **Libraries** tab shows the library, filled by `getLibraries` and `getChildren`. Open a video and press play: EmbyEx calls `getItem` for the details, then `resolvePlayback`, and plays the URL.

The sign-in screen's **Sign in with a plugin** button opens the same Plugins page.

## Troubleshooting

### Your plugin isn't listed

- Check the service has the `MEDIA_SERVER` action in an `<intent-filter>`, and is exported.
- Reinstall the plugin, or reopen the page: EmbyEx refreshes the list when apps are installed, updated or removed.

### Your plugin is under "Can't be used"

The card says why:

| Message | Fix |
|---|---|
| Made for an older version of EmbyEx | Rebuild with a newer SDK and raise `API_VERSION`. |
| Needs a newer version of EmbyEx | Update EmbyEx, or build against the SDK version EmbyEx implements. |
| Has no sign-in screen | Add the `SETUP_ACTIVITY` meta-data with the activity's full class name, and export that activity. |
| Its app has more than one plugin service | Keep one service with the `MEDIA_SERVER` action per app. |
| Its service isn't protected | Add `android:permission="app.deference.embyex.permission.BIND_MEDIA_PLUGIN"` to the service. |
| Signed with more than one certificate | Sign the APK with one key. EmbyEx pins a single certificate per plugin. |

### Every call fails, or sign-in never finishes

Your service answers only apps signed with EmbyEx's release certificate (`PluginContract.EMBYEX_CERTIFICATES_SHA256`). Every other caller gets `ACCESS_DENIED`. If you build EmbyEx yourself and sign it with your own debug key:

- Sign the plugin with the same key and override `trustSameSignerHost = true`, or
- add your EmbyEx build's certificate digest to `trustedHostCertificates`.

Remove either change before you publish the plugin.

### Logging

Override `onRequestFailed` to see why requests fail:

```kotlin
override fun onRequestFailed(exception: Exception) {
    Log.w("DemoPlugin", "Request failed: ${exception::class.simpleName}")
}
```

Never log tokens, passwords, authorization headers, or URLs that carry credentials. EmbyEx's SDK types already hide those values in `toString()`, but your own types and server responses don't.
