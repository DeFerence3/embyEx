package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.enums.ArtworkKindParcel
import app.deference.embyex.plugin.enums.ItemKindParcel
import app.deference.embyex.plugin.enums.LibraryKindParcel
import app.deference.embyex.plugin.enums.PersonKindParcel
import app.deference.embyex.plugin.enums.PlaybackEventParcel
import app.deference.embyex.plugin.enums.PluginCapabilityParcel
import app.deference.embyex.plugin.enums.StreamKindParcel
import app.deference.embyex.plugin.enums.UserStateKindParcel
import app.deference.embyex.plugin.sdk.model.ArtworkKind
import app.deference.embyex.plugin.sdk.model.ItemKind
import app.deference.embyex.plugin.sdk.model.LibraryKind
import app.deference.embyex.plugin.sdk.model.PersonKind
import app.deference.embyex.plugin.sdk.model.PlaybackEvent
import app.deference.embyex.plugin.sdk.model.PluginCapability
import app.deference.embyex.plugin.sdk.model.StreamKind
import app.deference.embyex.plugin.sdk.model.UserStateKind

// Wire enums are ints. Values newer than this SDK fall back to a safe value or to null.

internal fun ItemKind.toParcel(): Int = when (this) {
    ItemKind.UNKNOWN -> ItemKindParcel.UNKNOWN
    ItemKind.MOVIE -> ItemKindParcel.MOVIE
    ItemKind.SERIES -> ItemKindParcel.SERIES
    ItemKind.SEASON -> ItemKindParcel.SEASON
    ItemKind.EPISODE -> ItemKindParcel.EPISODE
    ItemKind.LIBRARY -> ItemKindParcel.LIBRARY
    ItemKind.FOLDER -> ItemKindParcel.FOLDER
    ItemKind.VIDEO -> ItemKindParcel.VIDEO
    ItemKind.COLLECTION -> ItemKindParcel.COLLECTION
}

internal fun Int.toItemKind(): ItemKind = when (this) {
    ItemKindParcel.MOVIE -> ItemKind.MOVIE
    ItemKindParcel.SERIES -> ItemKind.SERIES
    ItemKindParcel.SEASON -> ItemKind.SEASON
    ItemKindParcel.EPISODE -> ItemKind.EPISODE
    ItemKindParcel.LIBRARY -> ItemKind.LIBRARY
    ItemKindParcel.FOLDER -> ItemKind.FOLDER
    ItemKindParcel.VIDEO -> ItemKind.VIDEO
    ItemKindParcel.COLLECTION -> ItemKind.COLLECTION
    else -> ItemKind.UNKNOWN
}

internal fun LibraryKind.toParcel(): Int = when (this) {
    LibraryKind.UNKNOWN -> LibraryKindParcel.UNKNOWN
    LibraryKind.MOVIES -> LibraryKindParcel.MOVIES
    LibraryKind.TV_SHOWS -> LibraryKindParcel.TV_SHOWS
    LibraryKind.HOME_VIDEOS -> LibraryKindParcel.HOME_VIDEOS
    LibraryKind.MIXED -> LibraryKindParcel.MIXED
    LibraryKind.COLLECTIONS -> LibraryKindParcel.COLLECTIONS
    LibraryKind.MUSIC_VIDEOS -> LibraryKindParcel.MUSIC_VIDEOS
}

internal fun Int.toLibraryKind(): LibraryKind = when (this) {
    LibraryKindParcel.MOVIES -> LibraryKind.MOVIES
    LibraryKindParcel.TV_SHOWS -> LibraryKind.TV_SHOWS
    LibraryKindParcel.HOME_VIDEOS -> LibraryKind.HOME_VIDEOS
    LibraryKindParcel.MIXED -> LibraryKind.MIXED
    LibraryKindParcel.COLLECTIONS -> LibraryKind.COLLECTIONS
    LibraryKindParcel.MUSIC_VIDEOS -> LibraryKind.MUSIC_VIDEOS
    else -> LibraryKind.UNKNOWN
}

internal fun ArtworkKind.toParcel(): Int = when (this) {
    ArtworkKind.PRIMARY -> ArtworkKindParcel.PRIMARY
    ArtworkKind.BACKDROP -> ArtworkKindParcel.BACKDROP
    ArtworkKind.LOGO -> ArtworkKindParcel.LOGO
    ArtworkKind.THUMB -> ArtworkKindParcel.THUMB
}

/** null for a value newer than this SDK. */
internal fun Int.toArtworkKind(): ArtworkKind? = when (this) {
    ArtworkKindParcel.PRIMARY -> ArtworkKind.PRIMARY
    ArtworkKindParcel.BACKDROP -> ArtworkKind.BACKDROP
    ArtworkKindParcel.LOGO -> ArtworkKind.LOGO
    ArtworkKindParcel.THUMB -> ArtworkKind.THUMB
    else -> null
}

internal fun StreamKind.toParcel(): Int = when (this) {
    StreamKind.UNKNOWN -> StreamKindParcel.UNKNOWN
    StreamKind.VIDEO -> StreamKindParcel.VIDEO
    StreamKind.AUDIO -> StreamKindParcel.AUDIO
    StreamKind.SUBTITLE -> StreamKindParcel.SUBTITLE
}

