package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.getLibraries. */
parcelable LibrariesRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
}
