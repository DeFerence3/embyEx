package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.ServerSummaryParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives server details. The plugin calls exactly one method, once. */
oneway interface IServerCallback {
    void onResult(in ServerSummaryParcel server) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
