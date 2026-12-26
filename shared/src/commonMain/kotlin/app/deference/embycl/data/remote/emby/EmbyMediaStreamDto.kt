package app.deference.embycl.data.remote.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Emby's stream JSON. Saved download sources store their streams in this shape. */
@Serializable
internal data class EmbyMediaStreamDto(
    @SerialName("Type") val type: String? = null,
    @SerialName("DisplayTitle") val displayTitle: String? = null,
    @SerialName("DisplayLanguage") val displayLanguage: String? = null,
    @SerialName("Language") val language: String? = null,
    @SerialName("Codec") val codec: String? = null,
    @SerialName("Height") val height: Int? = null,
    @SerialName("Width") val width: Int? = null,
    @SerialName("Index") val index: Int? = null,
    @SerialName("IsDefault") val isDefault: Boolean = false,
    @SerialName("IsExternal") val isExternal: Boolean? = null,
    @SerialName("IsExternalUrl") val isExternalUrl: Boolean? = null,
    @SerialName("IsTextSubtitleStream") val isTextSubtitleStream: Boolean? = null,
    @SerialName("SupportsExternalStream") val supportsExternalStream: Boolean? = null,
    @SerialName("IsForced") val isForced: Boolean = false,
)
