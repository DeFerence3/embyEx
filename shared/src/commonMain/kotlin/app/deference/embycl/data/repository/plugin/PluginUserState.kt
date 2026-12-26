package app.deference.embycl.data.repository.plugin

/** A per-user flag EmbyEx can turn on or off through a plugin. */
internal enum class PluginUserState {
    FAVORITE,
    PLAYED,
    HIDDEN_FROM_RESUME,
}
