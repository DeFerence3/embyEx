package app.deference.embycl.ui.screens.plugins

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.Screen
import app.deference.embycl.ui.core.LocalNavigator
import kotlinx.serialization.Serializable

/**
 * The Plugins page opened outside Settings, such as from the sign-in screen.
 * It carries no list-detail metadata, so it always fills the window.
 */
@Serializable
data object PluginsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        PluginsRoute(onBack = navigator::goBack)
    }
}
