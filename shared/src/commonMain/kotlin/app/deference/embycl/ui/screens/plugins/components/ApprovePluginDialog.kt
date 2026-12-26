package app.deference.embycl.ui.screens.plugins.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginStatus
import app.deference.embycl.ui.core.components.dialog.PlayerAlertDialog
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_cancel
import embyex.shared.generated.resources.plugins_review_body
import embyex.shared.generated.resources.plugins_review_certificate
import embyex.shared.generated.resources.plugins_review_key_changed
import embyex.shared.generated.resources.plugins_review_package
import embyex.shared.generated.resources.plugins_review_title
import embyex.shared.generated.resources.plugins_review_trust
import embyex.shared.generated.resources.plugins_review_version
import org.jetbrains.compose.resources.stringResource

/**
 * Shows what the user is about to trust: the package and the signing
 * certificate's fingerprint. Trusting pins exactly the fingerprint shown here.
 */
@Composable
internal fun ApprovePluginDialog(
    plugin: Plugin,
    onApproveClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlayerAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(
                text = stringResource(
                    resource = Res.string.plugins_review_title,
                    plugin.name,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(state = rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(space = 16.dp),
            ) {
                if (plugin.status == PluginStatus.SignatureChanged) {
                    Text(
                        text = stringResource(
                            resource = Res.string.plugins_review_key_changed,
                            plugin.name,
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = stringResource(
                        resource = Res.string.plugins_review_body,
                        plugin.name,
                    ),
                )
                PluginDetail(
                    label = stringResource(resource = Res.string.plugins_review_package),
                    value = plugin.id.packageName,
                )
                plugin.versionName?.let { version ->
                    PluginDetail(
                        label = stringResource(resource = Res.string.plugins_review_version),
                        value = version,
                    )
                }
                plugin.certificateSha256?.let { fingerprint ->
                    PluginDetail(
                        label = stringResource(resource = Res.string.plugins_review_certificate),
                        value = fingerprint,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onApproveClick,
                enabled = plugin.certificateSha256 != null,
            ) {
                Text(text = stringResource(resource = Res.string.plugins_review_trust))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(resource = Res.string.plugins_cancel))
            }
        },
    )
}

@Composable
private fun PluginDetail(
    label: String,
    value: String,
    fontFamily: FontFamily? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = fontFamily,
            )
        }
    }
}
