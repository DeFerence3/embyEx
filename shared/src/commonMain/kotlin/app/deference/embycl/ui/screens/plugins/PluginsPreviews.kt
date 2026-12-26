package app.deference.embycl.ui.screens.plugins

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.deference.embycl.domain.model.plugin.IncompatibleReason
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginStatus
import app.deference.embycl.theme.EmbympvTheme
import app.deference.embycl.ui.screens.plugins.components.ApprovePluginDialog

private const val SAMPLE_FINGERPRINT =
    "4F:1A:9C:22:7B:E0:13:5D:88:C4:0E:91:6A:2F:D7:30:B5:6E:19:C8:72:04:AF:3D:5B:E6:90:11:8C:47:DA:2E"

private val waiting = Plugin(
    id = PluginId(packageName = "app.example.localfiles"),
    name = "Local files",
    versionName = "1.0",
    certificateSha256 = SAMPLE_FINGERPRINT,
    status = PluginStatus.NeedsApproval,
)

private val keyChanged = Plugin(
    id = PluginId(packageName = "org.example.jellyfin"),
    name = "Jellyfin",
    versionName = "2.4",
    certificateSha256 = SAMPLE_FINGERPRINT,
    status = PluginStatus.SignatureChanged,
)

private val trusted = Plugin(
    id = PluginId(packageName = "org.example.plex"),
    name = "Plex",
    versionName = "3.1",
    certificateSha256 = SAMPLE_FINGERPRINT,
    status = PluginStatus.Approved,
)

private val uninstalled = Plugin(
    id = PluginId(packageName = "org.example.kodi"),
    name = "Kodi",
    versionName = "0.9",
    certificateSha256 = SAMPLE_FINGERPRINT,
    status = PluginStatus.NotInstalled,
)

private val unusable = Plugin(
    id = PluginId(packageName = "org.example.legacy"),
    name = "Legacy server",
    versionName = "0.1",
    certificateSha256 = SAMPLE_FINGERPRINT,
    status = PluginStatus.Incompatible(reason = IncompatibleReason.API_TOO_NEW),
)

private val loadedState = PluginsState(
    isLoading = false,
    groups = listOf(waiting, keyChanged, trusted, uninstalled, unusable).toGroups(),
)

@Composable
private fun PluginsPreview(
    state: PluginsState,
    dark: Boolean = false,
) {
    EmbympvTheme(
        darkTheme = dark,
        dynamicColor = false,
    ) {
        PluginsScreenContent(
            state = state,
            onAction = {},
            onBack = {},
        )
    }
}

@Preview(name = "Plugins · light", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsLightPreview() = PluginsPreview(state = loadedState)

@Preview(name = "Plugins · dark", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsDarkPreview() = PluginsPreview(
    state = loadedState,
    dark = true,
)

@Preview(name = "Plugins · wide", widthDp = 840, heightDp = 600)
@Composable
private fun PluginsWidePreview() = PluginsPreview(state = loadedState)

@Preview(name = "Plugins · signing in", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsBusyPreview() = PluginsPreview(state = loadedState.copy(busyPlugin = trusted.id))

@Preview(name = "Plugins · notice", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsNoticePreview() = PluginsPreview(
    state = loadedState.copy(
        notice = PluginsNotice(
            pluginName = trusted.name,
            kind = PluginsNoticeKind.UNAVAILABLE,
        ),
    ),
)

@Preview(name = "Plugins · empty", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsEmptyPreview() = PluginsPreview(state = PluginsState(isLoading = false))

@Preview(name = "Plugins · loading", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsLoadingPreview() = PluginsPreview(state = PluginsState())

@Preview(name = "Plugins · failed", widthDp = 393, heightDp = 873)
@Composable
private fun PluginsFailedPreview() = PluginsPreview(
    state = PluginsState(
        isLoading = false,
        loadFailed = true,
    ),
)

@Preview(name = "Review · new plugin")
@Composable
private fun ReviewNewPreview() {
    EmbympvTheme(dynamicColor = false) {
        ApprovePluginDialog(
            plugin = waiting,
            onApproveClick = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Review · signing key changed")
@Composable
private fun ReviewKeyChangedPreview() {
    EmbympvTheme(dynamicColor = false) {
        ApprovePluginDialog(
            plugin = keyChanged,
            onApproveClick = {},
            onDismiss = {},
        )
    }
}
