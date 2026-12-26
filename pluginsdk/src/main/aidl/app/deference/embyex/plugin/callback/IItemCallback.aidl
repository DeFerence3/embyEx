package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.MediaItemParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives one item with full details. The plugin calls exactly one method, once. */
oneway interface IItemCallback {
    void onResult(in MediaItemParcel item) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
