/*
 * Copyright (c) 2026 Abhishek Krishnan T R aka Deference. All rights reserved.
 */

package app.deference.embycl

import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState

class DesktopWindow(
    val scope: FrameWindowScope,
    val state: WindowState,
    val onCloseRequest: () -> Unit,
) {
    val isMaximized get() = state.placement == WindowPlacement.Maximized

    fun toggleMaximized() {
        state.placement = if (isMaximized) WindowPlacement.Floating else WindowPlacement.Maximized
    }
}