package app.deference.embycl.data.repository.plugin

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
}
