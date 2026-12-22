package app.deference.embycl.data.repository.plugin

/**
 * How a plugin says to stream an item, already checked against EmbyEx's limits. It is made for one playback and
 * never stored. [toString] hides [url] and [headers], because they carry credentials.
 */
internal data class PluginPlayback(
    val url: String,
    val headers: Map<String, String>,
    /** The plugin's name for this playback, sent back with progress reports. */
    val playSessionId: String?,
    val mediaSourceId: String?,
) {
    override fun toString(): String = "PluginPlayback(url=<redacted>, headers=${headers.size})"
}
