package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.annotation.Single

/** Plugins are Android apps, so the desktop app never has any, and no plugin account can exist here. */
@Single(binds = [PluginBackend::class])
internal class NoPluginBackend : PluginBackend {
    override val plugins: Flow<List<Plugin>> = flowOf(value = emptyList())

    override suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult = PluginApprovalResult.NotInstalled

    override suspend fun revoke(id: PluginId) = Unit

    override suspend fun verifyAccount(
        id: PluginId,
        accountId: String,
    ): PluginAccountCheck = PluginAccountCheck.Unavailable

    override suspend fun details(id: PluginId): PluginDetails = notInstalled()

    override suspend fun serverInfo(account: DownloadConnection.Plugin): ServerInfo = notInstalled()

    override suspend fun libraries(account: DownloadConnection.Plugin): List<EmbyItem> = notInstalled()

    override suspend fun section(
        account: DownloadConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage = notInstalled()

    override suspend fun children(
        account: DownloadConnection.Plugin,
        parentId: String,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage = notInstalled()

    override suspend fun search(
        account: DownloadConnection.Plugin,
        term: String,
        limit: Int,
    ): PluginItemPage = notInstalled()

    override suspend fun item(
        account: DownloadConnection.Plugin,
        itemId: String,
    ): EmbyItem = notInstalled()

    override suspend fun setUserState(
        account: DownloadConnection.Plugin,
        itemId: String,
        state: PluginUserState,
        value: Boolean,
    ): Unit = notInstalled()

    private fun notInstalled(): Nothing = throw PluginCallException(failure = PluginFailure.NOT_INSTALLED)
}
