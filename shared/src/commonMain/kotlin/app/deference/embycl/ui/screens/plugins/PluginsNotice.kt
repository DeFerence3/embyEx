package app.deference.embycl.ui.screens.plugins

/** A failed action, shown until the user dismisses it. */
data class PluginsNotice(
    val pluginName: String,
    val kind: PluginsNoticeKind,
)
