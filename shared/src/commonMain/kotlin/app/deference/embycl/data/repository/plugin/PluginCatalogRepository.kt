package app.deference.embycl.data.repository.plugin

import app.deference.embycl.data.repository.EPISODE_ORDER
import app.deference.embycl.data.repository.seasonQueue
import app.deference.embycl.data.repository.toPlaybackItem
import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.domain.model.MediaHome
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.MediaItemsResult
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.PlaybackItem
import app.deference.embycl.domain.model.PlaybackRequest
import app.deference.embycl.domain.model.PlaybackStream
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.download.OfflineAccountKey
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import app.deference.embycl.domain.model.plugin.PluginCapability
import app.deference.embycl.domain.repository.AccountSession
import app.deference.embycl.domain.repository.DownloadEnvironment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.supervisorScope
import org.koin.core.annotation.Single
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

/**
 * The catalogue of a plugin account, shaped like `RemoteEmbyRepository`'s. Where
 * the plugin lacks a feature, EmbyEx's own default applies: a local "hide from
 * Continue watching" list, server details from the plugin's own description,
 * and an Up next queue built from the series. Without `PROGRESS`, playback
 * isn't reported. Actions without a default, such as search or favorites, fail with
 * [PluginFailure.UNSUPPORTED], and the Favorites row is left out of Home.
 *
 * When the plugin says the account must sign in again, the account is expired,
 * as a 401 does for Emby.
 */
