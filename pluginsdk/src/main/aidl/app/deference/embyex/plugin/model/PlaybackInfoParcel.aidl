package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.model.StreamTicketParcel;

/** How to play an item. EmbyEx passes the session id back in playback reports. */
parcelable PlaybackInfoParcel {
    @nullable String playSessionId;
    @nullable String mediaSourceId;
    StreamTicketParcel stream;
}
