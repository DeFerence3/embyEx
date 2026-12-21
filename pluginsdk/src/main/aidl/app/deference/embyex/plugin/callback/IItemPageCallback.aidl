package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.ItemPageParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives one page of items. The plugin calls exactly one method, once. */
oneway interface IItemPageCallback {
    void onResult(in ItemPageParcel page) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
