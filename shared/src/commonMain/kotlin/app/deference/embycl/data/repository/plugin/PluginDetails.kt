package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.PluginCapability

/** What a plugin says about itself. */
internal data class PluginDetails(
    val displayName: String,
    val versionName: String?,
    val capabilities: Set<PluginCapability>,
)
