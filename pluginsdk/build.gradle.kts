// The public contract between EmbyEx and media-server plugin apps. A plain Android library because
// the Android KMP library plugin does not compile AIDL. Everything here is permanent public API:
// AIDL methods and parcelable fields may only be appended, never renamed, reordered or removed.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "app.deference.embyex.plugin"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        aidl = true
    }
}

kotlin {
    explicitApi()
}

dependencies {
    // Public API: suspend functions and Flow from MediaPluginClient.
    api(libs.kotlinx.coroutines.android)
}
