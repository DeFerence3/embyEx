package app.deference.embycl.data.repository.plugin

/** What a plugin says, unasked, about one of its accounts. */
internal enum class PluginAccountEvent {
    /** The account's content changed on its server. */
    CHANGED,

    /** The account's credentials stopped working: it must sign in again through the plugin. */
    ACCOUNT_INVALID,
}
