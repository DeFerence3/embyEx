package app.deference.embycl.ui.screens.plugins

import androidx.compose.runtime.Composable
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginSignInScreen

/** Opens a plugin's own sign-in screen. Each platform opens it its own way. */
fun interface PluginSignInLauncher {
    fun launch(screen: PluginSignInScreen)
}

/**
 * A launcher whose result arrives in [onResult] with the plugin it was opened
 * for, also after the platform recreated the screen while the plugin's screen
 * was open. Platforms without a plugin host report
 * [PluginSignInOutcome.CouldNotOpen].
 */
@Composable
internal expect fun rememberPluginSignInLauncher(
    onResult: (pluginId: PluginId, outcome: PluginSignInOutcome) -> Unit,
): PluginSignInLauncher
