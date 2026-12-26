package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.model.PlaybackEvent
import kotlin.time.Duration

/** Input of reportPlayback: tell the server where playback is. */
public data class PlaybackReportRequest(
    public val accountId: String,
    public val itemId: String,
    public val event: PlaybackEvent,
    public val position: Duration,
    public val paused: Boolean = false,
    /** From PlaybackInfo. */
    public val playSessionId: String? = null,
    public val mediaSourceId: String? = null,
)
