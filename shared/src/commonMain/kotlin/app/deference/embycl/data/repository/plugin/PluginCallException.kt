package app.deference.embycl.data.repository.plugin

import kotlinx.io.IOException

/**
 * A plugin call failed for [failure]. An [IOException], so catalogue callers
 * treat it like a failed Emby request, including falling back to saved media.
 */
internal class PluginCallException(
    val failure: PluginFailure,
    cause: Throwable? = null,
) : IOException(
    "Plugin call failed: ${failure.name}",
    cause,
)
