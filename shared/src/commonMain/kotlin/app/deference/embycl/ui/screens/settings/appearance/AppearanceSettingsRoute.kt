package app.deference.embycl.ui.screens.settings.appearance

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.core.SettingsPreferences
import app.deference.embycl.ui.screens.settings.hasTitleBarSetting

/**
 * Settings › Appearance. The toggles are app-wide preferences that recompose
 * whatever reads them, so this page needs no ViewModel of its own.
 * [onBack] is null while it is shown beside the Settings list.
 */
@Composable
internal fun AppearanceSettingsRoute(onBack: (() -> Unit)?) {
    AppearanceSettingsContent(
        bannersShown = SettingsPreferences.bannerEnabled,
        titleBarShown = if (hasTitleBarSetting) SettingsPreferences.titleBarEnabled else null,
        onBannersShownChange = SettingsPreferences::setBanner,
        onTitleBarShownChange = SettingsPreferences::setTitleBar,
        onBack = onBack,
    )
}
