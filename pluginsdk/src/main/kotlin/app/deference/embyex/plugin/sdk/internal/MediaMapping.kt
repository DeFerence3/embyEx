package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.model.ArtworkRefParcel
import app.deference.embyex.plugin.model.ItemPageParcel
import app.deference.embyex.plugin.model.MediaItemParcel
import app.deference.embyex.plugin.model.MediaSourceParcel
import app.deference.embyex.plugin.model.MediaStreamParcel
import app.deference.embyex.plugin.model.PersonParcel
import app.deference.embyex.plugin.model.UserDataParcel
import app.deference.embyex.plugin.sdk.model.ArtworkRef
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.MediaSource
import app.deference.embyex.plugin.sdk.model.MediaStream
import app.deference.embyex.plugin.sdk.model.Person
import app.deference.embyex.plugin.sdk.model.UserData

// Parcel to model: list entries that break the contract are dropped; the rest are kept.

internal fun ArtworkRef.toParcel(): ArtworkRefParcel = ArtworkRefParcel().also { parcel ->
    parcel.kind = kind.toParcel()
    parcel.url = url
}

internal fun ArtworkRefParcel.toModelOrNull(): ArtworkRef? = ArtworkRef(
    kind = kind.toArtworkKind() ?: return null,
    url = url.httpUrlOrNull() ?: return null,
)

internal fun UserData.toParcel(): UserDataParcel = UserDataParcel().also { parcel ->
    parcel.positionMs = position.toMillisOr(absent = 0)
    parcel.played = played
    parcel.favorite = favorite
    parcel.playCount = playCount ?: -1
    parcel.lastPlayedAtMs = lastPlayedAt.toEpochMillisOr(unknown = 0)
}

internal fun UserDataParcel.toModel(): UserData = UserData(
    position = positionMs.positiveMillisOrNull(),
    played = played,
    favorite = favorite,
    playCount = playCount.takeIf { it >= 0 },
    lastPlayedAt = lastPlayedAtMs.epochMillisOrNull(unknown = 0),
)

internal fun MediaStream.toParcel(): MediaStreamParcel = MediaStreamParcel().also { parcel ->
    parcel.kind = kind.toParcel()
    parcel.index = index ?: -1
    parcel.codec = codec
    parcel.language = language
    parcel.displayLanguage = displayLanguage
    parcel.title = title
    parcel.width = width ?: 0
    parcel.height = height ?: 0
    parcel.isDefault = isDefault
    parcel.isForced = isForced
    parcel.isExternal = isExternal
    parcel.isText = isText
    parcel.format = format
}

internal fun MediaStreamParcel.toModel(): MediaStream = MediaStream(
    kind = kind.toStreamKind(),
    index = index.takeIf { it >= 0 },
    codec = codec.singleLineOrNull(),
    language = language.singleLineOrNull(),
    displayLanguage = displayLanguage.singleLineOrNull(),
    title = title.singleLineOrNull(),
    width = width.takeIf { it > 0 },
    height = height.takeIf { it > 0 },
    isDefault = isDefault,
    isForced = isForced,
    isExternal = isExternal,
    isText = isText,
    format = format.singleLineOrNull(),
)

internal fun List<MediaStream>.toStreamParcels(): Array<MediaStreamParcel> = map { it.toParcel() }.toTypedArray()

internal fun Array<out MediaStreamParcel?>?.toStreams(): List<MediaStream> = this?.mapNotNull { it?.toModel() }.orEmpty()

internal fun MediaSource.toParcel(): MediaSourceParcel = MediaSourceParcel().also { parcel ->
    parcel.id = id
    parcel.name = name
    parcel.container = container
    parcel.sizeBytes = sizeBytes ?: -1
    parcel.runtimeMs = runtime.toMillisOr(absent = -1)
    parcel.streams = streams.toStreamParcels()
}

internal fun MediaSourceParcel.toModelOrNull(): MediaSource? = MediaSource(
    id = id.singleLineOrNull() ?: return null,
    name = name.singleLineOrNull(),
    container = container.singleLineOrNull(),
    sizeBytes = sizeBytes.takeIf { it >= 0 },
    runtime = runtimeMs.positiveMillisOrNull(),
    streams = streams.toStreams(),
)

