package app.deference.embycl.data.repository.plugin

import kotlinx.serialization.Serializable

/** How [PluginApproval] is saved in `plugin_trust.preferences_pb`, keyed by package name. */
@Serializable
internal data class StoredPluginApproval(
    val certificateSha256: String,
    val name: String,
    val versionName: String? = null,
)
