package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.search. */
parcelable SearchRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String term;
    int startIndex = 0;
    int limit = 50;
}
