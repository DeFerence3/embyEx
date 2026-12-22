package app.deference.embycl.ui.screens.home.seeall

import app.deference.embycl.domain.model.MediaItem

data class HomeSectionState(
    val items: List<MediaItem>? = null,
    val total: Int? = null,
    val failed: Boolean = false,
    val loadingMore: Boolean = false,
) {
    val canLoadMore: Boolean get() = !loadingMore && items != null && total != null && items.size < total
}
