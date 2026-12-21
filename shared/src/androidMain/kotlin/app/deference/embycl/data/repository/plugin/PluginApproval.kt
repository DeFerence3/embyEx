package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.PluginId

/**
 * A plugin the user approved: the certificate they were shown, plus the name and
 * version to show if the plugin is uninstalled later.
 */
internal data class PluginApproval(
    val id: PluginId,
    /** Same format as [InstalledPlugin.certificateSha256]. */
    val certificateSha256: String,
    val name: String,
    val versionName: String?,
)
