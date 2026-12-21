package app.deference.embyex.plugin.model;

/** EmbyEx's Home layout as stored by the server. The plugin stores it unchanged. */
parcelable HomeLayoutParcel {
    /** Opaque to the plugin. null means nothing is stored. */
    @nullable String layout;
}
