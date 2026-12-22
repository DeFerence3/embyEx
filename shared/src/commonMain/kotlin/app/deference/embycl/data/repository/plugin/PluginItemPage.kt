package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.MediaItem

/** One page of items, never longer than the limit asked for. [total] is null when the plugin doesn't know it. */
internal data class PluginItemPage(
    val items: List<MediaItem>,
    val total: Int?,
)
