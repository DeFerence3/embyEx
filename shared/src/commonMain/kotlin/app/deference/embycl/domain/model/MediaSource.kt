package app.deference.embycl.domain.model

import kotlin.time.Duration

/** One playable version of an item. Deliberately excludes server paths, delivery URLs, tokens and HTTP headers. */
data class MediaSource(
    val id: String? = null,
    val name: String? = null,
    val container: String? = null,
    val size: Long? = null,
    val runtime: Duration? = null,
    val mediaStreams: List<MediaStream> = emptyList(),
)
