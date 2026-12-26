package app.deference.embycl.data.repository.plugin

import app.deference.embycl.core.session.Session
import app.deference.embycl.domain.model.plugin.PluginId
import org.koin.core.annotation.Single

@Single(binds = [PluginAccountSession::class])
internal class PluginAccountSessionImpl : PluginAccountSession {
    override fun activePlugin(): PluginId? = Session.pluginId

    override fun signIn(
        pluginId: PluginId,
        account: PluginAccount,
    ) = Session.loginPlugin(
        pluginId = pluginId,
        accountId = account.accountId,
        serverId = pluginServerId(
            pluginId = pluginId,
            serverId = account.serverId,
        ),
        userId = account.userId,
        serverName = account.serverName,
        userName = account.userName,
    )

    override fun signOut() = Session.logout()
}
