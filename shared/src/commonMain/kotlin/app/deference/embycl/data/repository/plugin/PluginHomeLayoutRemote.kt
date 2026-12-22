package app.deference.embycl.data.repository.plugin

import app.deference.embycl.data.repository.home.HomeLayoutCodec
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.plugin.PluginCapability
import app.deference.embycl.domain.repository.AccountSession
import org.koin.core.annotation.Single

/**
 * Keeps the Home layout on a plugin account's server, for plugins with `HOME_LAYOUT_SYNC`. The server stores
 * [HomeLayoutCodec.encodeToString]'s string unchanged; without the capability the layout stays on this device.
 */
@Single
internal class PluginHomeLayoutRemote(
    private val backend: PluginBackend,
    private val session: AccountSession,
) {
    suspend fun isSupported(account: AccountConnection.Plugin): Boolean =
        PluginCapability.HOME_LAYOUT_SYNC in backend.details(id = account.pluginId).capabilities

    /** Null when the server keeps none, or keeps one EmbyEx can't read: the next change then replaces it. */
    suspend fun fetch(account: AccountConnection.Plugin): HomeLayoutPrefs? = call(account = account) {
        backend.homeLayout(account = account)?.let { HomeLayoutCodec.decodeFromString(value = it) }
    }

    suspend fun send(
        account: AccountConnection.Plugin,
        layout: HomeLayoutPrefs,
    ) = call(account = account) {
        backend.setHomeLayout(
            account = account,
            layout = HomeLayoutCodec.encodeToString(layout = layout),
        )
    }

    /** Fails with [PluginFailure.UNSUPPORTED] before reaching a plugin without the capability. */
    private suspend fun <T> call(
        account: AccountConnection.Plugin,
        block: suspend () -> T,
    ): T = session.expiringWhenSignInRequired(account = account) {
        if (!isSupported(account = account)) throw PluginCallException(failure = PluginFailure.UNSUPPORTED)
        block()
    }
}
