package app.deference.embyex.plugin.sdk.model

/** An optional feature. EmbyEx calls an optional method only when the plugin declares its capability; otherwise it uses its own default or hides the action. */
public enum class PluginCapability {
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
