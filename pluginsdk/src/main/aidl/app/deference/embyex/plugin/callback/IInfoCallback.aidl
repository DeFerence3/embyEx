package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.PluginInfoParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives the plugin's description. The plugin calls exactly one method, once. */
oneway interface IInfoCallback {
    void onResult(in PluginInfoParcel info) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
