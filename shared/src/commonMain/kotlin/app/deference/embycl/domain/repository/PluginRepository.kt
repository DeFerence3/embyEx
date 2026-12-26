package app.deference.embycl.domain.repository

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginSignInResult
import app.deference.embycl.domain.model.plugin.PluginSignInScreen
import kotlinx.coroutines.flow.Flow

/**
 * Plugins that connect EmbyEx to other media servers. Each platform finds and
 * talks to plugins its own way. Platforms without a plugin host yet (desktop and
 * iOS today) report no [plugins].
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
     * The plugin's own sign-in screen, or null when [id] is not trusted, not
     * installed, can't be used, or no longer signed with the approved certificate.
     */
    suspend fun signInScreen(id: PluginId): PluginSignInScreen?

    /**
     * Verifies [accountId], the account the plugin's sign-in screen returned,
     * and makes it the active account when the plugin reports it connected.
     */
    suspend fun signIn(
        id: PluginId,
        accountId: String,
    ): PluginSignInResult
}
