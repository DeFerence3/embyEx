package app.deference.embycl.domain.model

import app.deference.embycl.domain.model.download.AccountConnection

/**
 * A queue of items with a stream for the selected one only. Playing another item of the queue asks the
 * repository for its stream, because a plugin's stream can expire.
 */
data class PlaybackRequest(
    val items: List<PlaybackItem>,
    val selectedIndex: Int,
    val stream: PlaybackStream,
    /** The account whose server streams [items] and receives progress reports. Never persist it. */
    val connection: AccountConnection,
) {
    val item: PlaybackItem get() = items[selectedIndex]

    override fun toString(): String = "PlaybackRequest(sessionId=${stream.sessionId})"
}
