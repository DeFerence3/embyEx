package app.deference.embycl.ui.screens.plugins

/** The sections of the Plugins page, in the order they are shown. */
enum class PluginGroupKind {
    /** Waiting for a first approval, or for a new approval after the signing key changed. */
    REVIEW,
    TRUSTED,
    /** Trusted before, then uninstalled. */
    NOT_INSTALLED,
    /** Installed, but EmbyEx can't use it. */
    UNUSABLE,
}
