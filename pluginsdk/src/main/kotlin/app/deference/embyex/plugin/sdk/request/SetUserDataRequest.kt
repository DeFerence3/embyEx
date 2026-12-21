package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.model.UserData

/** Input of setUserData: upload state recorded while offline. */
public data class SetUserDataRequest(
    public val accountId: String,
    public val itemId: String,
    public val userData: UserData,
)
