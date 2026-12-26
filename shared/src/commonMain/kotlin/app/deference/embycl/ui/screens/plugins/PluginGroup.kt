package app.deference.embycl.ui.screens.plugins

import app.deference.embycl.domain.model.plugin.Plugin

/** One section of the Plugins page. Never empty. */
data class PluginGroup(
    val kind: PluginGroupKind,
    val plugins: List<Plugin>,
)
