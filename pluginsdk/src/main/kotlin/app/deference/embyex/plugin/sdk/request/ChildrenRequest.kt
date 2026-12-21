package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.PluginContract

/** Input of getChildren: one page of the items inside a library, folder, series or season. */
public data class ChildrenRequest(
    public val accountId: String,
    public val parentId: String,
    public val startIndex: Int = 0,
    public val limit: Int = PluginContract.DEFAULT_PAGE_SIZE,
)
