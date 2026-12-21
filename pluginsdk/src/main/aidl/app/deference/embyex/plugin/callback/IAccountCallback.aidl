package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.AccountStateParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives an account's state. The plugin calls exactly one method, once. */
oneway interface IAccountCallback {
    void onResult(in AccountStateParcel state) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
