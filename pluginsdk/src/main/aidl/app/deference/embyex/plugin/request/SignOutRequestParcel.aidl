package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.signOut. */
parcelable SignOutRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
}
