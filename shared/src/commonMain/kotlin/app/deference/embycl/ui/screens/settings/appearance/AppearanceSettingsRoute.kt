package app.deference.embycl.ui.screens.settings.appearance

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.core.SettingsPreferences
import app.deference.embycl.ui.screens.settings.hasTitleBarSetting

/**
 * Settings › Appearance. The theme and toggles are app-wide preferences that recompose
 * whatever reads them, so this page needs no ViewModel of its own.
 * [onBack] is null while it is shown beside the Settings list.
 */
@Composable
internal fun AppearanceSettingsRoute(onBack: (() -> Unit)?) {
    AppearanceSettingsContent(
        themeMode = SettingsPreferences.themeMode,
        bannersShown = SettingsPreferences.bannerEnabled,
        titleBarShown = if (hasTitleBarSetting) SettingsPreferences.titleBarEnabled else null,
        onThemeModeChange = SettingsPreferences::updateThemeMode,
        onBannersShownChange = SettingsPreferences::setBanner,
        onTitleBarShownChange = SettingsPreferences::setTitleBar,
        onBack = onBack,
    )
}
