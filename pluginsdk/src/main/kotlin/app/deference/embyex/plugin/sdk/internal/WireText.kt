package app.deference.embyex.plugin.sdk.internal

/** An id, name or other single-line value: not blank and free of control characters. */
internal fun String?.singleLineOrNull(): String? =
    this?.takeIf { value -> value.isNotBlank() && value.none { it.isISOControl() } }

/** Optional free text such as an overview. Blank means absent. */
internal fun String?.textOrNull(): String? = this?.takeIf { it.isNotBlank() }

/** URL schemes EmbyEx accepts from plugins. */
private val HTTP_SCHEMES = listOf(
    "https://",
    "http://",
)

/** An absolute http(s) URL without whitespace or control characters. */
internal fun String?.httpUrlOrNull(): String? = this?.takeIf { value ->
    val isHttp = HTTP_SCHEMES.any { scheme ->
        value.startsWith(
            prefix = scheme,
            ignoreCase = true,
        )
    }
    isHttp && value.none { it.isWhitespace() || it.isISOControl() }
}

/** An HTTP header name: a non-empty token without separators that could split or inject headers. */
internal fun String?.headerNameOrNull(): String? =
    this?.takeIf { value -> value.isNotEmpty() && value.none { it == ':' || it.isWhitespace() || it.isISOControl() } }

/** An HTTP header value: no CR or LF, which would let a value inject further headers. */
internal fun String?.headerValueOrNull(): String? = this?.takeIf { value -> value.none { it == '\r' || it == '\n' } }
