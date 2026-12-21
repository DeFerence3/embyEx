package app.deference.embyex.plugin.sdk.model

/** One page of items. Keep pages small: a Binder transaction is limited to about 1 MB. */
public data class ItemPage(
    public val items: List<MediaItem>,
    /** Items available across all pages. null means unknown. */
    public val totalCount: Int? = null,
)
