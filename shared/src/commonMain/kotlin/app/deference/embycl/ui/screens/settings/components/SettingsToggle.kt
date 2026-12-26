package app.deference.embycl.ui.screens.settings.components

/** An on/off setting shown with a switch. */
data class SettingsToggle(
    val title: String,
    val description: String,
    val checked: Boolean,
    val onCheckedChange: (Boolean) -> Unit,
)
