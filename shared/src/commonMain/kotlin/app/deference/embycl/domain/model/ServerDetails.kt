package app.deference.embycl.domain.model

/** [isLimited] is true when the server only shared its public details with this account. */
data class ServerDetails(
    val info: ServerInfo,
    val isLimited: Boolean = false,
)
