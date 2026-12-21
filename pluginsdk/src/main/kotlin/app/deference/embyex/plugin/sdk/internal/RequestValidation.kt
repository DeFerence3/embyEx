package app.deference.embyex.plugin.sdk.internal

/** Plugin side: a required id. */
internal fun String?.requireId(): String = singleLineOrNull() ?: throw invalidRequest()

/** Plugin side: required free text such as a search term. */
internal fun String?.requireText(): String = textOrNull() ?: throw invalidRequest()

/** Plugin side: a start index or stream index. */
internal fun Int.requireNonNegative(): Int = takeIf { it >= 0 } ?: throw invalidRequest()

/** Plugin side: a page size. */
internal fun Int.requirePositive(): Int = takeIf { it > 0 } ?: throw invalidRequest()
