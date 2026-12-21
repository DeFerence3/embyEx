package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.EmbyMediaSource
import app.deference.embycl.domain.model.EmbyMediaStream
import app.deference.embycl.domain.model.EmbyPerson
import app.deference.embycl.domain.model.EmbyUserData
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.plugin.PluginCapability
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embyex.plugin.sdk.model.AccountInfo
import app.deference.embyex.plugin.sdk.model.ArtworkKind
import app.deference.embyex.plugin.sdk.model.ArtworkRef
import app.deference.embyex.plugin.sdk.model.HomeSection
import app.deference.embyex.plugin.sdk.model.ItemKind
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.LibraryKind
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.MediaSource
import app.deference.embyex.plugin.sdk.model.MediaStream
import app.deference.embyex.plugin.sdk.model.Person
import app.deference.embyex.plugin.sdk.model.PersonKind
import app.deference.embyex.plugin.sdk.model.PluginInfo
import app.deference.embyex.plugin.sdk.model.ServerSummary
import app.deference.embyex.plugin.sdk.model.StreamKind
import app.deference.embyex.plugin.sdk.model.UserData
import app.deference.embyex.plugin.sdk.model.UserStateKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import app.deference.embyex.plugin.sdk.model.PluginCapability as SdkPluginCapability

/**
 * Maps SDK models to EmbyEx's, through [PluginTrustPolicy]. The UI relies on
 * Emby's type strings, so plugin kinds map onto them here and nowhere else.
 * Values EmbyEx can't use are dropped rather than failing the whole result.
 */
internal object PluginModelMapper {
    /** A runtime or position beyond this is treated as invalid. */
    private val MAX_DURATION = 10_000.hours

    /** Emby counts time in ticks of 100 ns. */
    private const val TICKS_PER_MICROSECOND = 10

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

    fun libraries(page: ItemPage): List<EmbyItem> = page.items
        .take(n = PluginTrustPolicy.MAX_LIBRARIES)
        .mapNotNull { item(item = it) }

