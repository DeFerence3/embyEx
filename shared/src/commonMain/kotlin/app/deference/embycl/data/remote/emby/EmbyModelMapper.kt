package app.deference.embycl.data.remote.emby

import app.deference.embycl.domain.model.ServerInfo

/** Maps Emby's network models to EmbyEx's. Emby's field names and quirks stay here. */
internal object EmbyModelMapper {
    fun serverInfo(info: EmbySystemInfo): ServerInfo = ServerInfo(
        serverName = info.serverName,
        version = info.version,
        operatingSystem = info.operatingSystemDisplayName?.takeIf { it.isNotBlank() } ?: info.operatingSystem,
        packageName = info.packageName,
        supportsLibraryMonitor = info.supportsLibraryMonitor,
        localAddresses = addresses(
            list = info.localAddresses,
            single = info.localAddress,
        ),
        remoteAddresses = addresses(
            list = info.remoteAddresses,
            single = info.wanAddress,
        ),
        httpPort = info.httpPort?.takeIf { it > 0 },
    )

    /** Emby reports addresses both as a list and as a single field. */
    private fun addresses(
        list: List<String>,
        single: String?,
    ): List<String> = (list + listOfNotNull(single))
        .filter { it.isNotBlank() }
        .distinct()
}
