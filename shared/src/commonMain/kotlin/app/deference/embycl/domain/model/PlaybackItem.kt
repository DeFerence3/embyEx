package app.deference.embycl.domain.model

/** One entry of a [PlaybackRequest]'s queue. Its stream comes with the request when it is selected. */
data class PlaybackItem(
    val id: String,
    val title: String,
    val positionMs: Long,
    /** File container of the item, such as mkv. A server may need it to build the stream address. */
    val container: String? = null,
    /** Backdrop (or poster) shown behind the system media controls; null when the item has none. */
    val artworkUrl: String? = null,
    /** HTTP headers for [artworkUrl]. They can hold credentials: never log them. */
    val artworkHeaders: Map<String, String> = emptyMap(),
    /** Episodes only: "S2 · E5". Null for films and other videos. */
    val episodeLabel: String? = null,
    /** Episodes only: the series name, shown above the title. */
    val seriesName: String? = null,
    val durationMs: Long? = null,
) {
    override fun toString(): String = "PlaybackItem(id=$id)"
}
