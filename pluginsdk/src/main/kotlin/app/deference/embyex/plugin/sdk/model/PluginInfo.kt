package app.deference.embyex.plugin.sdk.model

/** Describes a plugin. The SDK builds it from MediaPluginService properties. */
public data class PluginInfo(
    /** The contract version the plugin was built against. */
    public val apiVersion: Int,
    public val displayName: String,
    public val versionName: String? = null,
    public val capabilities: Set<PluginCapability> = emptySet(),
)
