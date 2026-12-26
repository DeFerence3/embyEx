package app.deference.embycl.ui.screens.plugins.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.deference.embycl.ui.core.components.dialog.PlayerAlertDialog
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_cancel
import embyex.shared.generated.resources.plugins_remove_body
import embyex.shared.generated.resources.plugins_remove_title
import embyex.shared.generated.resources.plugins_remove_trust
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RemoveTrustDialog(
    pluginName: String,
    onConfirmClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlayerAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(
                text = stringResource(
                    resource = Res.string.plugins_remove_title,
                    pluginName,
                ),
            )
        },
        text = {
            Text(
                text = stringResource(
                    resource = Res.string.plugins_remove_body,
                    pluginName,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmClick) {
                Text(
                    text = stringResource(resource = Res.string.plugins_remove_trust),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(resource = Res.string.plugins_cancel))
            }
        },
    )
}
