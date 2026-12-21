package app.deference.embyex.plugin.sdk.request

/** Input of signOut: forget the account's credentials. */
public data class SignOutRequest(
    public val accountId: String,
)
