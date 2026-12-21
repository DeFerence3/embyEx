package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow

/**
 * Finds, trusts and talks to plugins. Android binds plugin apps over AIDL;
 * desktop and iOS have no plugins. Every call is main-safe, and expected
 * failures are results, not exceptions.
 */
internal interface PluginBackend {
    /** Installed plugins plus approved ones that were uninstalled, sorted by name. */
    val plugins: Flow<List<Plugin>>

    /** Pins [certificateSha256] if the installed plugin is still signed with it. */
    suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult

    /** Forgets the approval and drops any binding at once. */
    suspend fun revoke(id: PluginId)

    /** Asks the plugin whether [accountId] is signed in, and which server and user it belongs to. */
    suspend fun verifyAccount(
        id: PluginId,
        accountId: String,
    ): PluginAccountCheck
}
