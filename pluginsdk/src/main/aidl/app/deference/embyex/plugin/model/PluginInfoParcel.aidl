package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.PluginCapabilityParcel;

/** Describes a plugin. Built by the SDK from MediaPluginService properties. */
parcelable PluginInfoParcel {
    /** The contract version the plugin was built against. */
    int apiVersion = 0;
    String displayName;
    @nullable String versionName;
    @nullable PluginCapabilityParcel[] capabilities;
}
