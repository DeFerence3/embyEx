package app.deference.embycl.ui.screens.settings.about.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.components.dialog.PlayerAlertDialog
import app.deference.embycl.ui.core.markdown.MarkDownPage
import app.deference.embycl.ui.screens.settings.about.ChangelogState
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_about_release_page
import embyex.shared.generated.resources.settings_changelog_close
import embyex.shared.generated.resources.settings_changelog_empty
import embyex.shared.generated.resources.settings_changelog_failed
import embyex.shared.generated.resources.settings_changelog_loading
import embyex.shared.generated.resources.settings_changelog_retry
import embyex.shared.generated.resources.settings_changelog_title
import org.jetbrains.compose.resources.stringResource

/** The release notes of the build that is running, [tag]. */
@Composable
internal fun CurrentBuildChangelogDialog(
    tag: String,
    changelog: ChangelogState,
    onRetryClick: () -> Unit,
    onReleasePageClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlayerAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
            )
        },
        title = {
            Text(
                text = stringResource(
                    resource = Res.string.settings_changelog_title,
                    tag,
                ),
            )
        },
        text = {
            when (changelog) {
                ChangelogState.Loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(size = 24.dp),
                        strokeWidth = 2.dp,
                    )
                    Text(text = stringResource(resource = Res.string.settings_changelog_loading))
                }
                is ChangelogState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                    Text(text = changelog.reason ?: stringResource(resource = Res.string.settings_changelog_failed))
                    TextButton(onClick = onRetryClick) {
                        Text(text = stringResource(resource = Res.string.settings_changelog_retry))
                    }
                }
                is ChangelogState.Loaded -> if (changelog.notes.isBlank()) {
                    Text(text = stringResource(resource = Res.string.settings_changelog_empty))
                } else {
                    MarkDownPage(
                        markdown = changelog.notes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onReleasePageClick) {
                Text(text = stringResource(resource = Res.string.settings_about_release_page))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(resource = Res.string.settings_changelog_close))
            }
        },
    )
}
