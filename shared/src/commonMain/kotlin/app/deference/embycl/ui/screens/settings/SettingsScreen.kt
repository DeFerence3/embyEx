package app.deference.embycl.ui.screens.settings

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.Screen
import kotlinx.serialization.Serializable

@Serializable
data object SettingsScreen : Screen {

	@Composable
	override fun Content() {
		SettingsRoute()
	}

	override val metadata: Map<String, Any>
		get() = settingsListPane()
}
