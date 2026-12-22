package app.deference.embycl.domain.model

import app.deference.embycl.domain.model.home.HomeSectionId
import app.deference.embycl.domain.model.home.HomeSectionResult
data class MediaHome(
	val libraries: List<MediaItem> = emptyList(),
	val sections: Map<HomeSectionId, HomeSectionResult> = emptyMap(),
)
