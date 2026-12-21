package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.repository.OfflineServerResult
import org.koin.core.annotation.Single

/** Checks that a plugin account still works, as `OfflineServerConnector` does for an Emby address. */
@Single
internal class PluginServerConnector(
    private val backend: PluginBackend,
) {
    /**
     * A plugin that is no longer approved counts as unavailable, so the account
     * stays and works again once the plugin is approved again.
     */
    suspend fun verify(connection: DownloadConnection.Plugin): OfflineServerResult = when (
        val check = backend.verifyAccount(
            id = connection.pluginId,
            accountId = connection.accountId,
        )
    ) {
        is PluginAccountCheck.Connected -> {
            val serverId = pluginServerId(
                pluginId = connection.pluginId,
                serverId = check.account.serverId,
            )
            when {
                serverId != connection.serverId -> OfflineServerResult.WRONG_SERVER
                check.account.userId != connection.userId -> OfflineServerResult.SIGN_IN_REQUIRED
                else -> OfflineServerResult.CONNECTED
            }
        }
        PluginAccountCheck.SignInRequired -> OfflineServerResult.SIGN_IN_REQUIRED
        PluginAccountCheck.WrongServer -> OfflineServerResult.WRONG_SERVER
        PluginAccountCheck.Unavailable, PluginAccountCheck.NotApproved -> OfflineServerResult.UNAVAILABLE
    }
}
