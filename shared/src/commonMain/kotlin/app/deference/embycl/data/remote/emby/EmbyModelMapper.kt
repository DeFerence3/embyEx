package app.deference.embycl.data.remote.emby

import app.deference.embycl.domain.model.Artwork
import app.deference.embycl.domain.model.ArtworkKind
import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.EmbyItemsResult
import app.deference.embycl.domain.model.EmbyMediaSource
import app.deference.embycl.domain.model.EmbyMediaStream
import app.deference.embycl.domain.model.EmbyPerson
import app.deference.embycl.domain.model.EmbyUserData
import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.domain.model.LibraryKind
import app.deference.embycl.domain.model.PersonKind
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.StreamKind
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/**
 * Maps Emby's network models to EmbyEx's, and back for the item snapshots saved downloads store in Emby's shape.
 * Emby's type strings, ticks and image tags stay here.
 */
internal object EmbyModelMapper {
    /** Emby counts time in ticks of 100 ns. */
    private const val NANOSECONDS_PER_TICK = 100L
    private const val MAX_TICKS = Long.MAX_VALUE / NANOSECONDS_PER_TICK

    private const val PRIMARY = "Primary"
    private const val BACKDROP = "Backdrop"
    private const val LOGO = "Logo"

    fun serverInfo(info: EmbySystemInfo): ServerInfo = ServerInfo(
        serverName = info.serverName,
        version = info.version,
        operatingSystem = info.operatingSystemDisplayName?.takeIf { it.isNotBlank() } ?: info.operatingSystem,
        packageName = info.packageName,
        supportsLibraryMonitor = info.supportsLibraryMonitor,
        localAddresses = addresses(
            list = info.localAddresses,
            single = info.localAddress,
        ),
        remoteAddresses = addresses(
            list = info.remoteAddresses,
            single = info.wanAddress,
        ),
        httpPort = info.httpPort?.takeIf { it > 0 },
    )

    fun page(result: EmbyItemsResultDto): EmbyItemsResult = EmbyItemsResult(
        items = result.items.map { item(item = it) },
        totalRecordCount = result.totalRecordCount,
    )

    fun item(item: EmbyItemDto): EmbyItem = EmbyItem(
        id = item.id,
        name = item.name,
        kind = itemKind(type = item.type),
        container = item.container,
        libraryKind = libraryKind(collectionType = item.collectionType),
        isFolder = item.isFolder,
        overview = item.overview,
        genres = item.genres,
        productionYear = item.productionYear,
        officialRating = item.officialRating,
        communityRating = item.communityRating,
        runtime = item.runTimeTicks?.let { duration(ticks = it) },
        seriesName = item.seriesName,
        seriesId = item.seriesId,
        seasonName = item.seasonName,
        seasonId = item.seasonId,
        parentId = item.parentId,
        indexNumber = item.indexNumber,
        parentIndexNumber = item.parentIndexNumber,
        premiereDate = item.premiereDate,
        mediaStreams = item.mediaStreams.map { stream(stream = it) },
        people = item.people.map { person(person = it) },
        userData = item.userData?.let { userData(userData = it) },
        canDownload = item.canDownload,
        mediaSources = item.mediaSources.map { source(source = it) },
        artwork = artwork(item = item),
    )

    /**
     * The snapshot a saved download stores. It keeps everything [item] holds, with Emby's image tags taken from its
     * [EmbyArtwork]; fields only Emby's own checks use, such as the server id, aren't kept.
     */
    fun itemDto(item: EmbyItem): EmbyItemDto {
        val primary = item.artwork[ArtworkKind.PRIMARY] as? EmbyArtwork
        val backdrop = item.artwork[ArtworkKind.BACKDROP] as? EmbyArtwork
        val logo = item.artwork[ArtworkKind.LOGO] as? EmbyArtwork
        val ownBackdrop = backdrop?.takeIf { it.itemId == item.id }
        val parentBackdrop = backdrop?.takeIf { it.itemId != item.id }
        val ownLogo = logo?.takeIf { it.itemId == item.id }
        val parentLogo = logo?.takeIf { it.itemId != item.id }
        return EmbyItemDto(
            id = item.id,
            name = item.name,
            type = type(kind = item.kind),
            container = item.container,
            collectionType = item.libraryKind?.let { collectionType(kind = it) },
            isFolder = item.isFolder,
            overview = item.overview,
            genres = item.genres,
            productionYear = item.productionYear,
            officialRating = item.officialRating,
            communityRating = item.communityRating,
            runTimeTicks = item.runtime?.let { ticks(duration = it) },
            seriesName = item.seriesName,
            seriesId = item.seriesId,
            seasonName = item.seasonName,
            seasonId = item.seasonId,
            parentId = item.parentId,
            indexNumber = item.indexNumber,
            parentIndexNumber = item.parentIndexNumber,
            imageTags = buildMap {
                primary?.tag?.let { put(PRIMARY, it) }
                ownLogo?.tag?.let { put(LOGO, it) }
            },
            backdropImageTags = listOfNotNull(ownBackdrop?.tag),
            parentBackdropItemId = parentBackdrop?.itemId,
            parentBackdropImageTags = listOfNotNull(parentBackdrop?.tag),
            parentLogoItemId = parentLogo?.itemId,
            parentLogoImageTag = parentLogo?.tag,
            seriesPrimaryImageTag = (item.artwork[ArtworkKind.SERIES_PRIMARY] as? EmbyArtwork)?.tag,
            premiereDate = item.premiereDate,
            mediaStreams = item.mediaStreams.map { streamDto(stream = it) },
            people = item.people.map { personDto(person = it) },
            userData = item.userData?.let { userDataDto(userData = it) },
            canDownload = item.canDownload,
            mediaSources = item.mediaSources.map { sourceDto(source = it) },
        )
    }

