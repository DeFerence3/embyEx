package app.deference.embycl.domain.model.download

import app.deference.embycl.domain.model.MediaStream

data class DownloadSubtitle(
    val stream: MediaStream,
    val availability: SubtitleAvailability,
    /** A supported sidecar format, not a remote URL or filename. */
    val format: String? = null,
)
