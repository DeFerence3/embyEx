package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.model.HeaderParcel;

/**
 * Short-lived access to one HTTP(S) resource. EmbyEx never stores tickets
 * and never logs the URL or headers.
 */
parcelable StreamTicketParcel {
    String url;
    @nullable HeaderParcel[] headers;
    /** Milliseconds since the Unix epoch (UTC). 0 means no known expiry. */
    long expiresAtMs = 0;
}
