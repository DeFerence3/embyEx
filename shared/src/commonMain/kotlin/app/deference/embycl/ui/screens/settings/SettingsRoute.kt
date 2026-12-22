package app.deference.embycl.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deference.embycl.ui.core.LocalNavigator
import app.deference.embycl.ui.core.nav.Navigator
import app.deference.embycl.ui.core.update.AppUpdateVM
import app.deference.embycl.ui.screens.settings.about.offersNewVersion
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsRoute() {
    val navigator = LocalNavigator.current
    val viewModel = koinViewModel<SettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updateViewModel = koinInject<AppUpdateVM>()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val openPage = (navigator.backStack.lastOrNull() as? SettingsPageScreen)?.page
    val besidePage = isShownBesidePane()
    // Two panes never leave the detail pane empty: the first category opens beside the list.
    val detailPaneEmpty = besidePage && navigator.backStack.lastOrNull() == SettingsScreen
    val firstPage = state.pages.firstOrNull()
    LaunchedEffect(detailPaneEmpty, firstPage) {
        if (detailPaneEmpty && firstPage != null) {
            navigator.goTo(destination = SettingsPageScreen(page = firstPage))
        }
    }
    SettingsScreenContent(
        state = state,
        updateAvailable = updateState.update.offersNewVersion,
        selectedPage = if (besidePage) openPage else null,
        onAction = viewModel::onAction,
        onPageClick = { page -> navigator.openSettingsPage(page = page) },
        onBack = { navigator.leave(destination = SettingsScreen) },
    )
}

/** Beside the list, a page replaces the open one instead of stacking on it. */
private fun Navigator.openSettingsPage(page: SettingsPage) {
    val destination = SettingsPageScreen(page = page)
    when (backStack.lastOrNull()) {
        destination -> Unit
        is SettingsPageScreen -> replaceTop(destination = destination)
        else -> goTo(destination = destination)
    }
}
