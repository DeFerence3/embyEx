package app.deference.embycl.domain.model.plugin

/**
 * A plugin's own sign-in screen, ready to open. Only the platform's sign-in
 * launcher reads [address]: on Android it is the flattened component name of
 * the plugin's setup activity.
 */
data class PluginSignInScreen(
    val pluginId: PluginId,
    val address: String,
)
