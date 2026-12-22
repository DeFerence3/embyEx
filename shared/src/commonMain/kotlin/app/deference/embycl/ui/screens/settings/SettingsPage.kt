package app.deference.embycl.ui.screens.settings

import kotlinx.serialization.Serializable

/** The categories on the Settings list, in the order they are shown. */
@Serializable
enum class SettingsPage {
    HOME,
    PLUGINS,
    /** Only where the platform has player settings. */
    PLAYBACK,
    APPEARANCE,
    SERVER,
    ABOUT,
}
