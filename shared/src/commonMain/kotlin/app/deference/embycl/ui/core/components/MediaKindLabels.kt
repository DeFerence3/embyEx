package app.deference.embycl.ui.core.components

import androidx.compose.runtime.Composable
import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.domain.model.LibraryKind
import app.deference.embycl.domain.model.MediaItem
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.media_kind_collection
import embyex.shared.generated.resources.media_kind_episode
import embyex.shared.generated.resources.media_kind_folder
import embyex.shared.generated.resources.media_kind_library
import embyex.shared.generated.resources.media_kind_movie
import embyex.shared.generated.resources.media_kind_other
import embyex.shared.generated.resources.media_kind_season
import embyex.shared.generated.resources.media_kind_series
import embyex.shared.generated.resources.media_kind_video
import embyex.shared.generated.resources.media_library_collections
import embyex.shared.generated.resources.media_library_home_videos
import embyex.shared.generated.resources.media_library_mixed
import embyex.shared.generated.resources.media_library_movies
import embyex.shared.generated.resources.media_library_music_videos
import embyex.shared.generated.resources.media_library_tv_shows
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The episode, season or year line; otherwise what the library holds, or what kind of item it is. */
@Composable
internal fun MediaItem.cardSubtitle(): String? = subtitle()
    ?: libraryKind?.let { stringResource(resource = it.label()) }
    ?: kind.takeIf { it != ItemKind.UNKNOWN }?.let { stringResource(resource = it.label()) }

internal fun ItemKind.label(): StringResource = when (this) {
    ItemKind.MOVIE -> Res.string.media_kind_movie
    ItemKind.SERIES -> Res.string.media_kind_series
    ItemKind.SEASON -> Res.string.media_kind_season
    ItemKind.EPISODE -> Res.string.media_kind_episode
    ItemKind.VIDEO -> Res.string.media_kind_video
    ItemKind.COLLECTION -> Res.string.media_kind_collection
    ItemKind.LIBRARY -> Res.string.media_kind_library
    ItemKind.FOLDER -> Res.string.media_kind_folder
    ItemKind.UNKNOWN -> Res.string.media_kind_other
}

private fun LibraryKind.label(): StringResource = when (this) {
    LibraryKind.MOVIES -> Res.string.media_library_movies
    LibraryKind.TV_SHOWS -> Res.string.media_library_tv_shows
    LibraryKind.HOME_VIDEOS -> Res.string.media_library_home_videos
    LibraryKind.COLLECTIONS -> Res.string.media_library_collections
    LibraryKind.MUSIC_VIDEOS -> Res.string.media_library_music_videos
    LibraryKind.MIXED -> Res.string.media_library_mixed
}
