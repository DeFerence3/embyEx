package app.deference.embyex.plugin.model;

/** The signed-in user's state for one item. */
parcelable UserDataParcel {
    /** Resume position in milliseconds. 0 means none. */
    long positionMs = 0;
    boolean played = false;
    boolean favorite = false;
    /** -1 means unknown. */
    int playCount = -1;
    /** Milliseconds since the Unix epoch (UTC). 0 means unknown. */
    long lastPlayedAtMs = 0;
}
