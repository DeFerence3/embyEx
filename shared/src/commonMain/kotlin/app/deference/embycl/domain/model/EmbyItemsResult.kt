package app.deference.embycl.domain.model

data class EmbyItemsResult(
    val items: List<EmbyItem> = emptyList(),
    val totalRecordCount: Int = 0,
)
