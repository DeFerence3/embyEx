package app.deference.embcl

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.deference.coreui.LocalKeyShortcutManager
import app.deference.coreui.keyboard.KeyShortcutManager
import app.deference.embycl.EmbyExApp
import app.deference.embycl.core.session.Session
import app.deference.embycl.core.utils.Log
import app.deference.embycl.theme.EmbympvTheme
import app.deference.embycl.ui.core.LocalDeviceConfiguration
import app.deference.embycl.ui.core.SettingsPreferences
import app.deference.embycl.ui.core.adaptive.provideDeviceConfiguration
import app.deference.embycl.ui.core.isAppInDarkTheme
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent

// The navigation bar scrims enableEdgeToEdge() uses by default.
private val LightNavigationBarScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkNavigationBarScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

/** [isAppInDarkTheme] outside composition, with the system's mode read from [resources]. */
private fun isAppInDarkMode(resources: Resources): Boolean = SettingsPreferences.themeMode.isDark(
	systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES,
)

class MainActivity : ComponentActivity() {
	private val keyShortcutManager = KeyShortcutManager()
	private val consumedKeys = mutableSetOf<Pair<Int, Int>>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableAppEdgeToEdge()
		setContent {
			val keyShortcutManager = remember { keyShortcutManager }
			val darkTheme = isAppInDarkTheme()
			// A theme picked in the app is no configuration change, so the bars are set again here.
			LaunchedEffect(darkTheme) { enableAppEdgeToEdge() }
			EmbympvTheme(darkTheme = darkTheme) {
				CompositionLocalProvider(
					LocalKeyShortcutManager provides keyShortcutManager,
					LocalDeviceConfiguration provides provideDeviceConfiguration()
				) {
					val isLoggedIn by Session.isLoggedInState.collectAsState()
					EmbyExApp(isLoggedIn)
				}
			}
		}
	}
	
	/**
	 * Edge to edge, with bars that follow the app's theme rather than the system's.
	 * androidx re-runs the first call's styles on every configuration change, so
	 * the styles read the theme each time they run instead of capturing it.
	 */
	private fun enableAppEdgeToEdge() {
		enableEdgeToEdge(
			statusBarStyle = SystemBarStyle.auto(
				lightScrim = Color.TRANSPARENT,
				darkScrim = Color.TRANSPARENT,
				detectDarkMode = ::isAppInDarkMode,
			),
			navigationBarStyle = SystemBarStyle.auto(
				lightScrim = LightNavigationBarScrim,
				darkScrim = DarkNavigationBarScrim,
				detectDarkMode = ::isAppInDarkMode,
			),
		)
	}

	@SuppressLint("RestrictedApi")
	override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
		val keyId = event.deviceId to event.keyCode
		val handled = when (event.action) {
			AndroidKeyEvent.ACTION_DOWN -> {
				// A fresh press starts a new sequence.
				// Also clears stale tracking if an earlier key-up was missed.
				if (event.repeatCount == 0) {
					consumedKeys.remove(keyId)
				}
				
				val processed = keyShortcutManager.processKeyEvent(
					ComposeKeyEvent(event)
				)
				
				if (processed) {
					consumedKeys.add(keyId)
					Log.i("MainActivity"){ "DispatchEvent---> $event" }
				}
				
				// Once consumed, keep consuming this press sequence.
				// For example, the shortcut may navigate away and unregister
				// itself while the key is still held down.
				keyId in consumedKeys
			}
			
			AndroidKeyEvent.ACTION_UP -> {
				// Consume the release if we consumed this key's press.
				// remove() also clears its tracking entry.
				consumedKeys.remove(keyId)
			}
			
			else -> false
		}
		
		return handled || super.dispatchKeyEvent(event)
		// Essential: allow normal typing, focus navigation, etc.
	}
	
	override fun onWindowFocusChanged(hasFocus: Boolean) {
		super.onWindowFocusChanged(hasFocus)
		if (!hasFocus) {
			consumedKeys.clear()
		}
	}
	
	override fun onPause() {
		consumedKeys.clear()
		super.onPause()
	}
}

