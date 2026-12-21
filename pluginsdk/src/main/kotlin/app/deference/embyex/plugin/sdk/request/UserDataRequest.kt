package app.deference.embyex.plugin.sdk.request

/** Input of getUserData: the user's state for one item, used by offline sync. */
public data class UserDataRequest(
    public val accountId: String,
    public val itemId: String,
)
