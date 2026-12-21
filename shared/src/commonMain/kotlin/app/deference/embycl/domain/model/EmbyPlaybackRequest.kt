package app.deference.embycl.domain.model

data class EmbyPlaybackRequest(
    val items: List<EmbyPlaybackItem>,
    val selectedIndex: Int,
    /** HTTP headers the player sends with every stream URL in [items]. They can hold credentials: never log them. */
    val streamHeaders: Map<String, String>,
    val serverUrl: String,
    val userId: String,
    /** Authenticates progress reports for this request. */
    val accessToken: String,
    val sessionId: String,
) {
    val item: EmbyPlaybackItem get() = items[selectedIndex]

    override fun toString(): String = "EmbyPlaybackRequest(sessionId=$sessionId)"
}
