package app.deference.embycl.ui.screens.plugins

/**
 * What a plugin's own sign-in screen returned. It is a UI type, like the
 * platform result it comes from; the account counts only after
 * `PluginRepository.signIn` verifies it.
 */
sealed interface PluginSignInOutcome {
    /** The plugin signed an account in and returned its id. */
    data class SignedIn(
        val accountId: String,
    ) : PluginSignInOutcome

    /** The user left the screen, or the plugin returned no usable account. */
    data object Cancelled : PluginSignInOutcome

    /** The screen could not be opened, for example because the plugin was uninstalled. */
    data object CouldNotOpen : PluginSignInOutcome
}
