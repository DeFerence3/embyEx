package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.PluginContract

/** Input of search: one page of items matching [term]. */
public data class SearchRequest(
    public val accountId: String,
    public val term: String,
    public val startIndex: Int = 0,
    public val limit: Int = PluginContract.DEFAULT_PAGE_SIZE,
)
