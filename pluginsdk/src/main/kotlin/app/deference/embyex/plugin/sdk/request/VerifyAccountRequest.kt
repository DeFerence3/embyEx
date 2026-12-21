package app.deference.embyex.plugin.sdk.request

/** Input of verifyAccount: check the account still works and describe it. */
public data class VerifyAccountRequest(
    public val accountId: String,
)
