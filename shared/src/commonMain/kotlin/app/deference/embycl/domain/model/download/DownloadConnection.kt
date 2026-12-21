package app.deference.embycl.domain.model.download

import app.deference.embycl.domain.model.plugin.PluginId

/**
 * An in-memory account snapshot, supplied afresh for each resolution/transfer.
 * Never persist this object. Its variants are intentionally neither data classes
 * nor serializable, and their [toString] hides every value. Compare by reference.
 */
sealed interface DownloadConnection {
    val serverId: String
    val userId: String

    /** An Emby account, reached at [baseUrl] with its access token. */
    class Emby(
        override val serverId: String,
        override val userId: String,
        val baseUrl: String,
        internal val accessToken: String,
    ) : DownloadConnection {
        init {
            require(serverId.isNotBlank() && userId.isNotBlank()) { "An account identity is required." }
            require(accessToken.isNotBlank() && accessToken.none { it == '\r' || it == '\n' }) {
                "A valid access token is required."
            }
        }

        override fun toString(): String = "DownloadConnection(redacted)"
    }

    /**
     * An account signed in through the plugin [pluginId]. [serverId] is the
     * namespaced id EmbyEx stores, not the plugin's own; the plugin knows the
     * account by [accountId].
     */
    class Plugin(
        override val serverId: String,
        override val userId: String,
        val pluginId: PluginId,
        internal val accountId: String,
    ) : DownloadConnection {
        init {
            require(serverId.isNotBlank() && userId.isNotBlank()) { "An account identity is required." }
            require(accountId.isNotBlank() && accountId.none { it.isISOControl() }) {
                "A valid plugin account id is required."
            }
        }

        override fun toString(): String = "DownloadConnection(redacted)"
    }
}
