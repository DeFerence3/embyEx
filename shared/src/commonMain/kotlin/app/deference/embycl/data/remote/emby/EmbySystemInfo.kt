package app.deference.embycl.data.remote.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Emby's `/System/Info` and `/System/Info/Public` response; only the fields EmbyEx shows. */
@Serializable
internal data class EmbySystemInfo(
    @SerialName("ServerName") val serverName: String? = null,
    @SerialName("Version") val version: String? = null,
    @SerialName("OperatingSystemDisplayName") val operatingSystemDisplayName: String? = null,
    @SerialName("OperatingSystem") val operatingSystem: String? = null,
    @SerialName("PackageName") val packageName: String? = null,
    @SerialName("SupportsLibraryMonitor") val supportsLibraryMonitor: Boolean? = null,
    @SerialName("LocalAddress") val localAddress: String? = null,
    @SerialName("LocalAddresses") val localAddresses: List<String> = emptyList(),
    @SerialName("WanAddress") val wanAddress: String? = null,
    @SerialName("RemoteAddresses") val remoteAddresses: List<String> = emptyList(),
    @SerialName("HttpServerPortNumber") val httpPort: Int? = null,
)
