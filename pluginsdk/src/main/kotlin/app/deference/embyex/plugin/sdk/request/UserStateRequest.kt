package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.model.UserStateKind

/** Input of setUserState: turn one per-user flag of an item on or off. */
public data class UserStateRequest(
    public val accountId: String,
    public val itemId: String,
    public val kind: UserStateKind,
    public val value: Boolean,
)
