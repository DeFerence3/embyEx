package app.deference.embyex.plugin.sdk.request

import kotlin.time.Duration

/** Input of resolvePlayback: how to stream an item. */
public data class PlaybackRequest(
    public val accountId: String,
    public val itemId: String,
    /** null lets the plugin choose. */
    public val mediaSourceId: String? = null,
    public val startPosition: Duration = Duration.ZERO,
)
