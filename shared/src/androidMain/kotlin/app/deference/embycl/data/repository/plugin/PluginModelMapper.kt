package app.deference.embycl.data.repository.plugin

import app.deference.embycl.data.repository.FixedArtwork
import app.deference.embycl.domain.model.Artwork
import app.deference.embycl.domain.model.ArtworkKind
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.MediaSource
import app.deference.embycl.domain.model.MediaStream
import app.deference.embycl.domain.model.Person
import app.deference.embycl.domain.model.UserData
import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.domain.model.LibraryKind
import app.deference.embycl.domain.model.PersonKind
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.StreamKind
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.plugin.PluginCapability
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embyex.plugin.sdk.client.PluginEvent
import app.deference.embyex.plugin.sdk.model.AccountInfo
import app.deference.embyex.plugin.sdk.model.ArtworkRef
import app.deference.embyex.plugin.sdk.model.HomeSection
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginInfo
import app.deference.embyex.plugin.sdk.model.ServerSummary
import app.deference.embyex.plugin.sdk.model.UserStateKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import app.deference.embyex.plugin.sdk.model.ArtworkKind as SdkArtworkKind
import app.deference.embyex.plugin.sdk.model.ItemKind as SdkItemKind
import app.deference.embyex.plugin.sdk.model.LibraryKind as SdkLibraryKind
import app.deference.embyex.plugin.sdk.model.MediaItem as SdkMediaItem
import app.deference.embyex.plugin.sdk.model.MediaSource as SdkMediaSource
import app.deference.embyex.plugin.sdk.model.MediaStream as SdkMediaStream
import app.deference.embyex.plugin.sdk.model.Person as SdkPerson
import app.deference.embyex.plugin.sdk.model.PersonKind as SdkPersonKind
import app.deference.embyex.plugin.sdk.model.PlaybackEvent as SdkPlaybackEvent
import app.deference.embyex.plugin.sdk.model.PluginCapability as SdkPluginCapability
import app.deference.embyex.plugin.sdk.model.StreamKind as SdkStreamKind
import app.deference.embyex.plugin.sdk.model.UserData as SdkUserData

/**
 * Maps SDK models to EmbyEx's, through [PluginTrustPolicy]. Values EmbyEx
 * can't use are dropped rather than failing the whole result.
 */
internal object PluginModelMapper {
    /** A runtime or position beyond this is treated as invalid. */
    private val MAX_DURATION = 10_000.hours

    fun details(info: PluginInfo): PluginDetails = PluginDetails(
        displayName = PluginTrustPolicy.displayText(value = info.displayName) ?: "",
        versionName = PluginTrustPolicy.displayText(value = info.versionName),
        capabilities = info.capabilities.map { capability(capability = it) }.toSet(),
    )

    /** Null when the plugin answered for another account, or sent ids EmbyEx won't store. */
    fun account(
        info: AccountInfo,
        id: PluginId,
        accountId: String,
    ): PluginAccount? {
        val serverId = PluginTrustPolicy.idOrNull(value = info.serverId)
        val userId = PluginTrustPolicy.idOrNull(value = info.userId)
        if (info.accountId != accountId || serverId == null || userId == null) return null
        return PluginAccount(
            accountId = accountId,
            serverId = serverId,
            userId = userId,
            serverName = PluginTrustPolicy.displayText(value = info.serverName) ?: id.packageName,
            userName = PluginTrustPolicy.displayText(value = info.userName)
                ?: PluginTrustPolicy.displayText(value = userId)
                ?: userId,
            imageAccess = PluginImageAccess(
                headers = PluginTrustPolicy.headers(headers = info.imageHeaders),
                origins = PluginTrustPolicy.imageOrigins(values = info.imageOrigins),
                userImageUrl = PluginTrustPolicy.urlOrNull(value = info.userImageUrl),
            ),
        )
    }

    /** At most [limit] items, even if the plugin sent more. */
    fun page(
        page: ItemPage,
        limit: Int,
    ): PluginItemPage = PluginItemPage(
        items = page.items
            .take(n = limit)
            .mapNotNull { item(item = it) },
        total = page.totalCount?.takeIf { it >= 0 },
    )

