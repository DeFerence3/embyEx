package app.deference.embycl.data.repository

import app.deference.embycl.domain.model.ArtworkKind
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.PlaybackItem

/** Episodes in the order they play: by season number, then episode number, then name. */
internal val EPISODE_ORDER: Comparator<MediaItem> = compareBy<MediaItem> { it.parentIndexNumber ?: 0 }
    .thenBy { it.indexNumber ?: 0 }
    .thenBy { it.name.lowercase() }

/** [item]'s season in [EPISODE_ORDER] when [siblings] holds [item]; [item] alone otherwise. */
internal fun seasonQueue(
    item: MediaItem,
    siblings: List<MediaItem>,
): List<MediaItem> = if (siblings.any { it.id == item.id }) siblings.sortedWith(comparator = EPISODE_ORDER) else listOf(item)

/** A queue entry for this item. [artworkHeaders] gives the headers for its artwork address; they can hold credentials. */
internal fun MediaItem.toPlaybackItem(artworkHeaders: (artworkUrl: String) -> Map<String, String>): PlaybackItem {
    val artworkUrl = artwork[ArtworkKind.BACKDROP]?.url(maxWidth = 1280)
        ?: artwork[ArtworkKind.PRIMARY]?.url(maxWidth = 1280)
    return PlaybackItem(
        id = id,
        title = name,
        positionMs = userData?.playbackPosition?.inWholeMilliseconds ?: 0L,
        container = container,
        artworkUrl = artworkUrl,
        artworkHeaders = artworkUrl?.let(artworkHeaders).orEmpty(),
        episodeLabel = episodeLabel(),
        seriesName = seriesName.takeIf { isEpisode() },
        durationMs = runtime?.inWholeMilliseconds,
    )
}
