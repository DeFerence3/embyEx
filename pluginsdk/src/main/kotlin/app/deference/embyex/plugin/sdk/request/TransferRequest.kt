package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.model.ArtworkKind

/** Input of resolveTransfer: access to one file EmbyEx downloads for offline use. */
public sealed interface TransferRequest {
    public val accountId: String
    public val itemId: String

    /** The media file of a source. */
    public data class Media(
        override val accountId: String,
        override val itemId: String,
        public val mediaSourceId: String? = null,
    ) : TransferRequest

    /** One external subtitle stream. */
    public data class Subtitle(
        override val accountId: String,
        override val itemId: String,
        public val streamIndex: Int,
        public val mediaSourceId: String? = null,
    ) : TransferRequest

    /** One image of the item. */
    public data class Artwork(
        override val accountId: String,
        override val itemId: String,
        public val kind: ArtworkKind,
    ) : TransferRequest
}
