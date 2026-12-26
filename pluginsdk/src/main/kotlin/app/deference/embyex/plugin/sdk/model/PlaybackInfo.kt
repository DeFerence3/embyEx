package app.deference.embyex.plugin.sdk.model

/** How to play an item. EmbyEx passes [playSessionId] back in playback reports. */
public data class PlaybackInfo(
    public val stream: StreamTicket,
    public val playSessionId: String? = null,
    public val mediaSourceId: String? = null,
)