    fun userData(userData: EmbyUserDataDto): EmbyUserData = EmbyUserData(
        playbackPosition = duration(ticks = userData.playbackPositionTicks),
        playedPercentage = userData.playedPercentage,
        played = userData.played,
        isFavorite = userData.isFavorite,
        playCount = userData.playCount,
        lastPlayedDate = userData.lastPlayedDate,
    )

    fun userDataDto(userData: EmbyUserData): EmbyUserDataDto = EmbyUserDataDto(
        playbackPositionTicks = ticks(duration = userData.playbackPosition),
        playedPercentage = userData.playedPercentage,
        played = userData.played,
        isFavorite = userData.isFavorite,
        playCount = userData.playCount,
        lastPlayedDate = userData.lastPlayedDate,
    )

    fun stream(stream: EmbyMediaStreamDto): EmbyMediaStream = EmbyMediaStream(
        kind = streamKind(type = stream.type),
        displayTitle = stream.displayTitle,
        displayLanguage = stream.displayLanguage,
        language = stream.language,
        codec = stream.codec,
        height = stream.height,
        width = stream.width,
        index = stream.index,
        isDefault = stream.isDefault,
        isExternal = stream.isExternal,
        isTextSubtitleStream = stream.isTextSubtitleStream,
        isForced = stream.isForced,
    )

    fun streamDto(stream: EmbyMediaStream): EmbyMediaStreamDto = EmbyMediaStreamDto(
        type = streamType(kind = stream.kind),
        displayTitle = stream.displayTitle,
        displayLanguage = stream.displayLanguage,
        language = stream.language,
        codec = stream.codec,
        height = stream.height,
        width = stream.width,
        index = stream.index,
        isDefault = stream.isDefault,
        isExternal = stream.isExternal,
        isTextSubtitleStream = stream.isTextSubtitleStream,
        isForced = stream.isForced,
    )

    fun source(source: EmbyMediaSourceDto): EmbyMediaSource = EmbyMediaSource(
        id = source.id,
        name = source.name,
        container = source.container,
        size = source.size,
        runtime = source.runTimeTicks?.let { duration(ticks = it) },
        mediaStreams = source.mediaStreams.map { stream(stream = it) },
    )

    fun ticks(duration: Duration): Long = duration.inWholeNanoseconds.coerceAtLeast(minimumValue = 0L) / NANOSECONDS_PER_TICK

    /** Negative ticks count as zero. */
    fun duration(ticks: Long): Duration = (ticks.coerceIn(
        minimumValue = 0L,
        maximumValue = MAX_TICKS,
    ) * NANOSECONDS_PER_TICK).nanoseconds

    private fun sourceDto(source: EmbyMediaSource): EmbyMediaSourceDto = EmbyMediaSourceDto(
        id = source.id,
        name = source.name,
        container = source.container,
        size = source.size,
        runTimeTicks = source.runtime?.let { ticks(duration = it) },
        mediaStreams = source.mediaStreams.map { streamDto(stream = it) },
    )

    private fun person(person: EmbyPersonDto): EmbyPerson {
        val id = person.id
        val tag = person.primaryImageTag
        return EmbyPerson(
            name = person.name,
            role = person.role,
            kind = personKind(type = person.type),
            id = id,
            artwork = if (id != null && tag != null) {
                EmbyArtwork(
                    itemId = id,
                    imageType = PRIMARY,
                    tag = tag,
                )
            } else {
                null
            },
        )
    }

    private fun personDto(person: EmbyPerson): EmbyPersonDto = EmbyPersonDto(
        name = person.name,
        role = person.role,
        type = personType(kind = person.kind),
        primaryImageTag = (person.artwork as? EmbyArtwork)?.tag,
        id = person.id,
    )

