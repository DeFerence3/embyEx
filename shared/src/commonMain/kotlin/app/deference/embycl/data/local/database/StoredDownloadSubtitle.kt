package app.deference.embycl.data.local.database

import app.deference.embycl.data.remote.emby.EmbyMediaStreamDto
import app.deference.embycl.domain.model.download.SubtitleAvailability
import kotlinx.serialization.Serializable

@Serializable
internal data class StoredDownloadSubtitle(
    val stream: EmbyMediaStreamDto,
    val availability: SubtitleAvailability,
    val format: String? = null,
)