    /** Null when the item's id isn't one EmbyEx will store or send back. */
    fun item(item: MediaItem): EmbyItem? {
        val id = PluginTrustPolicy.idOrNull(value = item.id) ?: return null
        val isFolder = isFolder(
            kind = item.kind,
            declared = item.isFolder,
        )
        return EmbyItem(
            id = id,
            name = PluginTrustPolicy.displayText(
                value = item.name,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ) ?: "Untitled",
            type = type(
                kind = item.kind,
                isFolder = isFolder,
            ),
            mediaType = if (isFolder) null else "Video",
            container = PluginTrustPolicy.displayText(value = item.container),
            collectionType = collectionType(kind = item.libraryKind),
            isFolder = isFolder,
            overview = PluginTrustPolicy.text(value = item.overview),
            genres = item.genres
                .take(n = PluginTrustPolicy.MAX_GENRES)
                .mapNotNull { PluginTrustPolicy.displayText(value = it) },
            productionYear = item.productionYear,
            officialRating = PluginTrustPolicy.displayText(value = item.officialRating),
            communityRating = item.communityRating?.takeIf { it in 0f..10f },
            runTimeTicks = item.runtime?.let { ticks(duration = it) }?.takeIf { it > 0 },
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
            useServerArtwork = false,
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
        kind: ItemKind,
        declared: Boolean,
    ): Boolean = when (kind) {
        ItemKind.SERIES,
        ItemKind.SEASON,
        ItemKind.LIBRARY,
        ItemKind.FOLDER,
        ItemKind.COLLECTION,
        -> true
        ItemKind.MOVIE,
        ItemKind.EPISODE,
        ItemKind.VIDEO,
        -> false
        ItemKind.UNKNOWN -> declared
    }

    /** Emby's type names, which the UI checks for. */
    private fun type(
        kind: ItemKind,
        isFolder: Boolean,
    ): String = when (kind) {
        ItemKind.MOVIE -> "Movie"
        ItemKind.SERIES -> "Series"
        ItemKind.SEASON -> "Season"
        ItemKind.EPISODE -> "Episode"
        ItemKind.LIBRARY -> "CollectionFolder"
        ItemKind.FOLDER -> "Folder"
        ItemKind.VIDEO -> "Video"
        ItemKind.COLLECTION -> "BoxSet"
        ItemKind.UNKNOWN -> if (isFolder) "Folder" else "Video"
    }

    /** Emby's collection types; mixed and unknown libraries have none, as on Emby. */
    private fun collectionType(kind: LibraryKind): String? = when (kind) {
        LibraryKind.MOVIES -> "movies"
        LibraryKind.TV_SHOWS -> "tvshows"
        LibraryKind.HOME_VIDEOS -> "homevideos"
        LibraryKind.COLLECTIONS -> "boxsets"
        LibraryKind.MUSIC_VIDEOS -> "musicvideos"
        LibraryKind.MIXED,
        LibraryKind.UNKNOWN,
        -> null
    }

    /** The first image of each kind, keyed by Emby's image type names. */
    private fun artwork(artwork: List<ArtworkRef>): Map<String, String> = artwork
        .mapNotNull { ref ->
            val url = PluginTrustPolicy.urlOrNull(value = ref.url) ?: return@mapNotNull null
            imageType(kind = ref.kind) to url
        }
        .distinctBy { it.first }
        .toMap()

    private fun imageType(kind: ArtworkKind): String = when (kind) {
        ArtworkKind.PRIMARY -> "Primary"
        ArtworkKind.BACKDROP -> "Backdrop"
        ArtworkKind.LOGO -> "Logo"
        ArtworkKind.THUMB -> "Thumb"
    }

    private fun userData(userData: UserData): EmbyUserData = EmbyUserData(
        playbackPositionTicks = userData.position?.let { ticks(duration = it) } ?: 0,
        played = userData.played,
        isFavorite = userData.favorite,
        playCount = userData.playCount?.takeIf { it >= 0 },
        lastPlayedDate = userData.lastPlayedAt,
    )

    private fun stream(stream: MediaStream): EmbyMediaStream = EmbyMediaStream(
        type = streamType(kind = stream.kind),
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

    private fun streamType(kind: StreamKind): String? = when (kind) {
        StreamKind.VIDEO -> "Video"
        StreamKind.AUDIO -> "Audio"
        StreamKind.SUBTITLE -> "Subtitle"
        StreamKind.UNKNOWN -> null
    }

    private fun source(source: MediaSource): EmbyMediaSource? {
        val id = PluginTrustPolicy.idOrNull(value = source.id) ?: return null
        return EmbyMediaSource(
            id = id,
            name = PluginTrustPolicy.displayText(
                value = source.name,
                maxLength = PluginTrustPolicy.MAX_TITLE_LENGTH,
            ),
            container = PluginTrustPolicy.displayText(value = source.container),
            size = source.sizeBytes?.takeIf { it > 0 },
            runTimeTicks = source.runtime?.let { ticks(duration = it) }?.takeIf { it > 0 },
            mediaStreams = source.streams
                .take(n = PluginTrustPolicy.MAX_STREAMS)
                .map { stream(stream = it) },
        )
    }

    /** People without a usable name are dropped; a bad id or image only loses that value. */
    private fun person(person: Person): EmbyPerson? {
        val name = PluginTrustPolicy.displayText(value = person.name) ?: return null
        return EmbyPerson(
            name = name,
            role = PluginTrustPolicy.displayText(value = person.role),
            type = personType(kind = person.kind),
            id = PluginTrustPolicy.idOrNull(value = person.id),
            artworkUrl = PluginTrustPolicy.urlOrNull(value = person.imageUrl),
        )
    }

    private fun personType(kind: PersonKind): String? = when (kind) {
        PersonKind.ACTOR -> "Actor"
        PersonKind.DIRECTOR -> "Director"
        PersonKind.WRITER -> "Writer"
        PersonKind.PRODUCER -> "Producer"
        PersonKind.GUEST_STAR -> "GuestStar"
        PersonKind.OTHER -> null
    }

    /** Null for negative or implausibly long durations. */
    private fun ticks(duration: Duration): Long? = duration
        .takeIf { !it.isNegative() && it <= MAX_DURATION }
        ?.inWholeMicroseconds
        ?.times(other = TICKS_PER_MICROSECOND)
}
