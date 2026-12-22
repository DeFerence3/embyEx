package app.deference.embycl.ui.screens.plugins

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Plugins page, for the standalone screen and the Settings page alike.
 * [onBack] is null while it is shown beside the Settings list.
 */
@Composable
internal fun PluginsRoute(onBack: (() -> Unit)?) {
    val viewModel = koinViewModel<PluginsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val launcher = rememberPluginSignInLauncher { pluginId, outcome ->
        viewModel.onAction(
            action = PluginsAction.SignInScreenClosed(
                id = pluginId,
                outcome = outcome,
            ),
        )
    }
    val signInScreen = state.signInScreen
    LaunchedEffect(signInScreen) {
        if (signInScreen != null) {
            launcher.launch(screen = signInScreen)
            viewModel.onAction(action = PluginsAction.SignInScreenOpened)
        }
    }
    PluginsScreenContent(
        state = state,
        onAction = viewModel::onAction,
        onBack = onBack,
    )
}
