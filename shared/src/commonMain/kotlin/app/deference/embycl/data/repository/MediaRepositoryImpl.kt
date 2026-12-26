package app.deference.embycl.data.repository

import app.deference.embycl.core.session.Session
import app.deference.embycl.data.local.database.OfflineStorage
import app.deference.embycl.data.repository.download.OfflinePlaybackCoordinator
import app.deference.embycl.domain.model.ArtworkKind
import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.domain.model.LibraryKind
import app.deference.embycl.domain.model.MediaHome
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.MediaItemsResult
import app.deference.embycl.domain.model.PlaybackRequest
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.UserData
import app.deference.embycl.domain.model.download.LocalPlaybackOutcome
import app.deference.embycl.domain.model.download.StoredDownload
import app.deference.embycl.domain.model.download.mediaKey
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
import app.deference.embycl.domain.repository.MediaRepository
import app.deference.embycl.domain.repository.OfflineRepository
import app.deference.embycl.domain.repository.OfflineStorageException
import app.deference.embycl.domain.repository.OfflineStorageFailure
import io.ktor.http.encodeURLPath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.koin.core.annotation.Single
import kotlin.time.Duration

/** The catalogue boundary: screens consume the same models regardless of their source. [remote] picks Emby or the account's plugin. */
@OptIn(ExperimentalCoroutinesApi::class)
@Single(binds = [MediaRepository::class])
internal class MediaRepositoryImpl(
    private val remote: CatalogRouter,
    private val offline: OfflineRepository,
    private val storage: OfflineStorage,
    private val playback: OfflinePlaybackCoordinator,
) : MediaRepository by remote {
    private val accounts = combine(Session.browseLocalFiles, Session.offlineAccount, offline.observeAccounts()) { local, selected, saved ->
        if (local) saved else listOfNotNull(selected)
    }.distinctUntilChanged()

    override val changes: Flow<Unit> = merge(remote.changes, combine(
        accounts.flatMapLatest { selected ->
            if (selected.isEmpty()) flowOf(Unit) else combine(selected.map { account ->
                offline.observeDownloads(account.key).map { rows -> rows.filter { it.isLocallyAvailable } }.distinctUntilChanged().flatMapLatest { rows ->
                    if (rows.isEmpty()) flowOf(Unit) else combine(rows.map { row ->
                        combine(offline.observePlayback(row.task.key.mediaKey()), offline.observeAssets(row.task.key)) { _, _ -> Unit }
                    }) { Unit }
                }
            }) { Unit }
        }, Session.browseLocalFiles, Session.accountConnection, Session.isConnected,
    ) { _, _, _, _ -> })

    private suspend fun rows(): List<StoredDownload> = accounts.first().flatMap { account ->
        offline.observeDownloads(account.key).first()
    }.filter { it.isLocallyAvailable }.sortedByDescending { it.createdAt }

    private fun itemId(row: StoredDownload): String = if (Session.browseLocalFiles.value) "local-media:${row.id}" else row.task.key.itemId
    private fun folderId(row: StoredDownload, id: String): String {
        if (!Session.browseLocalFiles.value) return id
        val key = row.task.key
        return "local-folder:${key.serverId.length}:${key.serverId}${key.userId.length}:${key.userId}$id"
    }

    private suspend fun available(row: StoredDownload): Boolean = try {
        storage.localMedia(row.task.key) != null
    } catch (e: CancellationException) { throw e }
    catch (e: OfflineStorageException) {
        // An active player owns the file lease; it is still a valid local copy.
        e.reason == OfflineStorageFailure.BUSY && playback.request.value?.downloadId == row.id
    }

    private suspend fun decorate(item: MediaItem, row: StoredDownload?, local: Boolean): MediaItem {
        if (row == null || !available(row)) return item.withServerArtwork(local = local).copy(isAvailableOffline = false)
        val images = buildMap {
            for ((asset, kind) in listOf("poster" to ArtworkKind.PRIMARY, "backdrop" to ArtworkKind.BACKDROP, "logo" to ArtworkKind.LOGO)) {
                val file = try { storage.localAsset(row.task.key, asset) } catch (e: CancellationException) { throw e } catch (_: OfflineStorageException) { null }
                file?.let { put(kind, FixedArtwork(address = "file://" + (if (it.absolutePath.startsWith("/")) "" else "/") + it.absolutePath.replace('\\', '/').encodeURLPath())) }
            }
        }
        val progress = offline.observePlayback(row.task.key.mediaKey()).first()
        val userData = if (progress != null && (local || progress.revision > progress.acknowledgedRevision))
            (item.userData ?: UserData()).copy(playbackPosition = progress.position, played = progress.played)
        else item.userData
        val shown = item.withServerArtwork(local = local)
        return shown.copy(isAvailableOffline = true, artwork = shown.artwork + images, userData = userData,
            mediaStreams = if (local) row.source.streams else item.mediaStreams)
    }

    /** Browsing saved files offline shows saved images only, as the server can't be reached. */
    private fun MediaItem.withServerArtwork(local: Boolean): MediaItem = if (local) {
        copy(artwork = emptyMap(), people = people.map { it.copy(artwork = null) })
    } else {
        this
    }

    private suspend fun mark(items: List<MediaItem>): List<MediaItem> {
        val saved = rows().groupBy { it.task.key.itemId }
        return items.map { item -> decorate(item, saved[item.id]?.firstOrNull { available(it) }, false) }
    }

    private suspend fun catalogue(): List<MediaItem> = rows().filter { available(it) }
        .distinctBy { it.task.key.mediaKey() }.map { row ->
            val item = row.media.item
            decorate(item.copy(id = itemId(row),
                parentId = item.parentId?.let { folderId(row, it) },
                seriesId = item.seriesId?.let { folderId(row, it) },
                seasonId = item.seasonId?.let { folderId(row, it) }), row, true)
        }

    private fun libraries(items: List<MediaItem>): List<MediaItem> = listOf(
        Triple("local-library:movies", "Movies", LibraryKind.MOVIES),
        Triple("local-library:tv", "TV shows", LibraryKind.TV_SHOWS),
        Triple("local-library:videos", "Videos", LibraryKind.HOME_VIDEOS),
    ).filter { (id, _, _) -> items.any { libraryId(it) == id } }
        .map { (id, name, collection) -> MediaItem(id, name, kind = ItemKind.LIBRARY, isFolder = true, libraryKind = collection) }

    private fun libraryId(item: MediaItem) = when (item.kind) {
        ItemKind.MOVIE -> "local-library:movies"
        ItemKind.EPISODE -> "local-library:tv"
        ItemKind.SERIES,
        ItemKind.SEASON,
        ItemKind.VIDEO,
        ItemKind.COLLECTION,
        ItemKind.LIBRARY,
        ItemKind.FOLDER,
        ItemKind.UNKNOWN,
        -> "local-library:videos"
    }

    private fun children(parentId: String, items: List<MediaItem>): List<MediaItem> {
        val matches = items.filter { libraryId(it) == parentId || it.parentId == parentId || it.seriesId == parentId || it.seasonId == parentId }
        return matches.map { item ->
            when {
                parentId == "local-library:tv" && item.seriesId != null -> item.copy(id = item.seriesId, name = item.seriesName ?: "TV show", kind = ItemKind.SERIES, isFolder = true)
                parentId == item.seriesId && item.seasonId != null -> item.copy(id = item.seasonId, name = item.seasonName ?: "Season ${item.parentIndexNumber ?: 1}", kind = ItemKind.SEASON, isFolder = true)
                else -> item
            }
        }.distinctBy { it.id }.sortedWith(compareBy<MediaItem> { it.parentIndexNumber ?: 0 }.thenBy { it.indexNumber ?: 0 }.thenBy { it.name.lowercase() })
    }

    private suspend fun <T> read(local: suspend () -> T, server: suspend () -> T): T {
        if (Session.browseLocalFiles.value || Session.accountConnection.value == null || !Session.isConnected.value) return local()
        val account = Session.offlineAccount.value?.key
        return try {
            val result = server()
            currentCoroutineContext().ensureActive()
            check(account == Session.offlineAccount.value?.key) { "Account changed" }
            result
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (account != Session.offlineAccount.value?.key) throw e
            if (rows().isEmpty()) throw e
            local()
        }
    }

    override suspend fun home(layout: HomeLayoutPrefs): MediaHome = read(local = {
        val items = catalogue()
        MediaHome(
            libraries = libraries(items),
            sections = mapOf(
                HomeSectionId.ContinueWatching to localSection(items = items.inProgress()),
                HomeSectionId.Downloaded to localSection(items = items),
            ),
        )
    }) {
        val home = remote.home(layout = layout)
        val sections = home.sections.mapValues { (_, result) -> result.marked() }
        val downloaded = if (HomeSectionId.Downloaded in layout.resolvedFor(libraries = home.libraries).visibleSections) {
            mapOf(HomeSectionId.Downloaded to localSection(items = catalogue()))
        } else {
            emptyMap()
        }
        home.copy(sections = sections + downloaded)
    }

    override suspend fun homeSection(id: HomeSectionId, startIndex: Int): HomeSectionResult {
        suspend fun local(): HomeSectionResult {
            val items = catalogue()
            return when (id) {
                HomeSectionId.ContinueWatching -> localSection(items = items.inProgress())
                HomeSectionId.Downloaded -> localSection(items = items)
                is HomeSectionId.LatestIn,
                HomeSectionId.Favorites,
                -> HomeSectionResult.Failed
            }
        }
        if (id == HomeSectionId.Downloaded) return local()
        return read({ local() }) { remote.homeSection(id = id, startIndex = startIndex).marked() }
    }

    override suspend fun hideFromResume(itemId: String, hide: Boolean) {
        check(!Session.browseLocalFiles.value && Session.accountConnection.value != null && Session.isConnected.value) { "Connect to your server to change Continue watching." }
        remote.hideFromResume(itemId = itemId, hide = hide)
    }

    private fun List<MediaItem>.inProgress(): List<MediaItem> = filter { (it.userData?.playbackPosition ?: Duration.ZERO) > Duration.ZERO && it.userData?.played != true }

    private fun localSection(items: List<MediaItem>): HomeSectionResult = HomeSectionResult.Loaded(
        items = items,
        total = items.size,
    )

    private suspend fun HomeSectionResult.marked(): HomeSectionResult = when (this) {
        is HomeSectionResult.Loaded -> copy(items = mark(items))
        HomeSectionResult.Failed -> this
    }
    override suspend fun libraries(): List<MediaItem> = read({ libraries(catalogue()) }) { remote.libraries() }
    override suspend fun items(parentId: String, startIndex: Int): MediaItemsResult {
        suspend fun local(): MediaItemsResult {
            val items = children(parentId, catalogue())
            return MediaItemsResult(items.drop(startIndex.coerceAtLeast(0)).take(100), items.size)
        }
        if (parentId.startsWith("local-")) return local()
        return read({ local() }) { remote.items(parentId, startIndex).let { it.copy(items = mark(it.items)) } }
    }
    override suspend fun search(term: String): List<MediaItem> {
        if (term.isBlank()) return emptyList()
        return read({ catalogue().filter { it.name.contains(term.trim(), true) || it.seriesName?.contains(term.trim(), true) == true } }) { mark(remote.search(term)) }
    }
    override suspend fun item(id: String): MediaItem {
        suspend fun local() = catalogue().firstOrNull { it.id == id } ?: error("This item is not available on this device.")
        if (id.startsWith("local-media:")) return local()
        return read({ local() }) { mark(listOf(remote.item(id))).single() }
    }
    override suspend fun play(item: MediaItem): PlaybackRequest? {
        val row = rows().firstOrNull { itemId(it) == item.id && available(it) }
        if (row == null) {
            check(!Session.browseLocalFiles.value && Session.accountConnection.value != null && Session.isConnected.value) { "This media is no longer available on this device." }
            return remote.play(item)
        }
        when (playback.play(row.task.key, row.id)) {
            LocalPlaybackOutcome.SAVED, LocalPlaybackOutcome.NO_PROGRESS, LocalPlaybackOutcome.CONFLICT -> Unit
            else -> error("Could not play the saved copy. Check the file and your player settings.")
        }
        return null
    }
    override suspend fun playFromServer(item: MediaItem): PlaybackRequest {
        check(!Session.browseLocalFiles.value && Session.accountConnection.value != null && Session.isConnected.value) { "Connect to your server to play from it." }
        return remote.play(item)
    }
    override suspend fun serverInfo(): ServerDetails {
        check(!Session.browseLocalFiles.value && Session.accountConnection.value != null) { "No server is connected." }
        return remote.serverInfo()
    }
    override fun userImageUrl(): String = if (Session.browseLocalFiles.value || Session.accountConnection.value == null) "" else remote.userImageUrl()
    override suspend fun toggleFavorite(itemId: String, isFavorite: Boolean) {
        check(!Session.browseLocalFiles.value && Session.accountConnection.value != null && Session.isConnected.value) { "Connect to your server to change favorites." }
        remote.toggleFavorite(itemId, isFavorite)
    }
    override suspend fun togglePlayed(itemId: String, isPlayed: Boolean) {
        val row = rows().firstOrNull { itemId(it) == itemId }
        if (row != null) offline.savePlayback(row.task.key.mediaKey(), Duration.ZERO, isPlayed)
        else {
            check(!Session.browseLocalFiles.value && Session.accountConnection.value != null && Session.isConnected.value) { "This item is not available." }
            remote.togglePlayed(itemId, isPlayed)
        }
    }
}
