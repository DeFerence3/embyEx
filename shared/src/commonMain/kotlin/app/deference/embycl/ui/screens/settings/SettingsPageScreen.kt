package app.deference.embycl.ui.screens.settings

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.Screen
import app.deference.embycl.ui.core.LocalNavigator
import app.deference.embycl.ui.screens.plugins.PluginsRoute
import app.deference.embycl.ui.screens.settings.about.AboutSettingsRoute
import app.deference.embycl.ui.screens.settings.appearance.AppearanceSettingsRoute
import app.deference.embycl.ui.screens.settings.home.HomeLayoutSettingsRoute
import app.deference.embycl.ui.screens.settings.playback.PlaybackSettingsRoute
import app.deference.embycl.ui.screens.settings.server.ServerSettingsRoute
import kotlinx.serialization.Serializable

/**
 * A Settings category opened from the Settings list. It is the list's detail
 * entry, so wide windows show it beside the list; each page keeps its own
 * route and ViewModel, scoped to this entry.
 */
@Serializable
data class SettingsPageScreen(
    val page: SettingsPage,
) : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val onBack = settingsPageBack(onBack = navigator::goBack)
        when (page) {
            SettingsPage.HOME -> HomeLayoutSettingsRoute(onBack = onBack)
            SettingsPage.PLUGINS -> PluginsRoute(onBack = onBack)
            SettingsPage.PLAYBACK -> PlaybackSettingsRoute(onBack = onBack)
            SettingsPage.APPEARANCE -> AppearanceSettingsRoute(onBack = onBack)
            SettingsPage.SERVER -> ServerSettingsRoute(onBack = onBack)
            SettingsPage.ABOUT -> AboutSettingsRoute(onBack = onBack)
        }
    }
    override val metadata: Map<String, Any>
        get() = settingsDetailPane()
}
