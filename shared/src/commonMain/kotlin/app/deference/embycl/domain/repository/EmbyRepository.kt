package app.deference.embycl.domain.repository

import app.deference.embycl.domain.model.EmbyHome
import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.EmbyItemsResult
import app.deference.embycl.domain.model.EmbyPlaybackEvent
import app.deference.embycl.domain.model.EmbyPlaybackRequest
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Duration

interface EmbyRepository {
    val changes: Flow<Unit> get() = emptyFlow()
    /** Returns a player request, or null when local playback was handled by the repository. */
    suspend fun play(item: EmbyItem): EmbyPlaybackRequest? = null
    /** Streams from the server even when a saved copy exists. */
    suspend fun playFromServer(item: EmbyItem): EmbyPlaybackRequest? = play(item)
	suspend fun serverInfo(): ServerDetails
	suspend fun home(layout: HomeLayoutPrefs): EmbyHome
	suspend fun homeSection(id: HomeSectionId, startIndex: Int = 0): HomeSectionResult
	suspend fun hideFromResume(itemId: String, hide: Boolean)
	suspend fun libraries(): List<EmbyItem>
	suspend fun items(parentId: String, startIndex: Int = 0): EmbyItemsResult
	suspend fun search(term: String): List<EmbyItem>
	suspend fun item(id: String): EmbyItem
	fun userImageUrl(): String
	fun streamUrl(item: EmbyItem): String
	suspend fun toggleFavorite(itemId: String, isFavorite: Boolean)
	suspend fun togglePlayed(itemId: String, isPlayed: Boolean)
    /** Caller owns ordering. Returns only after the server accepts the report. */
    suspend fun reportPlayback(
        request: EmbyPlaybackRequest,
        position: Duration,
        event: EmbyPlaybackEvent,
        isPaused: Boolean = false,
    )
}
