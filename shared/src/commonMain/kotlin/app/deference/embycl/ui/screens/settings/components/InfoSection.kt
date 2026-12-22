package app.deference.embycl.ui.screens.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.LocalKoasty
import app.deference.embycl.ui.core.components.InfoHeader
import app.deference.embycl.ui.core.components.ItemPosition
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_info_loading
import embyex.shared.generated.resources.settings_info_retry
import embyex.shared.generated.resources.settings_open_in_browser
import embyex.shared.generated.resources.settings_open_link_failed
import org.jetbrains.compose.resources.stringResource

/**
 * Read-only details under a section title. With [onRefresh], the title gets a
 * refresh button and [error] a Retry button. Values are selectable; web
 * addresses get an "open in browser" button.
 */
@Composable
internal fun InfoSection(
    title: String,
    details: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    error: String? = null,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
    ) {
        InfoHeader(
            title = title,
            isLoading = isLoading,
            onRefresh = onRefresh,
        )
        if (isLoading) {
            Text(
                text = stringResource(resource = Res.string.settings_info_loading),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (error != null) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
            )
            if (onRefresh != null) {
                TextButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                ) {
                    Text(text = stringResource(resource = Res.string.settings_info_retry))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(space = 3.dp)) {
            details.forEachIndexed { index, (label, value) ->
                InfoCard(
                    label = label,
                    value = value,
                    shape = ItemPosition.of(
                        index = index,
                        lastIndex = details.lastIndex,
                    ).shape,
                )
            }
        }
    }
}

@Composable
private fun InfoCard(
    label: String,
    value: String,
    shape: Shape,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SelectionContainer(modifier = Modifier.weight(weight = 1f)) {
                Column(
                    modifier = Modifier.padding(all = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 5.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            if (value.startsWith(prefix = "http")) {
                OpenLinkButton(
                    address = value,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun OpenLinkButton(
    address: String,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val koasty = LocalKoasty.current
    val failedMessage = stringResource(
        resource = Res.string.settings_open_link_failed,
        address,
    )
    IconButton(
        modifier = modifier,
        onClick = {
            try {
                uriHandler.openUri(uri = address)
            } catch (_: Exception) {
                koasty.show(failedMessage)
            }
        },
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = stringResource(resource = Res.string.settings_open_in_browser),
        )
    }
}
