package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.resolvePlayback. */
parcelable PlaybackRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String itemId;
    /** null lets the plugin choose. */
    @nullable String mediaSourceId;
    /** Milliseconds. */
    long startPositionMs = 0;
}
