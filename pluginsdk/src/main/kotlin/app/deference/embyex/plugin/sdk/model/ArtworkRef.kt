package app.deference.embyex.plugin.sdk.model

/**
 * One image of an item. [toString] hides [url], because plugin URLs may carry tokens.
 */
public data class ArtworkRef(
    public val kind: ArtworkKind,
    /** Absolute http(s) URL. */
    public val url: String,
) {
    override fun toString(): String = "ArtworkRef(kind=$kind, url=<redacted>)"
}