internal fun Int.toStreamKind(): StreamKind = when (this) {
    StreamKindParcel.VIDEO -> StreamKind.VIDEO
    StreamKindParcel.AUDIO -> StreamKind.AUDIO
    StreamKindParcel.SUBTITLE -> StreamKind.SUBTITLE
    else -> StreamKind.UNKNOWN
}

internal fun PersonKind.toParcel(): Int = when (this) {
    PersonKind.OTHER -> PersonKindParcel.OTHER
    PersonKind.ACTOR -> PersonKindParcel.ACTOR
    PersonKind.DIRECTOR -> PersonKindParcel.DIRECTOR
    PersonKind.WRITER -> PersonKindParcel.WRITER
    PersonKind.PRODUCER -> PersonKindParcel.PRODUCER
    PersonKind.GUEST_STAR -> PersonKindParcel.GUEST_STAR
}

internal fun Int.toPersonKind(): PersonKind = when (this) {
    PersonKindParcel.ACTOR -> PersonKind.ACTOR
    PersonKindParcel.DIRECTOR -> PersonKind.DIRECTOR
    PersonKindParcel.WRITER -> PersonKind.WRITER
    PersonKindParcel.PRODUCER -> PersonKind.PRODUCER
    PersonKindParcel.GUEST_STAR -> PersonKind.GUEST_STAR
    else -> PersonKind.OTHER
}

internal fun UserStateKind.toParcel(): Int = when (this) {
    UserStateKind.FAVORITE -> UserStateKindParcel.FAVORITE
    UserStateKind.PLAYED -> UserStateKindParcel.PLAYED
    UserStateKind.HIDDEN_FROM_RESUME -> UserStateKindParcel.HIDDEN_FROM_RESUME
}

/** null for a value newer than this SDK. */
internal fun Int.toUserStateKind(): UserStateKind? = when (this) {
    UserStateKindParcel.FAVORITE -> UserStateKind.FAVORITE
    UserStateKindParcel.PLAYED -> UserStateKind.PLAYED
    UserStateKindParcel.HIDDEN_FROM_RESUME -> UserStateKind.HIDDEN_FROM_RESUME
    else -> null
}

internal fun PlaybackEvent.toParcel(): Int = when (this) {
    PlaybackEvent.STARTED -> PlaybackEventParcel.STARTED
    PlaybackEvent.PROGRESS -> PlaybackEventParcel.PROGRESS
    PlaybackEvent.STOPPED -> PlaybackEventParcel.STOPPED
}

/** null for a value newer than this SDK. */
internal fun Int.toPlaybackEvent(): PlaybackEvent? = when (this) {
    PlaybackEventParcel.STARTED -> PlaybackEvent.STARTED
    PlaybackEventParcel.PROGRESS -> PlaybackEvent.PROGRESS
    PlaybackEventParcel.STOPPED -> PlaybackEvent.STOPPED
    else -> null
}

internal fun PluginCapability.toParcel(): Int = when (this) {
    PluginCapability.SEARCH -> PluginCapabilityParcel.SEARCH
    PluginCapability.FAVORITES -> PluginCapabilityParcel.FAVORITES
    PluginCapability.PLAYED_STATE -> PluginCapabilityParcel.PLAYED_STATE
    PluginCapability.HIDE_FROM_RESUME -> PluginCapabilityParcel.HIDE_FROM_RESUME
    PluginCapability.PROGRESS -> PluginCapabilityParcel.PROGRESS
    PluginCapability.DOWNLOADS -> PluginCapabilityParcel.DOWNLOADS
    PluginCapability.USER_DATA_SYNC -> PluginCapabilityParcel.USER_DATA_SYNC
    PluginCapability.HOME_LAYOUT_SYNC -> PluginCapabilityParcel.HOME_LAYOUT_SYNC
    PluginCapability.SERVER_INFO -> PluginCapabilityParcel.SERVER_INFO
}

/** null for a value newer than this SDK. */
internal fun Int.toPluginCapability(): PluginCapability? = when (this) {
    PluginCapabilityParcel.SEARCH -> PluginCapability.SEARCH
    PluginCapabilityParcel.FAVORITES -> PluginCapability.FAVORITES
    PluginCapabilityParcel.PLAYED_STATE -> PluginCapability.PLAYED_STATE
    PluginCapabilityParcel.HIDE_FROM_RESUME -> PluginCapability.HIDE_FROM_RESUME
    PluginCapabilityParcel.PROGRESS -> PluginCapability.PROGRESS
    PluginCapabilityParcel.DOWNLOADS -> PluginCapability.DOWNLOADS
    PluginCapabilityParcel.USER_DATA_SYNC -> PluginCapability.USER_DATA_SYNC
    PluginCapabilityParcel.HOME_LAYOUT_SYNC -> PluginCapability.HOME_LAYOUT_SYNC
    PluginCapabilityParcel.SERVER_INFO -> PluginCapability.SERVER_INFO
    else -> null
}
