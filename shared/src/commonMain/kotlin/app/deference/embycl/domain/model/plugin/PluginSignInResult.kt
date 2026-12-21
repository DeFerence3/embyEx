package app.deference.embycl.domain.model.plugin

/** Outcome of adding the account a plugin's sign-in screen returned. */
sealed interface PluginSignInResult {
    /** The account works and is now the active account. */
    data object SignedIn : PluginSignInResult

    /** The plugin says the account needs to sign in again. */
    data object SignInRequired : PluginSignInResult

    /** A server answered, but not the one this account belongs to. */
    data object WrongServer : PluginSignInResult

    /** The plugin or its server could not be reached, or failed. Trying again may work. */
    data object Unavailable : PluginSignInResult

    /** The plugin is not approved, or its certificate changed since approval. */
    data object NotApproved : PluginSignInResult
}
