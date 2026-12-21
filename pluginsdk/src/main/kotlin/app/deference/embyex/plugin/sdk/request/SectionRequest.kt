package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.PluginContract
import app.deference.embyex.plugin.sdk.model.HomeSection

/** Input of getSection: one page of a Home screen row. */
public data class SectionRequest(
    public val accountId: String,
    public val section: HomeSection,
    public val startIndex: Int = 0,
    public val limit: Int = PluginContract.DEFAULT_PAGE_SIZE,
)
