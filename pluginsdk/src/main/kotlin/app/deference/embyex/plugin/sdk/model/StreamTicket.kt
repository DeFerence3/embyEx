package app.deference.embyex.plugin.sdk.model

import kotlin.time.Instant

/**
 * Short-lived access to one HTTP(S) resource. EmbyEx never stores tickets.
 * [toString] hides the URL and headers, because they carry credentials.
 */
public data class StreamTicket(
    /** Absolute http(s) URL. */
    public val url: String,
    public val headers: List<Header> = emptyList(),
    /** null means no known expiry. */
    public val expiresAt: Instant? = null,
) {
    override fun toString(): String =
        "StreamTicket(url=<redacted>, headers=${headers.size}, expiresAt=$expiresAt)"
}
