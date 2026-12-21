package app.deference.embyex.plugin.request;

import app.deference.embyex.plugin.enums.PlaybackEventParcel;

/** Input of IMediaPlugin.reportPlayback. */
parcelable PlaybackReportRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    /** From PlaybackInfoParcel. */
    @nullable String playSessionId;
    String itemId;
    @nullable String mediaSourceId;
    PlaybackEventParcel event = PlaybackEventParcel.STARTED;
    /** Milliseconds. */
    long positionMs = 0;
    boolean paused = false;
}
