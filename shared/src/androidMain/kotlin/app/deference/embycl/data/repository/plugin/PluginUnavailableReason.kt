package app.deference.embycl.data.repository.plugin

/** Why EmbyEx could not run a call against a plugin. */
internal enum class PluginUnavailableReason {
    /** The user hasn't approved the plugin, or revoked it. */
    NOT_APPROVED,

    /** The plugin app is no longer installed. */
    NOT_INSTALLED,

    /** The installed version can't be used; see [InstalledPlugin.incompatibility]. */
    INCOMPATIBLE,

    /** The plugin is now signed with a different certificate than the one approved. */
    SIGNATURE_CHANGED,

    /** Android refused the binding, or the plugin didn't connect in time. */
    BIND_FAILED,

    /** The plugin process died during the call. Trying again binds it again. */
    DIED,
}