@Single
internal class PluginCatalogRepository(
    private val backend: PluginBackend,
    private val hiddenFromResume: HiddenFromResumeStore,
    private val session: AccountSession,
    private val environment: DownloadEnvironment,
    private val imageAccess: PluginImageAccessProvider,
) {
    private val changeSignals = MutableSharedFlow<Unit>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** Signals when the account's content changes: after a playback stops, as Emby's does, or when the plugin says so. */
    val changes: Flow<Unit> = changeSignals.asSharedFlow()

    /** The plugin says the active account's content changed on its server. */
    fun contentChanged() {
        changeSignals.tryEmit(value = Unit)
    }

    suspend fun serverInfo(account: AccountConnection.Plugin): ServerDetails = call(account = account) {
        val details = backend.details(id = account.pluginId)
        val info = if (PluginCapability.SERVER_INFO in details.capabilities) {
            backend.serverInfo(account = account)
        } else {
            ServerInfo(
                serverName = session.account.value?.serverName,
                packageName = listOfNotNull(details.displayName, details.versionName).joinToString(separator = " "),
            )
        }
        ServerDetails(info = info)
    }

    /** Like Emby's Home: the visible rows are asked for in parallel, and one failing row doesn't fail Home. */
    suspend fun home(
        account: AccountConnection.Plugin,
        layout: HomeLayoutPrefs,
    ): MediaHome = supervisorScope {
        val views = libraries(account = account)
        val capabilities = call(account = account) { backend.details(id = account.pluginId) }.capabilities
        val requested = layout.resolvedFor(libraries = views).visibleSections.filter { id ->
            when (id) {
                HomeSectionId.Downloaded -> false
                HomeSectionId.Favorites -> PluginCapability.FAVORITES in capabilities
                HomeSectionId.ContinueWatching,
                is HomeSectionId.LatestIn,
                -> true
            }
        }
        val sections = requested
            .map { id ->
                async {
                    id to section(
                        account = account,
                        id = id,
                        startIndex = 0,
                    )
                }
            }
            .awaitAll()
            .toMap()
        if (sections.isNotEmpty() && sections.values.all { it == HomeSectionResult.Failed }) {
            throw PluginCallException(failure = PluginFailure.UNAVAILABLE)
        }
        MediaHome(
            libraries = views,
            sections = sections,
        )
    }

    suspend fun homeSection(
        account: AccountConnection.Plugin,
        id: HomeSectionId,
        startIndex: Int,
    ): HomeSectionResult = section(
        account = account,
        id = id,
        startIndex = startIndex,
    )

    suspend fun hideFromResume(
        account: AccountConnection.Plugin,
        itemId: String,
        hide: Boolean,
    ) = call(account = account) {
        if (PluginCapability.HIDE_FROM_RESUME in backend.details(id = account.pluginId).capabilities) {
            backend.setUserState(
                account = account,
                itemId = itemId,
                state = PluginUserState.HIDDEN_FROM_RESUME,
                value = hide,
            )
        } else if (hide) {
            hiddenFromResume.hide(
                account = account.key(),
                itemId = itemId,
                position = backend.item(
                    account = account,
                    itemId = itemId,
                ).resumePosition(),
            )
        } else {
            hiddenFromResume.unhide(
                account = account.key(),
                itemId = itemId,
            )
        }
    }

    suspend fun libraries(account: AccountConnection.Plugin): List<MediaItem> = call(account = account) {
        backend.libraries(account = account)
    }

    /** Asks for as many items as Emby's library screen shows. When the plugin doesn't know the total, it counts what arrived. */
    suspend fun items(
        account: AccountConnection.Plugin,
        parentId: String,
        startIndex: Int,
    ): MediaItemsResult = call(account = account) {
        val page = backend.children(
            account = account,
            parentId = parentId,
            startIndex = startIndex,
            limit = LIBRARY_PAGE,
        )
        MediaItemsResult(
            items = page.items,
            totalRecordCount = page.total ?: (startIndex + page.items.size),
        )
    }

    suspend fun search(
        account: AccountConnection.Plugin,
        term: String,
    ): List<MediaItem> = call(account = account) {
        requireCapability(
            account = account,
            capability = PluginCapability.SEARCH,
        )
        backend.search(
            account = account,
            term = term.trim(),
            limit = SEARCH_LIMIT,
        ).items
    }

    suspend fun item(
        account: AccountConnection.Plugin,
        id: String,
    ): MediaItem = call(account = account) {
        backend.item(
            account = account,
            itemId = id,
        )
    }

    suspend fun toggleFavorite(
        account: AccountConnection.Plugin,
        itemId: String,
        isFavorite: Boolean,
    ) = setUserState(
        account = account,
        itemId = itemId,
        capability = PluginCapability.FAVORITES,
        state = PluginUserState.FAVORITE,
        value = isFavorite,
    )

    suspend fun togglePlayed(
        account: AccountConnection.Plugin,
        itemId: String,
        isPlayed: Boolean,
    ) = setUserState(
        account = account,
        itemId = itemId,
        capability = PluginCapability.PLAYED_STATE,
        state = PluginUserState.PLAYED,
        value = isPlayed,
    )

    /**
     * Like Emby's playback: an episode plays in its season's order, followed by the next season's first episode.
     * Only the selected item gets a stream; [playAt] asks for another item's stream when it plays.
     */
    suspend fun play(
        account: AccountConnection.Plugin,
        item: MediaItem,
    ): PlaybackRequest = call(account = account) {
        val parent = item.seasonId ?: item.parentId
        val siblings = if (item.isEpisode() && !parent.isNullOrBlank()) {
            optional {
                backend.children(
                    account = account,
                    parentId = parent,
                    startIndex = 0,
                    limit = LIBRARY_PAGE,
                ).items
            }
        } else {
            null
        }
        val season = seasonQueue(
            item = item,
            siblings = siblings.orEmpty(),
        )
        // Without the season from the server, the next season's opener would skip the rest of this one.
        val opener = if (!parent.isNullOrBlank() && siblings.orEmpty().any { it.id == item.id }) {
            nextSeasonOpener(
                account = account,
                item = item,
                seasonId = parent,
                season = season,
            )
        } else {
            null
        }
        val images = imageAccess.access(account = account)
        val items = (season + listOfNotNull(opener)).map { entry ->
            entry.toPlaybackItem(artworkHeaders = { url -> images.headersFor(address = url) })
        }
        val selectedIndex = items.indexOfFirst { it.id == item.id }
        requireActive(account = account)
        PlaybackRequest(
            items = items,
            selectedIndex = selectedIndex,
            stream = stream(
                account = account,
                entry = items[selectedIndex],
            ),
            connection = account,
        )
    }

    /** [request]'s queue playing the item at [index], with a fresh stream from the plugin. */
    suspend fun playAt(
        account: AccountConnection.Plugin,
        request: PlaybackRequest,
        index: Int,
    ): PlaybackRequest = call(account = account) {
        requireActive(account = account)
        require(index in request.items.indices) { "The queue has no item at $index." }
        request.copy(
            selectedIndex = index,
            stream = stream(
                account = account,
                entry = request.items[index],
            ),
        )
    }

    /** Without `PROGRESS` nothing is sent: the plugin's server doesn't keep progress, and EmbyEx keeps none for it. */
    suspend fun reportPlayback(
        account: AccountConnection.Plugin,
        request: PlaybackRequest,
        position: Duration,
        event: PlaybackEvent,
        isPaused: Boolean,
    ) = call(account = account) {
        requireActive(account = account)
        if (PluginCapability.PROGRESS !in backend.details(id = account.pluginId).capabilities) return@call
        backend.reportPlayback(
            account = account,
            itemId = request.item.id,
            event = event,
            position = position,
            paused = isPaused,
            playSessionId = request.stream.serverSessionId,
            mediaSourceId = request.stream.mediaSourceId,
        )
        if (event == PlaybackEvent.Stopped) changeSignals.tryEmit(value = Unit)
    }

    /**
     * The first episode of the season after [seasonId], found by walking the series' seasons, as Emby's
     * adjacent-episode query finds it. Null when the series ends there or a lookup fails: Up next then stops at
     * the season finale.
     */
    private suspend fun nextSeasonOpener(
        account: AccountConnection.Plugin,
        item: MediaItem,
        seasonId: String,
        season: List<MediaItem>,
    ): MediaItem? {
        val series = item.seriesId?.takeIf { it.isNotBlank() } ?: return null
        return optional {
            val seasons = backend.children(
                account = account,
                parentId = series,
                startIndex = 0,
                limit = LIBRARY_PAGE,
            ).items
                .filter { it.kind == ItemKind.SEASON }
                .sortedWith(comparator = compareBy<MediaItem> { it.indexNumber ?: 0 }.thenBy { it.name.lowercase() })
            val current = seasons.indexOfFirst { it.id == seasonId }
            val next = seasons.getOrNull(index = current + 1)?.takeIf { current >= 0 } ?: return@optional null
            backend.children(
                account = account,
                parentId = next.id,
                startIndex = 0,
                limit = LIBRARY_PAGE,
            ).items
                .filter { it.isEpisode() }
                .minWithOrNull(comparator = EPISODE_ORDER)
                ?.takeIf { opener -> season.none { it.id == opener.id } }
        }
    }

    /** A stream for [entry] from its resume point; plugin streams can expire, so each playback asks again. */
    private suspend fun stream(
        account: AccountConnection.Plugin,
        entry: PlaybackItem,
    ): PlaybackStream {
        val playback = backend.resolvePlayback(
            account = account,
            itemId = entry.id,
            startPosition = entry.positionMs.milliseconds,
        )
        return PlaybackStream(
            url = playback.url,
            headers = playback.headers,
            sessionId = Uuid.random().toString(),
            serverSessionId = playback.playSessionId,
            mediaSourceId = playback.mediaSourceId,
        )
    }

    /** Playback belongs to the account that started it; once another account is active its calls fail. */
    private fun requireActive(account: AccountConnection.Plugin) {
        check(environment.connection.value === account) { "Playback account changed." }
    }

    /** [block]'s result, or null when it fails for any reason but cancellation: lookups for Up next never stop playback. */
    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        null
    }

    /** One Home row; any failure other than cancellation becomes [HomeSectionResult.Failed], as for Emby. */
    private suspend fun section(
        account: AccountConnection.Plugin,
        id: HomeSectionId,
        startIndex: Int,
    ): HomeSectionResult = try {
        call(account = account) {
            when (id) {
                HomeSectionId.ContinueWatching -> continueWatching(
                    account = account,
                    startIndex = startIndex,
                )
                is HomeSectionId.LatestIn -> page(
                    account = account,
                    section = PluginSection.LatestIn(libraryId = id.libraryId),
                    startIndex = startIndex,
                    limit = LATEST_LIMIT,
                )
                HomeSectionId.Favorites -> {
                    requireCapability(
                        account = account,
                        capability = PluginCapability.FAVORITES,
                    )
                    page(
                        account = account,
                        section = PluginSection.Favorites,
                        startIndex = startIndex,
                        limit = FAVORITES_LIMIT,
                    )
                }
                HomeSectionId.Downloaded -> HomeSectionResult.Loaded(
                    items = emptyList(),
                    total = 0,
                )
            }
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        HomeSectionResult.Failed
    }

    /** Without `HIDE_FROM_RESUME`, items hidden on this device are left out of the plugin's row. */
    private suspend fun continueWatching(
        account: AccountConnection.Plugin,
        startIndex: Int,
    ): HomeSectionResult {
        val page = backend.section(
            account = account,
            section = PluginSection.ContinueWatching,
            startIndex = startIndex,
            limit = CONTINUE_LIMIT,
        )
        if (PluginCapability.HIDE_FROM_RESUME in backend.details(id = account.pluginId).capabilities) {
            return HomeSectionResult.Loaded(
                items = page.items,
                total = page.total,
            )
        }
        val hidden = hiddenFromResume.hidden(account = account.key())
        val visible = page.items.filter { item -> hidden[item.id] != item.resumePosition().inWholeMilliseconds }
        return HomeSectionResult.Loaded(
            items = visible,
            total = page.total?.minus(page.items.size - visible.size),
        )
    }

    private suspend fun page(
        account: AccountConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): HomeSectionResult {
        val page = backend.section(
            account = account,
            section = section,
            startIndex = startIndex,
            limit = limit,
        )
        return HomeSectionResult.Loaded(
            items = page.items,
            total = page.total,
        )
    }

    private suspend fun setUserState(
        account: AccountConnection.Plugin,
        itemId: String,
        capability: PluginCapability,
        state: PluginUserState,
        value: Boolean,
    ) = call(account = account) {
        requireCapability(
            account = account,
            capability = capability,
        )
        backend.setUserState(
            account = account,
            itemId = itemId,
            state = state,
            value = value,
        )
    }

    private suspend fun requireCapability(
        account: AccountConnection.Plugin,
        capability: PluginCapability,
    ) {
        if (capability !in backend.details(id = account.pluginId).capabilities) {
            throw PluginCallException(failure = PluginFailure.UNSUPPORTED)
        }
    }

    private suspend fun <T> call(
        account: AccountConnection.Plugin,
        block: suspend () -> T,
    ): T = session.expiringWhenSignInRequired(
        account = account,
        block = block,
    )

    private fun AccountConnection.Plugin.key() = OfflineAccountKey(
        serverId = serverId,
        userId = userId,
    )

    private fun MediaItem.resumePosition(): Duration = userData?.playbackPosition ?: Duration.ZERO

    private companion object {
        /** Emby's page sizes, so both kinds of account look the same. */
        const val CONTINUE_LIMIT = 20
        const val LATEST_LIMIT = 24
        const val FAVORITES_LIMIT = 24
        const val LIBRARY_PAGE = 100
        const val SEARCH_LIMIT = 60
    }
}
