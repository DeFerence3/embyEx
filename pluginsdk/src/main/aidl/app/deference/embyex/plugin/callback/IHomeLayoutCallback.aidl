package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.HomeLayoutParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives the stored Home layout. The plugin calls exactly one method, once. */
oneway interface IHomeLayoutCallback {
    void onResult(in HomeLayoutParcel layout) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
