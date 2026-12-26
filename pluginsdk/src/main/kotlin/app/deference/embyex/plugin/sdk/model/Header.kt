package app.deference.embyex.plugin.sdk.model

/**
 * One HTTP request header. Names and values must not contain CR or LF.
 * [toString] hides the value, because values often hold tokens.
 */
public data class Header(
    public val name: String,
    public val value: String,
) {
    override fun toString(): String = "Header(name=$name, value=<redacted>)"
}
