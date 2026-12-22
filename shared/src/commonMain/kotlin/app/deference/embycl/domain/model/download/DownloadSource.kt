package app.deference.embycl.domain.model.download

import app.deference.embycl.domain.model.EmbyMediaStream
import kotlin.time.Duration

data class DownloadSource(
    val key: DownloadKey,
    val name: String?,
    val container: String,
    val sizeBytes: Long?,
    val runtime: Duration?,
    val streams: List<EmbyMediaStream>,
    val subtitles: List<DownloadSubtitle>,
)
