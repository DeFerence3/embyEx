package app.deference.embycl.domain.repository

import app.deference.embycl.domain.model.MediaHome
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.MediaItemsResult
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.PlaybackRequest
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Duration

interface MediaRepository {
    val changes: Flow<Unit> get() = emptyFlow()
    /** Returns a player request, or null when local playback was handled by the repository. */
    suspend fun play(item: MediaItem): PlaybackRequest? = null
    /** Streams from the server even when a saved copy exists. */
    suspend fun playFromServer(item: MediaItem): PlaybackRequest? = play(item)
    /**
     * [request]'s queue with the item at [index] selected and a stream made for it. Throws when the request's
     * account is no longer the active one, or when the server can't stream the item.
     */
    suspend fun playAt(
        request: PlaybackRequest,
        index: Int,
    ): PlaybackRequest
	suspend fun serverInfo(): ServerDetails
	suspend fun home(layout: HomeLayoutPrefs): MediaHome
	suspend fun homeSection(id: HomeSectionId, startIndex: Int = 0): HomeSectionResult
	suspend fun hideFromResume(itemId: String, hide: Boolean)
	suspend fun libraries(): List<MediaItem>
	suspend fun items(parentId: String, startIndex: Int = 0): MediaItemsResult
	suspend fun search(term: String): List<MediaItem>
	suspend fun item(id: String): MediaItem
	fun userImageUrl(): String
	suspend fun toggleFavorite(itemId: String, isFavorite: Boolean)
	suspend fun togglePlayed(itemId: String, isPlayed: Boolean)
    /**
     * Caller owns ordering. Returns only after the server accepts the report, or at once when the server
     * doesn't keep playback progress.
     */
    suspend fun reportPlayback(
        request: PlaybackRequest,
        position: Duration,
        event: PlaybackEvent,
        isPaused: Boolean = false,
    )
}
