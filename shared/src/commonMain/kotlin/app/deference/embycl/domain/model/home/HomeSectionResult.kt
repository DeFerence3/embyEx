package app.deference.embycl.domain.model.home

import app.deference.embycl.domain.model.MediaItem

sealed interface HomeSectionResult {
    data class Loaded(
        val items: List<MediaItem>,
        val total: Int?,
    ) : HomeSectionResult
    data object Failed : HomeSectionResult
}
