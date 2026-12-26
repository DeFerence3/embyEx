package app.deference.embycl.data.repository.plugin

/**
 * A signed-in plugin account as the plugin describes it, already checked
 * against EmbyEx's limits. [serverId] is the plugin's own id; EmbyEx stores it
 * namespaced, see [pluginServerId]. [imageAccess] is kept in memory only.
 */
internal data class PluginAccount(
    val accountId: String,
    val serverId: String,
    val userId: String,
    val serverName: String,
    val userName: String,
    val imageAccess: PluginImageAccess,
)
