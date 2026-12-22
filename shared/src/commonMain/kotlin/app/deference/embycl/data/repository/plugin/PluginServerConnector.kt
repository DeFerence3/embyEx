package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.repository.OfflineServerResult
import org.koin.core.annotation.Single

/**
 * Checks that a plugin account still works, as `OfflineServerConnector` does for an Emby address. Each answer also
 * refreshes the account's image access: kept when connected, emptied when the account can no longer be used.
 */
@Single
internal class PluginServerConnector(
    private val backend: PluginBackend,
    private val images: PluginImageAccessStore,
) {
    /**
     * A plugin that is no longer approved counts as unavailable, so the account
     * stays and works again once the plugin is approved again.
     */
    suspend fun verify(connection: AccountConnection.Plugin): OfflineServerResult = when (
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
            val result = when {
                serverId != connection.serverId -> OfflineServerResult.WRONG_SERVER
                check.account.userId != connection.userId -> OfflineServerResult.SIGN_IN_REQUIRED
                else -> OfflineServerResult.CONNECTED
            }
            rememberImages(
                connection = connection,
                access = if (result == OfflineServerResult.CONNECTED) check.account.imageAccess else PluginImageAccess(),
            )
            result
        }
        PluginAccountCheck.SignInRequired -> {
            rememberImages(
                connection = connection,
                access = PluginImageAccess(),
            )
            OfflineServerResult.SIGN_IN_REQUIRED
        }
        PluginAccountCheck.WrongServer -> {
            rememberImages(
                connection = connection,
                access = PluginImageAccess(),
            )
            OfflineServerResult.WRONG_SERVER
        }
        // The last access stays: it may work again once the plugin or its server is back.
        PluginAccountCheck.Unavailable, PluginAccountCheck.NotApproved -> OfflineServerResult.UNAVAILABLE
    }

    private fun rememberImages(
        connection: AccountConnection.Plugin,
        access: PluginImageAccess,
    ) = images.remember(
        pluginId = connection.pluginId,
        accountId = connection.accountId,
        access = access,
    )
}
