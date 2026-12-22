package app.deference.embycl.ui.screens.settings.playback

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.screens.settings.PlayerSettings
import app.deference.embycl.ui.screens.settings.components.SettingsPageScaffold
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_page_playback
import org.jetbrains.compose.resources.stringResource

/**
 * Settings › Playback: the platform's player settings. Listed only where the
 * platform has some. [onBack] is null beside the Settings list.
 */
@Composable
internal fun PlaybackSettingsRoute(onBack: (() -> Unit)?) {
    SettingsPageScaffold(
        title = stringResource(resource = Res.string.settings_page_playback),
        onBack = onBack,
    ) {
        PlayerSettings()
    }
}
