package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.getUserData. */
parcelable UserDataRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String itemId;
}