    /** The images Emby's image endpoint serves for [item], falling back to its parent's backdrop and logo. */
    private fun artwork(item: EmbyItemDto): Map<ArtworkKind, Artwork> = buildMap {
        item.imageTags[PRIMARY]?.let { tag ->
            put(
                ArtworkKind.PRIMARY,
                EmbyArtwork(
                    itemId = item.id,
                    imageType = PRIMARY,
                    tag = tag,
                ),
            )
        }
        val backdrop = when {
            item.backdropImageTags.isNotEmpty() -> EmbyArtwork(
                itemId = item.id,
                imageType = BACKDROP,
                tag = item.backdropImageTags.first(),
            )
            item.parentBackdropImageTags.isNotEmpty() -> item.parentBackdropItemId?.takeIf { it.isNotBlank() }?.let { parent ->
                EmbyArtwork(
                    itemId = parent,
                    imageType = BACKDROP,
                    tag = item.parentBackdropImageTags.first(),
                )
            }
            else -> null
        }
        backdrop?.let { put(ArtworkKind.BACKDROP, it) }
        val logo = item.imageTags[LOGO]?.let { tag ->
            EmbyArtwork(
                itemId = item.id,
                imageType = LOGO,
                tag = tag,
            )
        } ?: item.parentLogoItemId?.takeIf { it.isNotBlank() }?.let { parent ->
            EmbyArtwork(
                itemId = parent,
                imageType = LOGO,
                tag = item.parentLogoImageTag,
            )
        }
        logo?.let { put(ArtworkKind.LOGO, it) }
        val series = item.seriesId?.takeIf { it.isNotBlank() }
        val seriesTag = item.seriesPrimaryImageTag?.takeIf { it.isNotBlank() }
        if (series != null && seriesTag != null) {
            put(
                ArtworkKind.SERIES_PRIMARY,
                EmbyArtwork(
                    itemId = series,
                    imageType = PRIMARY,
                    tag = seriesTag,
                ),
            )
        }
    }

    /** Emby reports addresses both as a list and as a single field. */
    private fun addresses(
        list: List<String>,
        single: String?,
    ): List<String> = (list + listOfNotNull(single))
        .filter { it.isNotBlank() }
        .distinct()

    private fun itemKind(type: String): ItemKind = when (type) {
        "Movie" -> ItemKind.MOVIE
        "Series" -> ItemKind.SERIES
        "Season" -> ItemKind.SEASON
        "Episode" -> ItemKind.EPISODE
        "Video" -> ItemKind.VIDEO
        "BoxSet" -> ItemKind.COLLECTION
        "CollectionFolder", "UserView" -> ItemKind.LIBRARY
        "Folder" -> ItemKind.FOLDER
        else -> ItemKind.UNKNOWN
    }

    private fun type(kind: ItemKind): String = when (kind) {
        ItemKind.MOVIE -> "Movie"
        ItemKind.SERIES -> "Series"
        ItemKind.SEASON -> "Season"
        ItemKind.EPISODE -> "Episode"
        ItemKind.VIDEO -> "Video"
        ItemKind.COLLECTION -> "BoxSet"
        ItemKind.LIBRARY -> "CollectionFolder"
        ItemKind.FOLDER -> "Folder"
        ItemKind.UNKNOWN -> ""
    }

    private fun libraryKind(collectionType: String?): LibraryKind? = when (collectionType) {
        "movies" -> LibraryKind.MOVIES
        "tvshows" -> LibraryKind.TV_SHOWS
        "homevideos" -> LibraryKind.HOME_VIDEOS
        "boxsets" -> LibraryKind.COLLECTIONS
        "musicvideos" -> LibraryKind.MUSIC_VIDEOS
        "mixed" -> LibraryKind.MIXED
        else -> null
    }

    private fun collectionType(kind: LibraryKind): String = when (kind) {
        LibraryKind.MOVIES -> "movies"
        LibraryKind.TV_SHOWS -> "tvshows"
        LibraryKind.HOME_VIDEOS -> "homevideos"
        LibraryKind.COLLECTIONS -> "boxsets"
        LibraryKind.MUSIC_VIDEOS -> "musicvideos"
        LibraryKind.MIXED -> "mixed"
    }

    private fun streamKind(type: String?): StreamKind = when (type) {
        "Video" -> StreamKind.VIDEO
        "Audio" -> StreamKind.AUDIO
        "Subtitle" -> StreamKind.SUBTITLE
        else -> StreamKind.UNKNOWN
    }

    private fun streamType(kind: StreamKind): String? = when (kind) {
        StreamKind.VIDEO -> "Video"
        StreamKind.AUDIO -> "Audio"
        StreamKind.SUBTITLE -> "Subtitle"
        StreamKind.UNKNOWN -> null
    }

    private fun personKind(type: String?): PersonKind = when (type) {
        "Actor" -> PersonKind.ACTOR
        "GuestStar" -> PersonKind.GUEST_STAR
        "Director" -> PersonKind.DIRECTOR
        "Writer" -> PersonKind.WRITER
        "Producer" -> PersonKind.PRODUCER
        else -> PersonKind.OTHER
    }

    private fun personType(kind: PersonKind): String? = when (kind) {
        PersonKind.ACTOR -> "Actor"
        PersonKind.GUEST_STAR -> "GuestStar"
        PersonKind.DIRECTOR -> "Director"
        PersonKind.WRITER -> "Writer"
        PersonKind.PRODUCER -> "Producer"
        PersonKind.OTHER -> null
    }
}
