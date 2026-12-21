package app.deference.embyex.plugin.model;

/** Server details for EmbyEx's server information screen. Every field is optional. */
parcelable ServerSummaryParcel {
    @nullable String name;
    @nullable String productName;
    @nullable String version;
    @nullable String operatingSystem;
    @nullable String localAddress;
    @nullable String remoteAddress;
}
