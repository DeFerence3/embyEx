package app.deference.embyex.plugin.sdk.client

/** A signal from a plugin. Events are hints and may be dropped under load. */
public sealed interface PluginEvent {
    public val accountId: String

    /** Something in the account changed on the server. Reload what is shown. */
    public data class Changed(
        override val accountId: String,
    ) : PluginEvent

    /** The account needs a new sign-in through the plugin's setup screen. */
    public data class AccountInvalid(
        override val accountId: String,
    ) : PluginEvent
}
