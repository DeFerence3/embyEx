package app.deference.embycl.ui.screens.settings

sealed interface SettingsAction {
    /** Sent after the user confirms. */
    data object SignOut : SettingsAction
}
