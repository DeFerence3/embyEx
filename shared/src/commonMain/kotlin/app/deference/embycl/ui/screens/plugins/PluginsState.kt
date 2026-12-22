package app.deference.embycl.ui.screens.plugins

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginSignInScreen

data class PluginsState(
    val isLoading: Boolean = true,
    /** Listing plugins failed; [groups] is empty until a retry succeeds. */
    val loadFailed: Boolean = false,
    /** Empty after loading means no plugins are installed or remembered. */
    val groups: List<PluginGroup> = emptyList(),
    /** The plugin whose approval dialog is open, as it was when the dialog opened. */
    val review: Plugin? = null,
    /** The plugin whose "remove trust" confirmation is open. */
    val removal: Plugin? = null,
    /** The account replacement awaiting confirmation before a plugin sign-in. */
    val accountSwitch: PluginAccountSwitch? = null,
    /** A sign-in screen to open. The route opens it, then sends `SignInScreenOpened`. */
    val signInScreen: PluginSignInScreen? = null,
    /** The plugin with an action in progress; its buttons are disabled. */
    val busyPlugin: PluginId? = null,
    val notice: PluginsNotice? = null,
)