    fun libraries(page: ItemPage): List<MediaItem> = page.items
        .take(n = PluginTrustPolicy.MAX_LIBRARIES)
        .mapNotNull { item(item = it) }

    /** Null when the item's id isn't one EmbyEx will store or send back. */
    fun item(item: SdkMediaItem): MediaItem? {
        val id = PluginTrustPolicy.idOrNull(value = item.id) ?: return null
        val isFolder = isFolder(
            kind = item.kind,
            declared = item.isFolder,
        )
        return MediaItem(
            id = id,
            name = PluginTrustPolicy.displayText(
                value = item.name,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ) ?: "Untitled",
            kind = kind(
                kind = item.kind,
                isFolder = isFolder,
            ),
            container = PluginTrustPolicy.displayText(value = item.container),
            libraryKind = libraryKind(kind = item.libraryKind),
            isFolder = isFolder,
            overview = PluginTrustPolicy.text(value = item.overview),
            genres = item.genres
                .take(n = PluginTrustPolicy.MAX_GENRES)
                .mapNotNull { PluginTrustPolicy.displayText(value = it) },
            productionYear = item.productionYear,
            officialRating = PluginTrustPolicy.displayText(value = item.officialRating),
            communityRating = item.communityRating?.takeIf { it in 0f..10f },
            runtime = item.runtime?.let { duration(duration = it) }?.takeIf { it.isPositive() },
            seriesName = PluginTrustPolicy.displayText(
                value = item.seriesName,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ),
            seriesId = PluginTrustPolicy.idOrNull(value = item.seriesId),
            seasonName = PluginTrustPolicy.displayText(
                value = item.seasonName,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ),
            seasonId = PluginTrustPolicy.idOrNull(value = item.seasonId),
            parentId = PluginTrustPolicy.idOrNull(value = item.parentId),
            indexNumber = item.indexNumber?.takeIf { it >= 0 },
            parentIndexNumber = item.parentIndexNumber?.takeIf { it >= 0 },
            premiereDate = item.premiereDate,
            mediaStreams = item.streams
                .take(n = PluginTrustPolicy.MAX_STREAMS)
                .map { stream(stream = it) },
            people = item.people
                .take(n = PluginTrustPolicy.MAX_PEOPLE)
                .mapNotNull { person(person = it) },
            userData = item.userData?.let { userData(userData = it) },
            canDownload = item.canDownload,
            mediaSources = item.sources
                .take(n = PluginTrustPolicy.MAX_SOURCES)
                .mapNotNull { source(source = it) },
            isAvailableOffline = false,
            artwork = artwork(artwork = item.artwork),
        )
    }

    fun serverInfo(summary: ServerSummary): ServerInfo = ServerInfo(
        serverName = PluginTrustPolicy.displayText(value = summary.name),
        version = PluginTrustPolicy.displayText(value = summary.version),
        operatingSystem = PluginTrustPolicy.displayText(value = summary.operatingSystem),
        packageName = PluginTrustPolicy.displayText(value = summary.productName),
        localAddresses = listOfNotNull(
            PluginTrustPolicy.displayText(
                value = summary.localAddress,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ),
        ),
        remoteAddresses = listOfNotNull(
            PluginTrustPolicy.displayText(
                value = summary.remoteAddress,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ),
        ),
    )

    fun section(section: PluginSection): HomeSection = when (section) {
        PluginSection.ContinueWatching -> HomeSection.ContinueWatching
        is PluginSection.LatestIn -> HomeSection.LatestInLibrary(libraryId = section.libraryId)
        PluginSection.Favorites -> HomeSection.Favorites
    }

    fun userState(state: PluginUserState): UserStateKind = when (state) {
        PluginUserState.FAVORITE -> UserStateKind.FAVORITE
        PluginUserState.PLAYED -> UserStateKind.PLAYED
        PluginUserState.HIDDEN_FROM_RESUME -> UserStateKind.HIDDEN_FROM_RESUME
    }

    /** Null when the stream address is past EmbyEx's limits. Headers past the limits are dropped. */
    fun playback(info: PlaybackInfo): PluginPlayback? {
        val url = PluginTrustPolicy.urlOrNull(value = info.stream.url) ?: return null
        return PluginPlayback(
            url = url,
            headers = PluginTrustPolicy.headers(headers = info.stream.headers),
            playSessionId = PluginTrustPolicy.idOrNull(value = info.playSessionId),
            mediaSourceId = PluginTrustPolicy.idOrNull(value = info.mediaSourceId),
        )
    }

