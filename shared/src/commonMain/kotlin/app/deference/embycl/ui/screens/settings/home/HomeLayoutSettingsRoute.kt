package app.deference.embycl.ui.screens.settings.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deference.embycl.ui.screens.settings.home.components.HomeLayoutSettingsContent
import org.koin.compose.viewmodel.koinViewModel

/**
 * Settings › Edit Home: what Home shows, in which order, and how big its cards
 * are. [onBack] is null while it is shown beside the Settings list.
 */
@Composable
internal fun HomeLayoutSettingsRoute(onBack: (() -> Unit)?) {
    val viewModel = koinViewModel<HomeLayoutSettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeLayoutSettingsContent(
        state = state,
        onAction = viewModel::onAction,
        onBack = onBack,
    )
}
