package app.deference.embyex.plugin.sdk.request

import kotlin.time.Duration

/** Input of resolvePlayback: how to stream an item. */
public data class PlaybackRequest(
    public val accountId: String,
    public val itemId: String,
    /** null lets the plugin choose. */
    public val mediaSourceId: String? = null,
    /**
     * Where playback will start, such as a resume point. It is a hint for servers that transcode: the stream's
     * timeline must still begin at the item's start, because EmbyEx seeks to this position itself.
     */
    public val startPosition: Duration = Duration.ZERO,
)
