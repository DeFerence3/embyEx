package app.deference.embycl.ui.screens.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.components.InfoHeader
import app.deference.embycl.ui.core.components.ItemPosition

/** Grouped switches under a section title. [title] is left out when the page title says it. */
@Composable
internal fun SettingsToggleSection(
    toggles: List<SettingsToggle>,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(space = 3.dp),
    ) {
        if (title != null) {
            InfoHeader(
                title = title,
                onRefresh = null,
            )
        }
        toggles.forEachIndexed { index, toggle ->
            SettingsToggleCard(
                toggle = toggle,
                shape = ItemPosition.of(
                    index = index,
                    lastIndex = toggles.lastIndex,
                ).shape,
            )
        }
    }
}

/** The whole card toggles, so the switch's label is its title. */
@Composable
private fun SettingsToggleCard(
    toggle: SettingsToggle,
    shape: Shape,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .toggleable(
                    value = toggle.checked,
                    role = Role.Switch,
                    onValueChange = toggle.onCheckedChange,
                )
                .padding(all = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space = 16.dp),
        ) {
            Column(
                modifier = Modifier.weight(weight = 1f),
                verticalArrangement = Arrangement.spacedBy(space = 5.dp),
            ) {
                Text(
                    text = toggle.title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = toggle.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = toggle.checked,
                onCheckedChange = null,
            )
        }
    }
}
