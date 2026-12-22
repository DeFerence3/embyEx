package app.deference.embycl.ui.screens.plugins.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginStatus
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_busy
import embyex.shared.generated.resources.plugins_remove_trust
import embyex.shared.generated.resources.plugins_review
import embyex.shared.generated.resources.plugins_sign_in
import org.jetbrains.compose.resources.stringResource

/**
 * One plugin with the actions its status allows. [isBusy] marks the plugin
 * whose action is running; [actionsEnabled] is false while any action runs.
 */
@Composable
internal fun PluginCard(
    plugin: Plugin,
    shape: Shape,
    isBusy: Boolean,
    actionsEnabled: Boolean,
    onReviewClick: () -> Unit,
    onSignInClick: () -> Unit,
    onRemoveTrustClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(all = 18.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
            ) {
                PluginDescription(
                    plugin = plugin,
                    modifier = Modifier.weight(weight = 1f),
                )
                if (isBusy) {
                    val busyDescription = stringResource(
                        resource = Res.string.plugins_busy,
                        plugin.name,
                    )
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(size = 24.dp)
                            .semantics { contentDescription = busyDescription },
                        strokeWidth = 2.dp,
                    )
                }
            }
            PluginActions(
                status = plugin.status,
                enabled = actionsEnabled,
                onReviewClick = onReviewClick,
                onSignInClick = onSignInClick,
                onRemoveTrustClick = onRemoveTrustClick,
            )
        }
    }
}

@Composable
private fun PluginDescription(
    plugin: Plugin,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
    ) {
        Text(
            text = plugin.name,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = plugin.id.packageName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        plugin.status.explanation()?.let { explanation ->
            Text(
                text = stringResource(resource = explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = if (plugin.status == PluginStatus.SignatureChanged) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

/** Nothing for plugins EmbyEx can't use. */
@Composable
private fun PluginActions(
    status: PluginStatus,
    enabled: Boolean,
    onReviewClick: () -> Unit,
    onSignInClick: () -> Unit,
    onRemoveTrustClick: () -> Unit,
) {
    if (status is PluginStatus.Incompatible) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = 8.dp,
            alignment = Alignment.End,
        ),
    ) {
        when (status) {
            PluginStatus.NeedsApproval, PluginStatus.SignatureChanged -> FilledTonalButton(
                onClick = onReviewClick,
                enabled = enabled,
            ) {
                Text(text = stringResource(resource = Res.string.plugins_review))
            }
            PluginStatus.Approved -> {
                TextButton(
                    onClick = onRemoveTrustClick,
                    enabled = enabled,
                ) {
                    Text(text = stringResource(resource = Res.string.plugins_remove_trust))
                }
                Button(
                    onClick = onSignInClick,
                    enabled = enabled,
                ) {
                    Text(text = stringResource(resource = Res.string.plugins_sign_in))
                }
            }
            PluginStatus.NotInstalled -> TextButton(
                onClick = onRemoveTrustClick,
                enabled = enabled,
            ) {
                Text(text = stringResource(resource = Res.string.plugins_remove_trust))
            }
            is PluginStatus.Incompatible -> Unit
        }
    }
}
