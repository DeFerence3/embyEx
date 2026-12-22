package app.deference.embycl.domain.model

data class EmbyMediaStream(
    val kind: StreamKind = StreamKind.UNKNOWN,
    val displayTitle: String? = null,
    val displayLanguage: String? = null,
    val language: String? = null,
    val codec: String? = null,
    val height: Int? = null,
    val width: Int? = null,
    val index: Int? = null,
    val isDefault: Boolean = false,
    val isExternal: Boolean? = null,
    val isTextSubtitleStream: Boolean? = null,
    val isForced: Boolean = false,
)
