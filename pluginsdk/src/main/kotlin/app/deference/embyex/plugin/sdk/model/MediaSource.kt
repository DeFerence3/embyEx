package app.deference.embyex.plugin.sdk.model

import kotlin.time.Duration

/** One playable version of an item. */
public data class MediaSource(
    public val id: String,
    public val name: String? = null,
    public val container: String? = null,
    public val sizeBytes: Long? = null,
    public val runtime: Duration? = null,
    public val streams: List<MediaStream> = emptyList(),
)
