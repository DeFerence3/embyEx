package app.deference.embycl.ui.screens.plugins.components

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.deference.embycl.ui.core.components.dialog.PlayerAlertDialog
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_cancel
import embyex.shared.generated.resources.plugins_switch_body
import embyex.shared.generated.resources.plugins_switch_confirm
import embyex.shared.generated.resources.plugins_switch_title
import org.jetbrains.compose.resources.stringResource

/** Signing in with a plugin replaces the active account on [serverName]. */
@Composable
internal fun AccountSwitchDialog(
    pluginName: String,
    serverName: String,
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
                    resource = Res.string.plugins_switch_title,
                    serverName,
                ),
            )
        },
        text = {
            Text(
                text = stringResource(
                    resource = Res.string.plugins_switch_body,
                    pluginName,
                    serverName,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmClick) {
                Text(
                    text = stringResource(
                        resource = Res.string.plugins_switch_confirm,
                        pluginName,
                    ),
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
