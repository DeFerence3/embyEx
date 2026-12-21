package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow

/**
 * Finds, trusts and talks to plugins. Android binds plugin apps over AIDL;
 * desktop and iOS have no plugins. Every call is main-safe.
 *
 * Plugin management and [verifyAccount] return expected outcomes as results.
 * Catalogue calls throw [PluginCallException]. Everything they return has
 * passed EmbyEx's limits: ids are bounded single lines, text is capped, and
 * pages are never longer than the limit asked for.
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

    /** The plugin's name, version and optional features. */
    suspend fun details(id: PluginId): PluginDetails

    /** Only for plugins with `SERVER_INFO`. */
    suspend fun serverInfo(account: DownloadConnection.Plugin): ServerInfo

    suspend fun libraries(account: DownloadConnection.Plugin): List<EmbyItem>

    suspend fun section(
        account: DownloadConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage

    /** The items inside a library, folder, series or season. */
    suspend fun children(
        account: DownloadConnection.Plugin,
        parentId: String,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage

    /** Only for plugins with `SEARCH`. */
    suspend fun search(
        account: DownloadConnection.Plugin,
        term: String,
        limit: Int,
    ): PluginItemPage

    /** One item with its streams, sources and people. */
    suspend fun item(
        account: DownloadConnection.Plugin,
        itemId: String,
    ): EmbyItem

    /** Only for plugins with the matching feature: `FAVORITES`, `PLAYED_STATE` or `HIDE_FROM_RESUME`. */
    suspend fun setUserState(
        account: DownloadConnection.Plugin,
        itemId: String,
        state: PluginUserState,
        value: Boolean,
    )
}
