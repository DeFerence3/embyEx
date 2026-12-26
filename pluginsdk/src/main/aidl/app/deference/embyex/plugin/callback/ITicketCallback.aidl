package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.StreamTicketParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives access to one file. The plugin calls exactly one method, once. */
oneway interface ITicketCallback {
    void onResult(in StreamTicketParcel ticket) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
