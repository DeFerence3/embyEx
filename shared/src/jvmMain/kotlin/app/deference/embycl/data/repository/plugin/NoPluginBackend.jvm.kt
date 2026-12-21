package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.annotation.Single

/** Plugins are Android apps, so the desktop app never has any. */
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
}
