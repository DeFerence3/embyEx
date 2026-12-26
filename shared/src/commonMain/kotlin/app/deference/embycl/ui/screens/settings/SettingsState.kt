package app.deference.embycl.ui.screens.settings

import app.deference.embycl.ui.screens.settings.components.SettingsAccount

/** The Settings list: who is signed in, and the categories this platform offers. */
data class SettingsState(
    val account: SettingsAccount = SettingsAccount(),
    val pages: List<SettingsPage> = emptyList(),
    /** Plugins waiting for the user to trust them, or to trust them again. */
    val pluginsToReview: Int = 0,
)
