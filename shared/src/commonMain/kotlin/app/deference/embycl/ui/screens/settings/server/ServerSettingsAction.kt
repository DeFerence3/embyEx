package app.deference.embycl.ui.screens.settings.server

sealed interface ServerSettingsAction {
    data object Refresh : ServerSettingsAction
}
