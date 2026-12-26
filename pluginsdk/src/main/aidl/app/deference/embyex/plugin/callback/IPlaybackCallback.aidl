package app.deference.embyex.plugin.callback;

import app.deference.embyex.plugin.model.PlaybackInfoParcel;
import app.deference.embyex.plugin.model.PluginErrorParcel;

/** Receives how to play an item. The plugin calls exactly one method, once. */
oneway interface IPlaybackCallback {
    void onResult(in PlaybackInfoParcel info) = 0;
    void onError(in PluginErrorParcel error) = 1;
}
