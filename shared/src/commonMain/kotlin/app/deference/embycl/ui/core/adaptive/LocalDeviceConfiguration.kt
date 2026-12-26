package app.deference.embycl.ui.core.adaptive

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.window.core.layout.WindowSizeClass
import app.deference.embycl.ui.core.LocalDeviceConfiguration

@Composable
fun ProvideDeviceConfiguration(content: @Composable () -> Unit) {
    val windowSizeClass: WindowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val configuration = DeviceConfiguration.fromWindowSizeClass(
        windowSizeClass = windowSizeClass,
    )
    CompositionLocalProvider(
        LocalDeviceConfiguration provides configuration,
        content = content,
    )
}

@Composable
fun PreviewDeviceConfiguration(
    configuration: DeviceConfiguration,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalDeviceConfiguration provides configuration,
        content = content,
    )
}
