package app.deference.embycl.ui.screens.plugins

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.deference.embycl.data.repository.plugin.PluginSetupIntents
import app.deference.embycl.domain.model.plugin.PluginId

/** Starts the plugin's setup activity for a result, with an explicit intent. */
@Composable
internal actual fun rememberPluginSignInLauncher(
    onResult: (pluginId: PluginId, outcome: PluginSignInOutcome) -> Unit,
): PluginSignInLauncher {
    val currentOnResult by rememberUpdatedState(newValue = onResult)
    // The package of the plugin whose screen is open. Saved, so a result that
    // arrives after the activity was recreated still names its plugin.
    var openPlugin by rememberSaveable { mutableStateOf<String?>(value = null) }
    val activityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val packageName = openPlugin ?: return@rememberLauncherForActivityResult
        openPlugin = null
        val accountId = PluginSetupIntents.accountId(
            resultCode = result.resultCode,
            data = result.data,
        )
        currentOnResult(
            PluginId(packageName = packageName),
            accountId?.let { PluginSignInOutcome.SignedIn(accountId = it) } ?: PluginSignInOutcome.Cancelled,
        )
    }
    return remember(activityLauncher) {
        PluginSignInLauncher { screen ->
            val intent = PluginSetupIntents.intent(screen = screen)
            if (intent == null) {
                currentOnResult(
                    screen.pluginId,
                    PluginSignInOutcome.CouldNotOpen,
                )
                return@PluginSignInLauncher
            }
            openPlugin = screen.pluginId.packageName
            try {
                activityLauncher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                openPlugin = null
                currentOnResult(
                    screen.pluginId,
                    PluginSignInOutcome.CouldNotOpen,
                )
            }
        }
    }
}
