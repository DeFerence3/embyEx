package app.deference.embycl.ui.screens.settings.appearance

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.deference.embycl.ui.screens.settings.components.SettingsPageScaffold
import app.deference.embycl.ui.screens.settings.components.SettingsToggle
import app.deference.embycl.ui.screens.settings.components.SettingsToggleSection
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_banners
import embyex.shared.generated.resources.settings_banners_description
import embyex.shared.generated.resources.settings_page_appearance
import embyex.shared.generated.resources.settings_title_bar
import embyex.shared.generated.resources.settings_title_bar_description
import org.jetbrains.compose.resources.stringResource

/** [titleBarShown] is null where the platform draws no title bar of its own. */
@Composable
internal fun AppearanceSettingsContent(
    bannersShown: Boolean,
    titleBarShown: Boolean?,
    onBannersShownChange: (Boolean) -> Unit,
    onTitleBarShownChange: (Boolean) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val banners = SettingsToggle(
        title = stringResource(resource = Res.string.settings_banners),
        description = stringResource(resource = Res.string.settings_banners_description),
        checked = bannersShown,
        onCheckedChange = onBannersShownChange,
    )
    val titleBar = titleBarShown?.let { checked ->
        SettingsToggle(
            title = stringResource(resource = Res.string.settings_title_bar),
            description = stringResource(resource = Res.string.settings_title_bar_description),
            checked = checked,
            onCheckedChange = onTitleBarShownChange,
        )
    }
    SettingsPageScaffold(
        title = stringResource(resource = Res.string.settings_page_appearance),
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsToggleSection(toggles = listOfNotNull(banners, titleBar))
    }
}