    /** The event when it is about [accountId]; events about the plugin's other accounts are dropped. */
    fun accountEvent(
        event: PluginEvent,
        accountId: String,
    ): PluginAccountEvent? = when (event) {
        is PluginEvent.Changed -> PluginAccountEvent.CHANGED.takeIf { event.accountId == accountId }
        is PluginEvent.AccountInvalid -> PluginAccountEvent.ACCOUNT_INVALID.takeIf { event.accountId == accountId }
    }

    fun playbackEvent(event: PlaybackEvent): SdkPlaybackEvent = when (event) {
        PlaybackEvent.Started -> SdkPlaybackEvent.STARTED
        PlaybackEvent.Progress -> SdkPlaybackEvent.PROGRESS
        PlaybackEvent.Stopped -> SdkPlaybackEvent.STOPPED
    }

    private fun capability(capability: SdkPluginCapability): PluginCapability = when (capability) {
        SdkPluginCapability.SEARCH -> PluginCapability.SEARCH
        SdkPluginCapability.FAVORITES -> PluginCapability.FAVORITES
        SdkPluginCapability.PLAYED_STATE -> PluginCapability.PLAYED_STATE
        SdkPluginCapability.HIDE_FROM_RESUME -> PluginCapability.HIDE_FROM_RESUME
        SdkPluginCapability.PROGRESS -> PluginCapability.PROGRESS
        SdkPluginCapability.DOWNLOADS -> PluginCapability.DOWNLOADS
        SdkPluginCapability.USER_DATA_SYNC -> PluginCapability.USER_DATA_SYNC
        SdkPluginCapability.HOME_LAYOUT_SYNC -> PluginCapability.HOME_LAYOUT_SYNC
        SdkPluginCapability.SERVER_INFO -> PluginCapability.SERVER_INFO
    }

    private fun isFolder(
        kind: SdkItemKind,
        declared: Boolean,
    ): Boolean = when (kind) {
        SdkItemKind.SERIES,
        SdkItemKind.SEASON,
        SdkItemKind.LIBRARY,
        SdkItemKind.FOLDER,
        SdkItemKind.COLLECTION,
        -> true
        SdkItemKind.MOVIE,
        SdkItemKind.EPISODE,
        SdkItemKind.VIDEO,
        -> false
        SdkItemKind.UNKNOWN -> declared
    }

    /** An item of unknown kind is a folder or a video, as it declares. */
    private fun kind(
        kind: SdkItemKind,
        isFolder: Boolean,
    ): ItemKind = when (kind) {
        SdkItemKind.MOVIE -> ItemKind.MOVIE
        SdkItemKind.SERIES -> ItemKind.SERIES
        SdkItemKind.SEASON -> ItemKind.SEASON
        SdkItemKind.EPISODE -> ItemKind.EPISODE
        SdkItemKind.LIBRARY -> ItemKind.LIBRARY
        SdkItemKind.FOLDER -> ItemKind.FOLDER
        SdkItemKind.VIDEO -> ItemKind.VIDEO
        SdkItemKind.COLLECTION -> ItemKind.COLLECTION
        SdkItemKind.UNKNOWN -> if (isFolder) ItemKind.FOLDER else ItemKind.VIDEO
    }

    private fun libraryKind(kind: SdkLibraryKind): LibraryKind? = when (kind) {
        SdkLibraryKind.MOVIES -> LibraryKind.MOVIES
        SdkLibraryKind.TV_SHOWS -> LibraryKind.TV_SHOWS
        SdkLibraryKind.HOME_VIDEOS -> LibraryKind.HOME_VIDEOS
        SdkLibraryKind.COLLECTIONS -> LibraryKind.COLLECTIONS
        SdkLibraryKind.MUSIC_VIDEOS -> LibraryKind.MUSIC_VIDEOS
        SdkLibraryKind.MIXED -> LibraryKind.MIXED
        SdkLibraryKind.UNKNOWN -> null
    }

