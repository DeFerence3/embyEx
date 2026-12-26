package app.deference.embycl.domain.model.plugin

/**
 * A plugin EmbyEx found or remembers. For a [PluginStatus.NotInstalled] plugin,
 * the other values are the ones recorded when it was approved.
 */
data class Plugin(
    val id: PluginId,
    /** The plugin app's label. */
    val name: String,
    val versionName: String?,
    /**
     * SHA-256 of the signing certificate, as uppercase hex pairs separated by colons.
     * Shown when approving. Null when the app has several signers, which makes it
     * [IncompatibleReason.SEVERAL_SIGNERS].
     */
    val certificateSha256: String?,
    val status: PluginStatus,
)
