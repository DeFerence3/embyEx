package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.PluginId

/**
 * The server id EmbyEx stores for a plugin account: `plugin:<package>:<server id>`.
 * Namespacing stops a plugin from reaching another plugin's or Emby's accounts
 * and downloads. Package names can't contain ':', so the value is unambiguous.
 */
internal fun pluginServerId(
    pluginId: PluginId,
    serverId: String,
): String = "plugin:${pluginId.packageName}:$serverId"
