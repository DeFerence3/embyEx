package app.deference.embycl.data.repository.plugin

import app.deference.embyex.plugin.sdk.model.Header
import io.ktor.http.Url
import io.ktor.http.parseUrl

/**
 * EmbyEx's limits for values from plugins, on top of the SDK's structural
 * checks. Plugins are untrusted: anything past these limits is cut or dropped.
 */
internal object PluginTrustPolicy {
    /** App labels, versions, account and person names: one line in the UI. */
    const val MAX_NAME_LENGTH = 80

    /** Item titles. */
    const val MAX_TITLE_LENGTH = 300

    /** Overviews and other free text. */
    const val MAX_TEXT_LENGTH = 10_000

    /** Ids are opaque, so this only bounds what EmbyEx stores and sends back. */
    const val MAX_ID_LENGTH = 256

    const val MAX_URL_LENGTH = 4_096
    const val MAX_LIBRARIES = 100
    const val MAX_GENRES = 20
    const val MAX_PEOPLE = 100
    const val MAX_STREAMS = 64
    const val MAX_SOURCES = 16

    /** Stream and artwork headers. Names are HTTP tokens; values one line. */
    const val MAX_HEADERS = 16
    const val MAX_HEADER_NAME_LENGTH = 128
    const val MAX_HEADER_VALUE_LENGTH = 4_096

    /** Origins that receive a plugin account's image headers. */
    const val MAX_IMAGE_ORIGINS = 16

    /** EmbyEx's own Home layout string, kept by the server: room for every library's section with the longest ids. */
    const val MAX_HOME_LAYOUT_LENGTH = 65_536

    fun isStorableId(value: String): Boolean =
        value.isNotBlank() && value.length <= MAX_ID_LENGTH && value.none { it.isISOControl() }

    fun idOrNull(value: String?): String? = value?.takeIf(::isStorableId)

    /** One line: no control characters, trimmed, at most [maxLength] characters. Null when nothing is left. */
    fun displayText(
        value: CharSequence?,
        maxLength: Int = MAX_NAME_LENGTH,
    ): String? = value
        ?.toString()
        ?.filterNot { it.isISOControl() }
        ?.trim()
        ?.take(n = maxLength)
        ?.takeIf { it.isNotEmpty() }

    /** Free text keeps line breaks and tabs but no other control characters. */
    fun text(value: String?): String? = value
        ?.filterNot { it.isISOControl() && it != '\n' && it != '\t' }
        ?.trim()
        ?.take(n = MAX_TEXT_LENGTH)
        ?.takeIf { it.isNotEmpty() }

    /** The SDK already allows only http(s) URLs without whitespace; this bounds their length. */
    fun urlOrNull(value: String?): String? = value?.takeIf { it.length <= MAX_URL_LENGTH }

    fun homeLayoutOrNull(value: String): String? = value.takeIf { it.length <= MAX_HOME_LAYOUT_LENGTH }

    /**
     * At most [MAX_HEADERS] headers, the first of each name kept. A header with a name that isn't an HTTP token,
     * or with a control character or an overlong value, is dropped.
     */
    fun headers(headers: List<Header>): Map<String, String> = headers
        .filter { header -> isHeaderName(name = header.name) && isHeaderValue(value = header.value) }
        .distinctBy { it.name.lowercase() }
        .take(n = MAX_HEADERS)
        .associate { it.name to it.value }

    private fun isHeaderName(name: String): Boolean =
        name.length in 1..MAX_HEADER_NAME_LENGTH && name.all { it in HEADER_NAME_SYMBOLS || (it < '\u0080' && it.isLetterOrDigit()) }

    private fun isHeaderValue(value: String): Boolean =
        value.length <= MAX_HEADER_VALUE_LENGTH && value.none { it.isISOControl() && it != '\t' }

    /**
     * At most [MAX_IMAGE_ORIGINS] distinct origins, as [PluginImageAccess.originOf] writes them. A value that isn't
     * `http(s)://host[:port]`, such as one with a path, a query or user info, is dropped.
     */
    fun imageOrigins(values: List<String>): Set<String> = values.asSequence()
        .filter { it.length <= MAX_URL_LENGTH && hasWebScheme(value = it) }
        .mapNotNull { parseUrl(urlString = it) }
        .filter { it.isOrigin() }
        .map { PluginImageAccess.originOf(url = it) }
        .distinct()
        .take(n = MAX_IMAGE_ORIGINS)
        .toSet()

    private fun hasWebScheme(value: String): Boolean =
        value.startsWith(prefix = "https://", ignoreCase = true) || value.startsWith(prefix = "http://", ignoreCase = true)

    private fun Url.isOrigin(): Boolean = host.isNotBlank() &&
        user == null &&
        password == null &&
        (encodedPath.isEmpty() || encodedPath == "/") &&
        parameters.isEmpty() &&
        fragment.isEmpty()

    /** The non-alphanumeric characters RFC 9110 allows in a header name. */
    private const val HEADER_NAME_SYMBOLS = "!#$%&'*+-.^_`|~"
}
