package app.deference.embycl.domain.model

/** What EmbyEx shows about the account's server. Every field is optional: servers and plugins share different details. */
data class ServerInfo(
    val serverName: String? = null,
    val version: String? = null,
    val operatingSystem: String? = null,
    val packageName: String? = null,
    val supportsLibraryMonitor: Boolean? = null,
    val localAddresses: List<String> = emptyList(),
    val remoteAddresses: List<String> = emptyList(),
    val httpPort: Int? = null,
)
