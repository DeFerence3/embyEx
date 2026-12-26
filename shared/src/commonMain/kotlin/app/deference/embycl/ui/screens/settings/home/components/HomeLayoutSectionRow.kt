/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.screens.settings.home.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.focusRing
import app.deference.embycl.ui.screens.home.components.title
import app.deference.embycl.ui.screens.settings.home.model.HomeLayoutRowUi
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.home_edit_hidden
import embyex.shared.generated.resources.home_edit_pinned
import embyex.shared.generated.resources.home_edit_show
import embyex.shared.generated.resources.home_edit_shown
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableCollectionItemScope
import kotlin.time.Duration.Companion.milliseconds

/** One section: name and state, Move up / Move down buttons (no drag-only reordering), and a Show switch. */
@Composable
internal fun ReorderableCollectionItemScope.HomeLayoutSectionRow(
    row: HomeLayoutRowUi,
    shape: Shape,
    onToggle: () -> Unit,
    onDragStarted: (startedPosition: Offset) -> Unit,
    onDragStopped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = row.kind.title()
    val showLabel = stringResource(Res.string.home_edit_show, title)

    val interactionSource = remember { MutableInteractionSource() }
    val viewConfiguration = LocalViewConfiguration.current
    LaunchedEffect(interactionSource) {
        var isLongClick = false
        interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    isLongClick = false
                    delay(viewConfiguration.longPressTimeoutMillis.milliseconds)
                    isLongClick = true
                    onDragStarted(Offset(0))
                }

                is PressInteraction.Release -> {
                    if (isLongClick) {
                        onDragStopped()
                        isLongClick = false
                    }
                }
            }
        }
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 72.dp)
                .padding(
                    start = 18.dp,
                    end = 10.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = when {
                        row.pinned -> stringResource(resource = Res.string.home_edit_pinned)
                        row.visible -> stringResource(resource = Res.string.home_edit_shown)
                        else -> stringResource(resource = Res.string.home_edit_hidden)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                modifier = Modifier.draggableHandle(
                    onDragStarted = onDragStarted,
                    onDragStopped = onDragStopped,
                ),
                onClick = {},
                interactionSource = interactionSource
            ) {
                Icon(Icons.Rounded.DragHandle, contentDescription = "Reorder")
            }
            Switch(
                checked = row.visible,
                onCheckedChange = { onToggle() },
                modifier = Modifier
                    .padding(start = 8.dp)
                    .focusRing(shape = CircleShape)
                    .semantics { contentDescription = showLabel },
            )
        }
    }
}
