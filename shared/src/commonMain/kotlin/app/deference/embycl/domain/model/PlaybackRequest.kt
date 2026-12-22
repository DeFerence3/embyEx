package app.deference.embycl.domain.model

data class PlaybackRequest(
    val items: List<PlaybackItem>,
    val selectedIndex: Int,
    /** HTTP headers the player sends with every stream URL in [items]. They can hold credentials: never log them. */
    val streamHeaders: Map<String, String>,
    val serverUrl: String,
    val userId: String,
    /** Authenticates progress reports for this request. */
    val accessToken: String,
    val sessionId: String,
) {
    val item: PlaybackItem get() = items[selectedIndex]

    override fun toString(): String = "PlaybackRequest(sessionId=$sessionId)"
}