internal fun Person.toParcel(): PersonParcel = PersonParcel().also { parcel ->
    parcel.id = id
    parcel.name = name
    parcel.role = role
    parcel.kind = kind.toParcel()
    parcel.imageUrl = imageUrl
}

internal fun PersonParcel.toModelOrNull(): Person? = Person(
    id = id.singleLineOrNull() ?: return null,
    name = name.singleLineOrNull() ?: return null,
    kind = kind.toPersonKind(),
    role = role.singleLineOrNull(),
    imageUrl = imageUrl.httpUrlOrNull(),
)

internal fun MediaItem.toParcel(): MediaItemParcel = MediaItemParcel().also { parcel ->
    parcel.id = id
    parcel.kind = kind.toParcel()
    parcel.name = name
    parcel.libraryKind = libraryKind.toParcel()
    parcel.isFolder = isFolder
    parcel.overview = overview
    parcel.genres = genres.toTypedArray()
    parcel.productionYear = productionYear ?: 0
    parcel.officialRating = officialRating
    parcel.communityRating = communityRating ?: -1.0f
    parcel.runtimeMs = runtime.toMillisOr(absent = -1)
    parcel.premiereDateMs = premiereDate.toEpochMillisOr(unknown = MediaItemParcel.UNKNOWN_DATE_MS)
    parcel.parentId = parentId
    parcel.seriesId = seriesId
    parcel.seriesName = seriesName
    parcel.seasonId = seasonId
    parcel.seasonName = seasonName
    parcel.indexNumber = indexNumber ?: -1
    parcel.parentIndexNumber = parentIndexNumber ?: -1
    parcel.container = container
    parcel.artwork = artwork.map { it.toParcel() }.toTypedArray()
    parcel.userData = userData?.toParcel()
    parcel.streams = streams.toStreamParcels()
    parcel.sources = sources.map { it.toParcel() }.toTypedArray()
    parcel.people = people.map { it.toParcel() }.toTypedArray()
    parcel.canDownload = canDownload
}

/** null when the item has no usable id or name. */
internal fun MediaItemParcel.toModelOrNull(): MediaItem? = MediaItem(
    id = id.singleLineOrNull() ?: return null,
    kind = kind.toItemKind(),
    name = name.singleLineOrNull() ?: return null,
    libraryKind = libraryKind.toLibraryKind(),
    isFolder = isFolder,
    overview = overview.textOrNull(),
    genres = genres?.mapNotNull { it.singleLineOrNull() }.orEmpty(),
    productionYear = productionYear.takeIf { it > 0 },
    officialRating = officialRating.singleLineOrNull(),
    communityRating = communityRating.takeIf { it in 0f..10f },
    runtime = runtimeMs.positiveMillisOrNull(),
    premiereDate = premiereDateMs.epochMillisOrNull(unknown = MediaItemParcel.UNKNOWN_DATE_MS),
    parentId = parentId.singleLineOrNull(),
    seriesId = seriesId.singleLineOrNull(),
    seriesName = seriesName.singleLineOrNull(),
    seasonId = seasonId.singleLineOrNull(),
    seasonName = seasonName.singleLineOrNull(),
    indexNumber = indexNumber.takeIf { it >= 0 },
    parentIndexNumber = parentIndexNumber.takeIf { it >= 0 },
    container = container.singleLineOrNull(),
    artwork = artwork?.mapNotNull { it?.toModelOrNull() }.orEmpty(),
    userData = userData?.toModel(),
    streams = streams.toStreams(),
    sources = sources?.mapNotNull { it?.toModelOrNull() }.orEmpty(),
    people = people?.mapNotNull { it?.toModelOrNull() }.orEmpty(),
    canDownload = canDownload,
)

internal fun ItemPage.toParcel(): ItemPageParcel = ItemPageParcel().also { parcel ->
    parcel.items = items.map { it.toParcel() }.toTypedArray()
    parcel.totalCount = totalCount ?: -1
}

internal fun ItemPageParcel.toModel(): ItemPage = ItemPage(
    items = items?.mapNotNull { it?.toModelOrNull() }.orEmpty(),
    totalCount = totalCount.takeIf { it >= 0 },
)
