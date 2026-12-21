package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.UserDataParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives the user's state for one item. The plugin calls exactly one method, once. */
oneway interface IUserDataCallback {
    void onResult(in UserDataParcel userData) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
