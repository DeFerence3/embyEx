package app.deference.embyex.plugin.enums;

/** Optional features. Unknown values are ignored. */
@Backing(type="int")
enum PluginCapabilityParcel {
    SEARCH = 1,
    FAVORITES = 2,
    PLAYED_STATE = 3,
    HIDE_FROM_RESUME = 4,
    PROGRESS = 5,
    DOWNLOADS = 6,
    USER_DATA_SYNC = 7,
    HOME_LAYOUT_SYNC = 8,
    SERVER_INFO = 9
}
