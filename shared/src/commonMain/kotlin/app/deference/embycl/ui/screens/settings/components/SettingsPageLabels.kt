package app.deference.embycl.ui.screens.settings.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.ui.graphics.vector.ImageVector
import app.deference.embycl.ui.screens.settings.SettingsPage
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_title
import embyex.shared.generated.resources.settings_home
import embyex.shared.generated.resources.settings_page_about
import embyex.shared.generated.resources.settings_page_appearance
import embyex.shared.generated.resources.settings_page_playback
import embyex.shared.generated.resources.settings_page_server
import org.jetbrains.compose.resources.StringResource

internal fun SettingsPage.title(): StringResource = when (this) {
    SettingsPage.HOME -> Res.string.settings_home
    SettingsPage.PLUGINS -> Res.string.plugins_title
    SettingsPage.PLAYBACK -> Res.string.settings_page_playback
    SettingsPage.APPEARANCE -> Res.string.settings_page_appearance
    SettingsPage.SERVER -> Res.string.settings_page_server
    SettingsPage.ABOUT -> Res.string.settings_page_about
}

internal fun SettingsPage.icon(): ImageVector = when (this) {
    SettingsPage.HOME -> Icons.Outlined.Home
    SettingsPage.PLUGINS -> Icons.Outlined.Extension
    SettingsPage.PLAYBACK -> Icons.Outlined.PlayCircle
    SettingsPage.APPEARANCE -> Icons.Outlined.Palette
    SettingsPage.SERVER -> Icons.Outlined.Dns
    SettingsPage.ABOUT -> Icons.Outlined.Info
}
