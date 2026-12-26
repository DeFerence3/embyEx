package app.deference.embycl.ui.screens.settings.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.deference.embycl.domain.model.update.AppUpdate
import app.deference.embycl.domain.model.update.CurrentBuildRelease
import app.deference.embycl.ui.core.components.ItemPosition
import app.deference.embycl.ui.screens.settings.about.components.CurrentBuildChangelogDialog
import app.deference.embycl.ui.screens.settings.components.SettingsPageScaffold
import app.deference.embycl.ui.screens.settings.components.SettingsToggle
import app.deference.embycl.ui.screens.settings.components.SettingsToggleSection
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_about_changelog
import embyex.shared.generated.resources.settings_about_release_page
import embyex.shared.generated.resources.settings_beta_updates
import embyex.shared.generated.resources.settings_beta_updates_description
import embyex.shared.generated.resources.settings_page_about
import org.jetbrains.compose.resources.stringResource

/** [betaUpdates] is null where the platform's updater has no beta channel. */
@Composable
internal fun AboutSettingsContent(
    state: AboutSettingsState,
    update: AppUpdate,
    betaUpdates: Boolean?,
    onAction: (AboutSettingsAction) -> Unit,
    onCheckForUpdatesClick: () -> Unit,
    onBetaUpdatesChange: (Boolean) -> Unit,
    onReleasePageClick: () -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val changelog = state.changelog
    if (state.changelogVisible && changelog != null) {
        CurrentBuildChangelogDialog(
            tag = CurrentBuildRelease.tag,
            changelog = changelog,
            onRetryClick = { onAction(AboutSettingsAction.RetryChangelog) },
            onReleasePageClick = onReleasePageClick,
            onDismiss = { onAction(AboutSettingsAction.DismissChangelog) },
        )
    }
    SettingsPageScaffold(
        title = stringResource(resource = Res.string.settings_page_about),
        onBack = onBack,
        modifier = modifier,
    ) {
        FilledTonalButton(
            onClick = onCheckForUpdatesClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            enabled = update != AppUpdate.Checking,
        ) {
            Text(text = stringResource(resource = update.buttonLabel()))
        }
        if (betaUpdates != null) {
            SettingsToggleSection(
                toggles = listOf(
                    SettingsToggle(
                        title = stringResource(resource = Res.string.settings_beta_updates),
                        description = stringResource(resource = Res.string.settings_beta_updates_description),
                        checked = betaUpdates,
                        onCheckedChange = onBetaUpdatesChange,
                    ),
                ),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(space = 3.dp)) {
            AboutLink(
                title = stringResource(resource = Res.string.settings_about_changelog),
                shape = ItemPosition.Top.shape,
                onClick = { onAction(AboutSettingsAction.OpenChangelog) },
            )
            AboutLink(
                title = stringResource(resource = Res.string.settings_about_release_page),
                shape = ItemPosition.Bottom.shape,
                onClick = onReleasePageClick,
                leavesApp = true,
            )
        }
    }
}

/** [leavesApp] adds the external-link mark for pages that open in the browser. */
@Composable
private fun AboutLink(
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    leavesApp: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(all = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(weight = 1f),
                style = MaterialTheme.typography.titleMedium,
            )
            if (leavesApp) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
