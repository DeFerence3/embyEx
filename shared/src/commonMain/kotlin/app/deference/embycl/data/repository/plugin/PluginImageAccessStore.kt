package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.core.annotation.Single

/**
 * The image access of the plugin account checked last, kept in memory only. The app has one active account, so a
 * check of another account replaces it; access from a failed check is empty.
 */
@Single
internal class PluginImageAccessStore {
    private val latest = MutableStateFlow<Entry?>(value = null)

    /** What the latest check of [account] gave, or null when it hasn't been checked since the app started. */
    fun get(account: AccountConnection.Plugin): PluginImageAccess? =
        latest.value?.takeIf { it.pluginId == account.pluginId && it.accountId == account.accountId }?.access

    fun remember(
        pluginId: PluginId,
        accountId: String,
        access: PluginImageAccess,
    ) {
        latest.value = Entry(
            pluginId = pluginId,
            accountId = accountId,
            access = access,
        )
    }

    private data class Entry(
        val pluginId: PluginId,
        val accountId: String,
        val access: PluginImageAccess,
    ) {
        override fun toString(): String = "Entry(pluginId=$pluginId, accountId=<redacted>, access=$access)"
    }
}
