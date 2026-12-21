package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives the outcome of a call that returns no data. The plugin calls exactly one method, once. */
oneway interface IStatusCallback {
    void onSuccess() = 0;
    void onError(in PluginErrorParcel error) = 1;
}
