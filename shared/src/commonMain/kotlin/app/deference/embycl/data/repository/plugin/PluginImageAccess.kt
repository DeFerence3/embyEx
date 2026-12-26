package app.deference.embycl.data.repository.plugin

import io.ktor.http.Url
import io.ktor.http.parseUrl

/**
 * What a plugin account's images need, from its latest account check. Kept in memory only, because [headers] can be
 * credentials: they go only to images at one of [origins], each written as [originOf] writes it.
 */
internal data class PluginImageAccess(
    val headers: Map<String, String> = emptyMap(),
    val origins: Set<String> = emptySet(),
    val userImageUrl: String? = null,
) {
    /** [headers] for an image at [url] when its origin is listed, otherwise none. */
    fun headersFor(url: Url): Map<String, String> = if (originOf(url = url) in origins) headers else emptyMap()

    /** [headers] for an image at [address] when its origin is listed, otherwise none. */
    fun headersFor(address: String): Map<String, String> =
        parseUrl(urlString = address)?.let { headersFor(url = it) }.orEmpty()

    override fun toString(): String = "PluginImageAccess(origins=$origins, headers=<redacted>, userImageUrl=<redacted>)"

    companion object {
        /** [url]'s origin as `scheme://host:port`, with the scheme's default port written out. */
        fun originOf(url: Url): String = "${url.protocol.name}://${url.host.lowercase()}:${url.port}"
    }
}
