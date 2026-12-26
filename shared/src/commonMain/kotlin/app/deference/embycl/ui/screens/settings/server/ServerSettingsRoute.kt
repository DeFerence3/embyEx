package app.deference.embycl.ui.screens.settings.server

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/** Settings › Server. [onBack] is null while it is shown beside the Settings list. */
@Composable
internal fun ServerSettingsRoute(onBack: (() -> Unit)?) {
    val viewModel = koinViewModel<ServerSettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    ServerSettingsContent(
        state = state,
        onAction = viewModel::onAction,
        onBack = onBack,
    )
}
