package app.deference.embycl.ui.screens.plugins

/** Why the Plugins page shows a notice. */
enum class PluginsNoticeKind {
    /** The plugin's signing key changed after its review dialog opened. Nothing was trusted. */
    SIGNING_KEY_CHANGED,
    /** The plugin was uninstalled before an action finished. */
    NOT_INSTALLED,
    /** The plugin says the account it returned must sign in again. */
    SIGN_IN_REQUIRED,
    /** The account belongs to another server than the one that answered. */
    WRONG_SERVER,
    /** The plugin or its server could not be reached. */
    UNAVAILABLE,
    /** The plugin is no longer trusted, or no longer signed with the trusted key. */
    NOT_TRUSTED,
    /** The plugin's sign-in screen could not be opened. */
    SIGN_IN_SCREEN_UNAVAILABLE,
    /** Saving a trust change failed. */
    SAVE_FAILED,
    /** Finishing a verified sign-in failed. */
    SIGN_IN_FAILED,
}
