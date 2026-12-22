package app.deference.embycl.ui.screens.plugins

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import app.deference.embycl.domain.model.plugin.PluginId

/** No plugin host on this platform yet, so no sign-in screen can open. */
@Composable
internal actual fun rememberPluginSignInLauncher(
    onResult: (pluginId: PluginId, outcome: PluginSignInOutcome) -> Unit,
): PluginSignInLauncher {
    val currentOnResult by rememberUpdatedState(newValue = onResult)
    return remember {
        PluginSignInLauncher { screen ->
            currentOnResult(
                screen.pluginId,
                PluginSignInOutcome.CouldNotOpen,
            )
        }
    }
}
