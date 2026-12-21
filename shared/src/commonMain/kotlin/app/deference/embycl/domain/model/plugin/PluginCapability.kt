package app.deference.embycl.domain.model.plugin

/**
 * An optional feature a plugin may declare. Without it, EmbyEx uses its own
 * default where it has one, and otherwise hides the action.
 */
enum class PluginCapability {
    SEARCH,
    FAVORITES,
    PLAYED_STATE,
    HIDE_FROM_RESUME,
    PROGRESS,
    DOWNLOADS,
    USER_DATA_SYNC,
    HOME_LAYOUT_SYNC,
    SERVER_INFO,
}
