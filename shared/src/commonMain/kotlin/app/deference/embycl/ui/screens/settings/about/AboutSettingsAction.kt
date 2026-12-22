package app.deference.embycl.ui.screens.settings.about

sealed interface AboutSettingsAction {
    data object OpenChangelog : AboutSettingsAction
    data object RetryChangelog : AboutSettingsAction
    data object DismissChangelog : AboutSettingsAction
}
