package app.deference.embycl.data.repository.home

import app.deference.embycl.data.repository.plugin.PluginHomeLayoutRemote
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.repository.DownloadEnvironment
import org.koin.core.annotation.Single

/**
 * Sends Home layout calls to the server of the signed-in account: its plugin for a plugin account, Emby otherwise,
 * as `CatalogRouter` does for the catalogue. With no connection the call goes to Emby, as before plugins existed.
 */
@Single(binds = [HomeLayoutRemote::class])
internal class HomeLayoutRouter(
    private val emby: EmbyHomeLayoutRemote,
    private val plugins: PluginHomeLayoutRemote,
    private val environment: DownloadEnvironment,
) : HomeLayoutRemote {

    override suspend fun isSupported(): Boolean {
        val account = pluginAccount() ?: return emby.isSupported()
        return plugins.isSupported(account = account)
    }

    override suspend fun fetch(): HomeLayoutPrefs? {
        val account = pluginAccount() ?: return emby.fetch()
        return plugins.fetch(account = account)
    }

    override suspend fun send(layout: HomeLayoutPrefs) {
        val account = pluginAccount() ?: return emby.send(layout = layout)
        plugins.send(
            account = account,
            layout = layout,
        )
    }

    private fun pluginAccount(): AccountConnection.Plugin? = when (val connection = environment.connection.value) {
        is AccountConnection.Plugin -> connection
        is AccountConnection.Emby, null -> null
    }
}
