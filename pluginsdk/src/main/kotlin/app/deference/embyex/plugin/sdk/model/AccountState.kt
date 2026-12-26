package app.deference.embyex.plugin.sdk.model

/** The result of verifying an account. */
public sealed interface AccountState {
    /** Signed in, and the server answered. */
    public data class Connected(
        public val account: AccountInfo,
    ) : AccountState

    /** The user must sign in again through the plugin's setup screen. */
    public data object SignInRequired : AccountState

    /** A server answered, but it is not the server this account belongs to. */
    public data object WrongServer : AccountState

    /** The server can't be reached right now. */
    public data object Unavailable : AccountState
}
