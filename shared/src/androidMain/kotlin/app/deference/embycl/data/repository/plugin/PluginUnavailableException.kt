package app.deference.embycl.data.repository.plugin

/** Thrown by [PluginConnectionManager] when a call can't reach the plugin. Errors the plugin reports are `PluginException`. */
internal class PluginUnavailableException(
    val reason: PluginUnavailableReason,
    cause: Throwable? = null,
) : Exception(reason.name, cause)
