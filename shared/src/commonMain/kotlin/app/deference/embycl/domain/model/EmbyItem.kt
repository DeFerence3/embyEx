package app.deference.embycl.domain.model

import app.deference.embycl.core.utils.or
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A catalogue item in EmbyEx's own terms. Each server's mapper fills it, so nothing here depends on one server's
 * format. [isAvailableOffline] is set by the offline layer.
 */
data class EmbyItem(
    val id: String,
    val name: String = "Untitled",
    val kind: ItemKind = ItemKind.UNKNOWN,
    val container: String? = null,
    val libraryKind: LibraryKind? = null,
    val isFolder: Boolean = false,
    val overview: String? = null,
    val genres: List<String> = emptyList(),
    val productionYear: Int? = null,
    val officialRating: String? = null,
    val communityRating: Float? = null,
    val runtime: Duration? = null,
    val seriesName: String? = null,
    val seriesId: String? = null,
    val seasonName: String? = null,
    val seasonId: String? = null,
    val parentId: String? = null,
    val indexNumber: Int? = null,
    val parentIndexNumber: Int? = null,
    val premiereDate: Instant? = null,
    val mediaStreams: List<EmbyMediaStream> = emptyList(),
    val people: List<EmbyPerson> = emptyList(),
    val userData: EmbyUserData? = null,
    val canDownload: Boolean? = null,
    val mediaSources: List<EmbyMediaSource> = emptyList(),
    val isAvailableOffline: Boolean = true,
    val artwork: Map<ArtworkKind, Artwork> = emptyMap(),
) {

    fun isEpisode() = kind == ItemKind.EPISODE

    /** "S2 · E5" for episodes with known numbers; null otherwise. */
    fun episodeLabel(): String? {
        if (!isEpisode()) return null
        val season = parentIndexNumber
        val episode = indexNumber ?: return null
        return if (season != null) "S$season · E$episode" else "E$episode"
    }

    /** The episode, season or year line; null when none applies, so screens can show the kind instead. */
    fun subtitle(): String? = when {
        isEpisode() -> "S${parentIndexNumber.or { "Unknown" }} Ep $indexNumber"
        kind == ItemKind.SEASON -> "Season $indexNumber"
        productionYear != null -> productionYear.toString()
        else -> null
    }
}
