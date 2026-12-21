package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.getItem. */
parcelable ItemRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String itemId;
}
