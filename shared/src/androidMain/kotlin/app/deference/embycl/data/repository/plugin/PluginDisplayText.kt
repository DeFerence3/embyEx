package app.deference.embycl.data.repository.plugin

/** The longest plugin-supplied name EmbyEx shows. */
private const val MAX_DISPLAY_LENGTH = 80

/** Plugin-supplied text is untrusted: one line, no control characters, bounded length. Null when nothing is left. */
internal fun pluginDisplayText(value: CharSequence?): String? = value
    ?.toString()
    ?.filterNot { it.isISOControl() }
    ?.trim()
    ?.take(n = MAX_DISPLAY_LENGTH)
    ?.takeIf { it.isNotEmpty() }
