package app.deference.embyex.plugin.request;

import app.deference.embyex.plugin.enums.ArtworkKindParcel;
import app.deference.embyex.plugin.enums.TransferKindParcel;

/** Input of IMediaPlugin.resolveTransfer. */
parcelable TransferRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    TransferKindParcel kind = TransferKindParcel.MEDIA;
    String itemId;
    /** Set for MEDIA and SUBTITLE. */
    @nullable String mediaSourceId;
    /** Set only for SUBTITLE. */
    int streamIndex = -1;
    /** Used only for ARTWORK. */
    ArtworkKindParcel artworkKind = ArtworkKindParcel.PRIMARY;
}
