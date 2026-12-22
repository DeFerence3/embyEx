package app.deference.embycl.ui.screens.plugins

import app.deference.embycl.domain.model.plugin.Plugin

/**
 * Signing in with [plugin] would replace the active account on [serverName],
 * which then needs a new sign-in. Shown for confirmation first.
 */
data class PluginAccountSwitch(
    val plugin: Plugin,
    val serverName: String,
)