    /** The first image of each kind. Plugin images can't be resized, so every width gets the same address. */
    private fun artwork(artwork: List<ArtworkRef>): Map<ArtworkKind, Artwork> = artwork
        .mapNotNull { ref ->
            val url = PluginTrustPolicy.urlOrNull(value = ref.url) ?: return@mapNotNull null
            artworkKind(kind = ref.kind) to FixedArtwork(address = url)
        }
        .distinctBy { it.first }
        .toMap()

    private fun artworkKind(kind: SdkArtworkKind): ArtworkKind = when (kind) {
        SdkArtworkKind.PRIMARY -> ArtworkKind.PRIMARY
        SdkArtworkKind.BACKDROP -> ArtworkKind.BACKDROP
        SdkArtworkKind.LOGO -> ArtworkKind.LOGO
        SdkArtworkKind.THUMB -> ArtworkKind.THUMB
    }

    private fun userData(userData: SdkUserData): UserData = UserData(
        playbackPosition = userData.position?.let { duration(duration = it) } ?: Duration.ZERO,
        played = userData.played,
        isFavorite = userData.favorite,
        playCount = userData.playCount?.takeIf { it >= 0 },
        lastPlayedDate = userData.lastPlayedAt,
    )

    private fun stream(stream: SdkMediaStream): MediaStream = MediaStream(
        kind = streamKind(kind = stream.kind),
        displayTitle = PluginTrustPolicy.displayText(value = stream.title),
        displayLanguage = PluginTrustPolicy.displayText(value = stream.displayLanguage),
        language = PluginTrustPolicy.displayText(value = stream.language),
        codec = PluginTrustPolicy.displayText(value = stream.codec ?: stream.format),
        height = stream.height?.takeIf { it > 0 },
        width = stream.width?.takeIf { it > 0 },
        index = stream.index?.takeIf { it >= 0 },
        isDefault = stream.isDefault,
        isExternal = stream.isExternal,
        isTextSubtitleStream = stream.isText,
        isForced = stream.isForced,
    )

    private fun streamKind(kind: SdkStreamKind): StreamKind = when (kind) {
        SdkStreamKind.VIDEO -> StreamKind.VIDEO
        SdkStreamKind.AUDIO -> StreamKind.AUDIO
        SdkStreamKind.SUBTITLE -> StreamKind.SUBTITLE
        SdkStreamKind.UNKNOWN -> StreamKind.UNKNOWN
    }

    private fun source(source: SdkMediaSource): MediaSource? {
        val id = PluginTrustPolicy.idOrNull(value = source.id) ?: return null
        return MediaSource(
            id = id,
            name = PluginTrustPolicy.displayText(
                value = source.name,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ),
            container = PluginTrustPolicy.displayText(value = source.container),
            size = source.sizeBytes?.takeIf { it > 0 },
            runtime = source.runtime?.let { duration(duration = it) }?.takeIf { it.isPositive() },
            mediaStreams = source.streams
                .take(n = PluginTrustPolicy.MAX_STREAMS)
                .map { stream(stream = it) },
        )
    }

    /** People without a usable name are dropped; a bad id or image only loses that value. */
    private fun person(person: SdkPerson): Person? {
        val name = PluginTrustPolicy.displayText(value = person.name) ?: return null
        return Person(
            name = name,
            role = PluginTrustPolicy.displayText(value = person.role),
            kind = personKind(kind = person.kind),
            id = PluginTrustPolicy.idOrNull(value = person.id),
            artwork = PluginTrustPolicy.urlOrNull(value = person.imageUrl)?.let { FixedArtwork(address = it) },
        )
    }

    private fun personKind(kind: SdkPersonKind): PersonKind = when (kind) {
        SdkPersonKind.ACTOR -> PersonKind.ACTOR
        SdkPersonKind.DIRECTOR -> PersonKind.DIRECTOR
        SdkPersonKind.WRITER -> PersonKind.WRITER
        SdkPersonKind.PRODUCER -> PersonKind.PRODUCER
        SdkPersonKind.GUEST_STAR -> PersonKind.GUEST_STAR
        SdkPersonKind.OTHER -> PersonKind.OTHER
    }

    /** Null for negative or implausibly long durations. */
    private fun duration(duration: Duration): Duration? = duration.takeIf { !it.isNegative() && it <= MAX_DURATION }
}
