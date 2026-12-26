package app.deference.embyex.plugin.sdk.request

/** Input of getItem: one item with full details. */
public data class ItemRequest(
    public val accountId: String,
    public val itemId: String,
)
