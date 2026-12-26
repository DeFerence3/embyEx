package app.deference.embycl.domain.model

/**
 * How to play the selected item of a [PlaybackRequest]. Plugin streams can expire, so a stream is made for one
 * playback and never stored. [url] and [headers] can hold credentials: never log them.
 */
data class PlaybackStream(
    val url: String,
    /** HTTP headers the player sends with [url]. */
    val headers: Map<String, String>,
    /** Unique for each time an item starts playing. Progress reports for this playback carry it. */
    val sessionId: String,
    /** The server's own name for this playback, when it gave one; progress reports send it back. */
    val serverSessionId: String? = null,
    /** The version of the item the server chose to stream, when it said. */
    val mediaSourceId: String? = null,
) {
    override fun toString(): String = "PlaybackStream(sessionId=$sessionId)"
}
