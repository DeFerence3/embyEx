package app.deference.embycl.domain.model.download

import app.deference.embycl.domain.model.MediaStream
import kotlin.time.Duration

data class DownloadSource(
    val key: DownloadKey,
    val name: String?,
    val container: String,
    val sizeBytes: Long?,
    val runtime: Duration?,
    val streams: List<MediaStream>,
    val subtitles: List<DownloadSubtitle>,
)
