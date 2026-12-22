package app.deference.embycl.ui.screens.settings.home

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.Screen
import app.deference.embycl.ui.core.LocalNavigator
import kotlinx.serialization.Serializable

/**
 * Edit Home opened from Home. It carries no list-detail metadata, so it always
 * fills the window; Settings opens the same route as one of its pages.
 */
@Serializable
data object HomeLayoutSettingsScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        HomeLayoutSettingsRoute(onBack = navigator::goBack)
    }
}
