package app.deference.embycl.ui.screens.plugins.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_notice_dismiss
import org.jetbrains.compose.resources.stringResource

/** A failed action, announced to screen readers and kept until dismissed. */
@Composable
internal fun PluginsNoticeCard(
    message: String,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(
                start = 18.dp,
                end = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(vertical = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton(onClick = onDismissClick) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(resource = Res.string.plugins_notice_dismiss),
                )
            }
        }
    }
}
