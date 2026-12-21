package app.deference.embycl.domain.repository

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginSignInResult
import kotlinx.coroutines.flow.Flow

/**
 * Plugins that connect EmbyEx to other media servers. Plugins exist on Android
 * only; on desktop and iOS [plugins] is always empty.
 */
interface PluginRepository {
    /** Installed plugins plus approved ones that were uninstalled. Updates when apps are installed, updated or removed. */
    val plugins: Flow<List<Plugin>>

    /**
     * Trusts [id] if its signing certificate still matches [certificateSha256],
     * the fingerprint the user was shown, and pins that certificate.
     */
    suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult

    /** Withdraws trust. EmbyEx stops using the plugin until it is approved again. */
    suspend fun revoke(id: PluginId)

    /**
     * Verifies [accountId], the account the plugin's sign-in screen returned,
     * and makes it the active account when the plugin reports it connected.
     */
    suspend fun signIn(
        id: PluginId,
        accountId: String,
    ): PluginSignInResult
}
