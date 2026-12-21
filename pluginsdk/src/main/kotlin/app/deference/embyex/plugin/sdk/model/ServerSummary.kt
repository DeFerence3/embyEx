package app.deference.embyex.plugin.sdk.model

/** Server details for EmbyEx's server information screen. */
public data class ServerSummary(
    public val name: String? = null,
    public val productName: String? = null,
    public val version: String? = null,
    public val operatingSystem: String? = null,
    public val localAddress: String? = null,
    public val remoteAddress: String? = null,
)
