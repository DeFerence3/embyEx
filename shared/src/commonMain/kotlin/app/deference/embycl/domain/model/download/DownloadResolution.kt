package app.deference.embycl.domain.model.download

import app.deference.embycl.domain.model.MediaItem

sealed interface DownloadResolution {
	data class Ready(val item: MediaItem, val source: DownloadSource, val probe: DownloadProbe) : DownloadResolution
	data class ChooseSource(val item: MediaItem, val sources: List<DownloadSource>) : DownloadResolution
	data class Rejected(val reason: DownloadRejection, val httpStatus: Int? = null, val retryAfterMillis: Long? = null) : DownloadResolution
}
