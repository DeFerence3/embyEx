package app.deference.embyex.plugin.sdk.internal

/** Identifies a running request. Keyed by caller too, so one caller cannot cancel another's work. */
internal data class RequestKey(
    val callerUid: Int,
    val requestId: Long,
)
