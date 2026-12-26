package app.deference.embyex.plugin.sdk.model

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * One library, folder, movie, series, season or episode.
 * Listing calls may leave [streams], [sources] and [people] empty; getItem fills them.
 */
public data class MediaItem(
    public val id: String,
    public val kind: ItemKind,
    public val name: String,
    public val libraryKind: LibraryKind = LibraryKind.UNKNOWN,
    public val isFolder: Boolean = false,
    public val overview: String? = null,
    public val genres: List<String> = emptyList(),
    public val productionYear: Int? = null,
    public val officialRating: String? = null,
    /** 0 to 10. */
    public val communityRating: Float? = null,
    public val runtime: Duration? = null,
    public val premiereDate: Instant? = null,
    public val parentId: String? = null,
    public val seriesId: String? = null,
    public val seriesName: String? = null,
    public val seasonId: String? = null,
    public val seasonName: String? = null,
    /** Episode or season number. */
    public val indexNumber: Int? = null,
    /** Season number of an episode. */
    public val parentIndexNumber: Int? = null,
    public val container: String? = null,
    public val artwork: List<ArtworkRef> = emptyList(),
    public val userData: UserData? = null,
    public val streams: List<MediaStream> = emptyList(),
    public val sources: List<MediaSource> = emptyList(),
    public val people: List<Person> = emptyList(),
    public val canDownload: Boolean = false,
)
