package app.deference.embycl.ui.core

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable

/**
 * The colors the app draws with. [System] follows the platform's dark mode.
 * [storedValue] is what the preferences keep; it must not change.
 */
enum class ThemeMode(internal val storedValue: String) {
    Light(storedValue = "light"),
    Dark(storedValue = "dark"),
    System(storedValue = "system"),
    ;

    /** Whether to draw dark colors while the platform's dark mode is [systemDark]. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        Light -> false
        Dark -> true
        System -> systemDark
    }

    internal companion object {
        /** A missing or unknown value, from an older or newer app version, means [System]. */
        fun fromStoredValue(value: String?): ThemeMode =
            entries.firstOrNull { it.storedValue == value } ?: System
    }
}

/**
 * Whether the app draws dark colors: the saved [ThemeMode], or the platform's
 * dark mode under [ThemeMode.System]. Use it in place of [isSystemInDarkTheme].
 */
@Composable
fun isAppInDarkTheme(): Boolean = SettingsPreferences.themeMode.isDark(
    systemDark = isSystemInDarkTheme(),
)
