/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl.ui.core.scaffold

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.deference.embycl.LocalDesktopWindow
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.window_close
import embyex.shared.generated.resources.window_maximize
import embyex.shared.generated.resources.window_minimize
import embyex.shared.generated.resources.window_restore
import org.jetbrains.compose.resources.stringResource

private val TITLE_BAR_HEIGHT = 36.dp
private val WINDOW_BUTTON_SIZE = 26.dp
private val WINDOW_BUTTON_ICON_SIZE = 14.dp

@Composable
actual fun RowScope.TitleControls() {
    val window = LocalDesktopWindow.current ?: return
    val state = window.state
    val maximized = window.isMaximized
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceDim)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WindowButton(
            icon = Icons.Default.Remove,
            contentDescription = stringResource(resource = Res.string.window_minimize),
            onClick = { state.isMinimized = true },
        )
        WindowButton(
            icon = if (maximized) Icons.Default.FilterNone else Icons.Default.CropSquare,
            contentDescription = stringResource(
                resource = if (maximized) Res.string.window_restore else Res.string.window_maximize,
            ),
            onClick = window::toggleMaximized,
        )
        WindowButton(
            icon = Icons.Default.Close,
            contentDescription = stringResource(resource = Res.string.window_close),
            onClick = window.onCloseRequest,
            destructive = true,
        )
    }
}

@Composable
private fun WindowButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val colors = MaterialTheme.colorScheme
    val container = when {
        hovered && destructive -> colors.error
        hovered -> colors.surfaceContainerHighest
        else -> colors.surfaceContainerHigh
    }
    val content = if (hovered && destructive) colors.onError else colors.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(size = WINDOW_BUTTON_SIZE)
            .clip(shape = CircleShape)
            .background(color = container)
            .focusProperties { canFocus = false }
            .hoverable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = content,
            modifier = Modifier.size(size = WINDOW_BUTTON_ICON_SIZE),
        )
    }
}