package app.deference.embycl.domain.model

data class MediaItemsResult(
    val items: List<MediaItem> = emptyList(),
    val totalRecordCount: Int = 0,
)
