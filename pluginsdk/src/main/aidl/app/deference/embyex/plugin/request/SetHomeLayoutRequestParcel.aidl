package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.setHomeLayout. */
parcelable SetHomeLayoutRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    /** Opaque to the plugin. Store it unchanged. */
    String layout;
}
