package app.deference.embycl.ui.core.adaptive

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.window.core.layout.WindowSizeClass
import app.deference.embycl.ui.core.LocalDeviceConfiguration
import app.deference.embycl.ui.core.LocalNavigator
import app.deference.embycl.ui.core.nav.Navigator
import app.deference.embycl.ui.screens.shell.ShellScreen

@Composable
fun provideDeviceConfiguration():DeviceConfiguration {
    val windowSizeClass: WindowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val configuration = DeviceConfiguration.fromWindowSizeClass(
        windowSizeClass = windowSizeClass,
    )
    return configuration
}

@Composable
fun PreviewDeviceConfiguration(
    configuration: DeviceConfiguration,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalDeviceConfiguration provides configuration,
        LocalNavigator provides Navigator(ShellScreen),
        content = content,
    )
}
