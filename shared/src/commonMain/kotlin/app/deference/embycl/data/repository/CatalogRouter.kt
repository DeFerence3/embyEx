package app.deference.embycl.data.repository

import app.deference.embycl.data.repository.plugin.PluginCallException
import app.deference.embycl.data.repository.plugin.PluginCatalogRepository
import app.deference.embycl.data.repository.plugin.PluginFailure
import app.deference.embycl.domain.model.EmbyHome
import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.EmbyItemsResult
import app.deference.embycl.domain.model.EmbyPlaybackEvent
import app.deference.embycl.domain.model.EmbyPlaybackRequest
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import app.deference.embycl.domain.repository.DownloadEnvironment
import app.deference.embycl.domain.repository.EmbyRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single
import kotlin.time.Duration

/**
 * Sends each catalogue call to the server of the signed-in account: its plugin
 * for a plugin account, Emby otherwise. With no connection the call goes to
 * Emby, exactly as before plugins existed; `EmbyRepositoryImpl` only reaches a
 * server while a connection exists.
 */
// Bound to itself only: `EmbyRepositoryImpl` is the app's `EmbyRepository`.
@Single(binds = [CatalogRouter::class])
internal class CatalogRouter(
    private val emby: RemoteEmbyRepository,
    private val plugins: PluginCatalogRepository,
    private val environment: DownloadEnvironment,
) : EmbyRepository {
    override val changes: Flow<Unit> = emby.changes

    override suspend fun play(item: EmbyItem): EmbyPlaybackRequest {
        pluginAccount() ?: return emby.play(item = item)
        throw playbackNotYetSupported()
    }

    override suspend fun playFromServer(item: EmbyItem): EmbyPlaybackRequest {
        // Emby always streams from the server here: its playFromServer is the default, play.
        pluginAccount() ?: return emby.play(item = item)
        throw playbackNotYetSupported()
    }

    override suspend fun serverInfo(): ServerDetails {
        val account = pluginAccount() ?: return emby.serverInfo()
        return plugins.serverInfo(account = account)
    }

    override suspend fun home(layout: HomeLayoutPrefs): EmbyHome {
        val account = pluginAccount() ?: return emby.home(layout = layout)
        return plugins.home(
            account = account,
            layout = layout,
        )
    }

    override suspend fun homeSection(
        id: HomeSectionId,
        startIndex: Int,
    ): HomeSectionResult {
        val account = pluginAccount() ?: return emby.homeSection(
            id = id,
            startIndex = startIndex,
        )
        return plugins.homeSection(
            account = account,
            id = id,
            startIndex = startIndex,
        )
    }

    override suspend fun hideFromResume(
        itemId: String,
        hide: Boolean,
    ) {
        val account = pluginAccount() ?: return emby.hideFromResume(
            itemId = itemId,
            hide = hide,
        )
        plugins.hideFromResume(
            account = account,
            itemId = itemId,
            hide = hide,
        )
    }

    override suspend fun libraries(): List<EmbyItem> {
        val account = pluginAccount() ?: return emby.libraries()
        return plugins.libraries(account = account)
    }

    override suspend fun items(
        parentId: String,
        startIndex: Int,
    ): EmbyItemsResult {
        val account = pluginAccount() ?: return emby.items(
            parentId = parentId,
            startIndex = startIndex,
        )
        return plugins.items(
            account = account,
            parentId = parentId,
            startIndex = startIndex,
        )
    }

    override suspend fun search(term: String): List<EmbyItem> {
        val account = pluginAccount() ?: return emby.search(term = term)
        return plugins.search(
            account = account,
            term = term,
        )
    }

    override suspend fun item(id: String): EmbyItem {
        val account = pluginAccount() ?: return emby.item(id = id)
        return plugins.item(
            account = account,
            id = id,
        )
    }

    /** The plugin account's picture comes with the image client changes in step 5. */
    override fun userImageUrl(): String = if (pluginAccount() == null) emby.userImageUrl() else ""

    override fun streamUrl(item: EmbyItem): String {
        pluginAccount() ?: return emby.streamUrl(item = item)
        throw playbackNotYetSupported()
    }

    override suspend fun toggleFavorite(
        itemId: String,
        isFavorite: Boolean,
    ) {
        val account = pluginAccount() ?: return emby.toggleFavorite(
            itemId = itemId,
            isFavorite = isFavorite,
        )
        plugins.toggleFavorite(
            account = account,
            itemId = itemId,
            isFavorite = isFavorite,
        )
    }

    override suspend fun togglePlayed(
        itemId: String,
        isPlayed: Boolean,
    ) {
        val account = pluginAccount() ?: return emby.togglePlayed(
            itemId = itemId,
            isPlayed = isPlayed,
        )
        plugins.togglePlayed(
            account = account,
            itemId = itemId,
            isPlayed = isPlayed,
        )
    }

    override suspend fun reportPlayback(
        request: EmbyPlaybackRequest,
        position: Duration,
        event: EmbyPlaybackEvent,
        isPaused: Boolean,
    ) {
        pluginAccount() ?: return emby.reportPlayback(
            request = request,
            position = position,
            event = event,
            isPaused = isPaused,
        )
        throw playbackNotYetSupported()
    }

    private fun pluginAccount(): DownloadConnection.Plugin? = when (val connection = environment.connection.value) {
        is DownloadConnection.Plugin -> connection
        is DownloadConnection.Emby, null -> null
    }

    // Plugin playback and progress arrive in the next step of this checkpoint, before any UI can sign in with a plugin.
    private fun playbackNotYetSupported() = PluginCallException(failure = PluginFailure.UNSUPPORTED)
}
