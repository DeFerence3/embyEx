package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.verifyAccount. */
parcelable VerifyAccountRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
}
