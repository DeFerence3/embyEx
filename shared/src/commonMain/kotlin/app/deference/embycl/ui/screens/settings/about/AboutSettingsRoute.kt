package app.deference.embycl.ui.screens.settings.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.deference.embycl.domain.model.update.CurrentBuildRelease
import app.deference.embycl.ui.core.LocalKoasty
import app.deference.embycl.ui.core.SettingsPreferences
import app.deference.embycl.ui.core.update.AppUpdateAction
import app.deference.embycl.ui.core.update.AppUpdateVM
import app.deference.embycl.ui.screens.settings.hasUpdateChannelSetting
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_release_page_failed
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Settings › About: updates and release notes. The app-wide updater owns the
 * update check and shows its dialog; this page starts it. [onBack] is null
 * while the page is shown beside the Settings list.
 */
@Composable
internal fun AboutSettingsRoute(onBack: (() -> Unit)?) {
    val viewModel = koinViewModel<AboutSettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updater = koinInject<AppUpdateVM>()
    val updateState by updater.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val koasty = LocalKoasty.current
    val openFailed = stringResource(resource = Res.string.settings_release_page_failed)
    AboutSettingsContent(
        state = state,
        update = updateState.update,
        betaUpdates = if (hasUpdateChannelSetting) SettingsPreferences.betaUpdatesEnabled else null,
        onAction = viewModel::onAction,
        onCheckForUpdatesClick = { updater.onAction(action = AppUpdateAction.CheckForUpdates()) },
        onBetaUpdatesChange = { enabled ->
            SettingsPreferences.setBetaUpdates(value = enabled)
            if (enabled) updater.onAction(action = AppUpdateAction.CheckForUpdates())
        },
        onReleasePageClick = {
            try {
                uriHandler.openUri(uri = CurrentBuildRelease.pageUrl)
            } catch (_: Exception) {
                koasty.show(openFailed)
            }
        },
        onBack = onBack,
    )
}
