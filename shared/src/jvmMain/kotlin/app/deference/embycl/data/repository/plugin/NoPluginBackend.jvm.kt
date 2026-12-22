package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.annotation.Single
import kotlin.time.Duration

/** Plugins are Android apps, so the desktop app never has any, and no plugin account can exist here. */
@Single(binds = [PluginBackend::class])
internal class NoPluginBackend : PluginBackend {
    override val plugins: Flow<List<Plugin>> = flowOf(value = emptyList())

    override suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult = PluginApprovalResult.NotInstalled

    override suspend fun revoke(id: PluginId) = Unit

    override suspend fun signInScreenAddress(id: PluginId): String? = null

    override suspend fun verifyAccount(
        id: PluginId,
        accountId: String,
    ): PluginAccountCheck = PluginAccountCheck.Unavailable

    override suspend fun details(id: PluginId): PluginDetails = notInstalled()

    override suspend fun serverInfo(account: AccountConnection.Plugin): ServerInfo = notInstalled()

    override suspend fun libraries(account: AccountConnection.Plugin): List<MediaItem> = notInstalled()

    override suspend fun section(
        account: AccountConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage = notInstalled()

    override suspend fun children(
        account: AccountConnection.Plugin,
        parentId: String,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage = notInstalled()

    override suspend fun search(
        account: AccountConnection.Plugin,
        term: String,
        limit: Int,
    ): PluginItemPage = notInstalled()

    override suspend fun item(
        account: AccountConnection.Plugin,
        itemId: String,
    ): MediaItem = notInstalled()

    override suspend fun setUserState(
        account: AccountConnection.Plugin,
        itemId: String,
        state: PluginUserState,
        value: Boolean,
    ): Unit = notInstalled()

    override suspend fun resolvePlayback(
        account: AccountConnection.Plugin,
        itemId: String,
        startPosition: Duration,
    ): PluginPlayback = notInstalled()

    override suspend fun reportPlayback(
        account: AccountConnection.Plugin,
        itemId: String,
        event: PlaybackEvent,
        position: Duration,
        paused: Boolean,
        playSessionId: String?,
        mediaSourceId: String?,
    ): Unit = notInstalled()

    override suspend fun homeLayout(account: AccountConnection.Plugin): String? = notInstalled()

    override suspend fun setHomeLayout(
        account: AccountConnection.Plugin,
        layout: String,
    ): Unit = notInstalled()

    override fun events(account: AccountConnection.Plugin): Flow<PluginAccountEvent> = flow { notInstalled() }

    private fun notInstalled(): Nothing = throw PluginCallException(failure = PluginFailure.NOT_INSTALLED)
}
