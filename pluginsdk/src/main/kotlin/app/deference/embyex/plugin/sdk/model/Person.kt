package app.deference.embyex.plugin.sdk.model

/**
 * One cast or crew member. [toString] hides [imageUrl], because plugin URLs may carry tokens.
 */
public data class Person(
    public val id: String,
    public val name: String,
    public val kind: PersonKind = PersonKind.OTHER,
    public val role: String? = null,
    /** Absolute http(s) URL. */
    public val imageUrl: String? = null,
) {
    override fun toString(): String = "Person(id=$id, name=$name, kind=$kind, role=$role, imageUrl=<redacted>)"
}
