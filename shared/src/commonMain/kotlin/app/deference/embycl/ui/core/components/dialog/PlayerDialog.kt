package app.deference.embycl.ui.core.components.dialog

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialogDefaults.iconContentColor
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.deference.embycl.ui.core.LocalDeviceConfiguration
import app.deference.embycl.ui.core.LocalHazeState
import app.deference.embycl.ui.core.adaptive.DeviceConfiguration
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials

@Composable
fun PlayerDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val currentOnDismiss by rememberUpdatedState(newValue = onDismissRequest)
    val hazeState = LocalHazeState.current
    val displayConfig = LocalDeviceConfiguration.current
    val widthModifier = when(displayConfig){
        DeviceConfiguration.MOBILE_PORTRAIT -> Modifier.fillMaxWidth(0.8f)
        DeviceConfiguration.MOBILE_LANDSCAPE -> Modifier.fillMaxWidth(0.6f)
        DeviceConfiguration.TABLET_PORTRAIT -> Modifier.width(540.dp)
        DeviceConfiguration.TABLET_LANDSCAPE -> Modifier.width(540.dp)
        DeviceConfiguration.DESKTOP -> Modifier.width(540.dp)
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeBlur(
                    input = HazeInput.Sources(state = hazeState),
                    style = HazeMaterials.thin(),
                )
                .pointerInput(key1 = Unit) {
                    detectTapGestures(onTap = { currentOnDismiss() })
                },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Box(
                    modifier = widthModifier
                        .pointerInput(Unit) {
                            detectTapGestures { } // consume taps so they don't reach the scrim
                        },
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun PlayerAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    val shouldUsePrecisionPointerComponentSizing = false
    PlayerDialog(
        onDismissRequest
    ){
        Column(
            modifier = modifier
        ) {
            icon?.let {
                CompositionLocalProvider(LocalContentColor provides iconContentColor) {
                    Box(Modifier.padding(PaddingValues(bottom = 16.dp)).align(Alignment.CenterHorizontally)) {
                        icon()
                    }
                }
            }
            title?.let {
                val textStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                )
                CompositionLocalProvider(LocalTextStyle provides textStyle){
                    Box(
                        // Align the title to the center when an icon is present.
                        Modifier.padding(PaddingValues(bottom = 16.dp))
                            .align(
                                if (icon == null) {
                                    Alignment.Start
                                } else {
                                    Alignment.CenterHorizontally
                                }
                            )
                    ) {
                        title()
                    }
                }
            }
            text?.let {
                val textPadding =  if (shouldUsePrecisionPointerComponentSizing) 16.dp else 24.dp
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant){
                    Box(
                        Modifier.weight(weight = 1f, fill = false)
                            .padding(textPadding)
                            .align(Alignment.Start)
                    ) {
                        text()
                    }
                }
            }
            Box(modifier = Modifier.align(Alignment.End)) {
                val textStyle = MaterialTheme.typography.labelLarge
                val originalLayoutDirection = LocalLayoutDirection.current
                // The confirm button comes BEFORE the dismiss button when stacked vertically,
                // but AFTER the dismiss button when stacked horizontally.
                val mergedStyle = LocalTextStyle.current.merge(textStyle)
                CompositionLocalProvider(LocalLayoutDirection provides originalLayoutDirection.flip()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompositionLocalProvider(
                            LocalLayoutDirection provides originalLayoutDirection,
                            LocalTextStyle provides mergedStyle,
                        ){
                            confirmButton()
                            dismissButton?.invoke()
                        }
                    }
                }
            }
        }
    }
}

private fun LayoutDirection.flip(): LayoutDirection =
    when (this) {
        LayoutDirection.Ltr -> LayoutDirection.Rtl
        LayoutDirection.Rtl -> LayoutDirection.Ltr
    }