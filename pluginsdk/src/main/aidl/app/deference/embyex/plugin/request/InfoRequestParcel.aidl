package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.getInfo. */
parcelable InfoRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
}
