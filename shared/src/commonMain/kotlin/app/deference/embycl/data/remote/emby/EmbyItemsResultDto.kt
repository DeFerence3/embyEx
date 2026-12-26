package app.deference.embycl.data.remote.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class EmbyItemsResultDto(
    @SerialName("Items") val items: List<EmbyItemDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int = 0,
)
