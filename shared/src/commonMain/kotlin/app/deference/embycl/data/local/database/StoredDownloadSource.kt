package app.deference.embycl.data.local.database

import app.deference.embycl.data.remote.emby.EmbyMediaStreamDto
import app.deference.embycl.domain.model.download.DownloadKey
import kotlinx.serialization.Serializable

/** How a download's source is stored. Its JSON matches what earlier versions wrote, so existing downloads still open. */
@Serializable
internal data class StoredDownloadSource(
    val key: DownloadKey,
    val name: String?,
    val container: String,
    val sizeBytes: Long?,
    val runTimeTicks: Long?,
    val streams: List<EmbyMediaStreamDto>,
    val subtitles: List<StoredDownloadSubtitle>,
)
