package app.deference.embycl.data.repository.plugin

/** What a plugin said about one of its accounts. */
internal sealed interface PluginAccountCheck {
    /** Signed in, and the server answered. */
    data class Connected(
        val account: PluginAccount,
    ) : PluginAccountCheck

    /** The user must sign in again through the plugin's setup screen. */
    data object SignInRequired : PluginAccountCheck

    /** A server answered, but not the one this account belongs to. */
    data object WrongServer : PluginAccountCheck

    /** The plugin or its server couldn't be reached, failed, or broke the contract. Trying again may work. */
    data object Unavailable : PluginAccountCheck

    /** The plugin isn't approved, or its certificate changed since approval. EmbyEx didn't contact it. */
    data object NotApproved : PluginAccountCheck
}
