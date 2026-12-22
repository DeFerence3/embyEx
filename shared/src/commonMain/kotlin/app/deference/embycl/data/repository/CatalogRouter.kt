package app.deference.embycl.data.repository

import app.deference.embycl.data.repository.plugin.PluginCatalogRepository
import app.deference.embycl.data.repository.plugin.PluginImageAccessStore
import app.deference.embycl.domain.model.MediaHome
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.MediaItemsResult
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.PlaybackRequest
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import app.deference.embycl.domain.repository.DownloadEnvironment
import app.deference.embycl.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import org.koin.core.annotation.Single
import kotlin.time.Duration

/**
 * Sends each catalogue call to the server of the signed-in account: its plugin
 * for a plugin account, Emby otherwise. With no connection the call goes to
 * Emby, exactly as before plugins existed; `MediaRepositoryImpl` only reaches a
 * server while a connection exists. Calls about a playback go to the account that
 * started it, which then refuses them if it is no longer the active one.
 */
// Bound to itself only: `MediaRepositoryImpl` is the app's `MediaRepository`.
@Single(binds = [CatalogRouter::class])
internal class CatalogRouter(
    private val emby: RemoteEmbyRepository,
    private val plugins: PluginCatalogRepository,
    private val environment: DownloadEnvironment,
    private val images: PluginImageAccessStore,
) : MediaRepository {
    override val changes: Flow<Unit> = merge(emby.changes, plugins.changes)

    override suspend fun play(item: MediaItem): PlaybackRequest {
        val account = pluginAccount() ?: return emby.play(item = item)
        return plugins.play(
            account = account,
            item = item,
        )
    }

    // Both always stream from the server here: saved copies are played by `MediaRepositoryImpl`.
    override suspend fun playFromServer(item: MediaItem): PlaybackRequest = play(item = item)

    /** Goes to the server of the account that started [request], which may no longer be the active one. */
    override suspend fun playAt(
        request: PlaybackRequest,
        index: Int,
    ): PlaybackRequest = when (val connection = request.connection) {
        is AccountConnection.Emby -> emby.playAt(
            request = request,
            index = index,
        )
        is AccountConnection.Plugin -> plugins.playAt(
            account = connection,
            request = request,
            index = index,
        )
    }

    override suspend fun serverInfo(): ServerDetails {
        val account = pluginAccount() ?: return emby.serverInfo()
        return plugins.serverInfo(account = account)
    }

    override suspend fun home(layout: HomeLayoutPrefs): MediaHome {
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

    override suspend fun libraries(): List<MediaItem> {
        val account = pluginAccount() ?: return emby.libraries()
        return plugins.libraries(account = account)
    }

    override suspend fun items(
        parentId: String,
        startIndex: Int,
    ): MediaItemsResult {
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

    override suspend fun search(term: String): List<MediaItem> {
        val account = pluginAccount() ?: return emby.search(term = term)
        return plugins.search(
            account = account,
            term = term,
        )
    }

    override suspend fun item(id: String): MediaItem {
        val account = pluginAccount() ?: return emby.item(id = id)
        return plugins.item(
            account = account,
            id = id,
        )
    }

    /** A plugin account's picture comes with its account check; Shell and Settings read it again after a reconnect. */
    override fun userImageUrl(): String {
        val account = pluginAccount() ?: return emby.userImageUrl()
        return images.get(account = account)?.userImageUrl.orEmpty()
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
        request: PlaybackRequest,
        position: Duration,
        event: PlaybackEvent,
        isPaused: Boolean,
    ) {
        when (val connection = request.connection) {
            is AccountConnection.Emby -> emby.reportPlayback(
                request = request,
                position = position,
                event = event,
                isPaused = isPaused,
            )
            is AccountConnection.Plugin -> plugins.reportPlayback(
                account = connection,
                request = request,
                position = position,
                event = event,
                isPaused = isPaused,
            )
        }
    }

    private fun pluginAccount(): AccountConnection.Plugin? = when (val connection = environment.connection.value) {
        is AccountConnection.Plugin -> connection
        is AccountConnection.Emby, null -> null
    }
}
