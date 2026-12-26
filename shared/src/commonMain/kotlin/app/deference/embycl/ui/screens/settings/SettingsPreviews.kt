package app.deference.embycl.ui.screens.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.deference.embycl.domain.model.ServerDetails
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.update.AppUpdate
import app.deference.embycl.domain.model.update.UpdateRelease
import app.deference.embycl.theme.EmbympvTheme
import app.deference.embycl.ui.core.ThemeMode
import app.deference.embycl.ui.screens.settings.about.AboutSettingsContent
import app.deference.embycl.ui.screens.settings.about.AboutSettingsState
import app.deference.embycl.ui.screens.settings.about.ChangelogState
import app.deference.embycl.ui.screens.settings.appearance.AppearanceSettingsContent
import app.deference.embycl.ui.screens.settings.components.SettingsAccount
import app.deference.embycl.ui.screens.settings.server.ServerSettingsContent
import app.deference.embycl.ui.screens.settings.server.ServerSettingsState

private val listState = SettingsState(
    account = SettingsAccount(
        username = "Alex",
        serverName = "Living room",
    ),
    pages = SettingsPage.entries.filter { it != SettingsPage.PLAYBACK },
    pluginsToReview = 2,
)

private val serverState = ServerSettingsState(
    details = ServerDetails(
        info = ServerInfo(
            serverName = "Living room",
            version = "4.9.1.80",
            operatingSystem = "Linux",
            packageName = "emby-server-deb_4.9.1.80_amd64.deb",
            supportsLibraryMonitor = true,
            localAddresses = listOf("http://192.168.1.20:8096"),
            remoteAddresses = listOf("https://media.example.org"),
            httpPort = 8096,
        ),
    ),
    serverName = "Living room",
    address = "https://media.example.org",
)

private val availableUpdate = AppUpdate.Available(
    release = UpdateRelease(
        version = "2.4.0",
        tag = "v2.4.0",
        versionCode = 240,
        changeLogMarkDown = "",
    ),
)

@Composable
private fun SettingsPreviewTheme(
    dark: Boolean = false,
    content: @Composable () -> Unit,
) {
    EmbympvTheme(
        darkTheme = dark,
        dynamicColor = false,
        content = content,
    )
}

@Composable
private fun SettingsListPreview(
    selectedPage: SettingsPage? = null,
    updateAvailable: Boolean = false,
    modifier: Modifier = Modifier,
) {
    SettingsScreenContent(
        state = listState,
        updateAvailable = updateAvailable,
        selectedPage = selectedPage,
        onAction = {},
        onPageClick = {},
        onBack = {},
        modifier = modifier,
    )
}

@Preview(name = "Settings · phone · light", widthDp = 393, heightDp = 873)
@Composable
private fun SettingsPhonePreview() = SettingsPreviewTheme {
    SettingsListPreview(updateAvailable = true)
}

@Preview(name = "Settings · phone · dark", widthDp = 393, heightDp = 873)
@Composable
private fun SettingsPhoneDarkPreview() = SettingsPreviewTheme(dark = true) {
    SettingsListPreview()
}

@Preview(name = "Settings · local files", widthDp = 393, heightDp = 873)
@Composable
private fun SettingsLocalFilesPreview() = SettingsPreviewTheme {
    SettingsScreenContent(
        state = listState.copy(
            account = SettingsAccount(),
            pluginsToReview = 0,
        ),
        updateAvailable = false,
        selectedPage = null,
        onAction = {},
        onPageClick = {},
        onBack = {},
    )
}

/** Approximates the two panes; the real split comes from the list-detail scene. */
@Preview(name = "Settings · wide · page beside list", widthDp = 1000, heightDp = 640)
@Composable
private fun SettingsWidePreview() = SettingsPreviewTheme {
    Row {
        SettingsListPreview(
            selectedPage = SettingsPage.SERVER,
            modifier = Modifier
                .width(width = 360.dp)
                .fillMaxHeight(),
        )
        ServerSettingsContent(
            state = serverState,
            onAction = {},
            onBack = null,
        )
    }
}

@Preview(name = "Appearance", widthDp = 393, heightDp = 600)
@Composable
private fun AppearancePreview() = SettingsPreviewTheme {
    AppearanceSettingsContent(
        themeMode = ThemeMode.System,
        bannersShown = true,
        titleBarShown = false,
        onThemeModeChange = {},
        onBannersShownChange = {},
        onTitleBarShownChange = {},
        onBack = {},
    )
}

@Preview(name = "Server · loaded", widthDp = 393, heightDp = 873)
@Composable
private fun ServerLoadedPreview() = SettingsPreviewTheme {
    ServerSettingsContent(
        state = serverState,
        onAction = {},
        onBack = {},
    )
}

@Preview(name = "Server · refresh failed", widthDp = 393, heightDp = 873)
@Composable
private fun ServerFailedPreview() = SettingsPreviewTheme {
    ServerSettingsContent(
        state = ServerSettingsState(
            refreshFailed = true,
            serverName = "Living room",
            address = "http://192.168.1.20:8096",
        ),
        onAction = {},
        onBack = {},
    )
}

@Preview(name = "Server · loading", widthDp = 393, heightDp = 873)
@Composable
private fun ServerLoadingPreview() = SettingsPreviewTheme(dark = true) {
    ServerSettingsContent(
        state = ServerSettingsState(
            isLoading = true,
            serverName = "Living room",
        ),
        onAction = {},
        onBack = {},
    )
}

@Preview(name = "About · update available", widthDp = 393, heightDp = 600)
@Composable
private fun AboutPreview() = SettingsPreviewTheme {
    AboutSettingsContent(
        state = AboutSettingsState(),
        update = availableUpdate,
        betaUpdates = false,
        onCheckForUpdatesClick = {},
        onBetaUpdatesChange = {},
        onAction = {},
        onReleasePageClick = {},
        onBack = {},
    )
}

@Preview(name = "About · changelog loading", widthDp = 393, heightDp = 600)
@Composable
private fun AboutChangelogLoadingPreview() = SettingsPreviewTheme {
    AboutSettingsContent(
        state = AboutSettingsState(
            changelogVisible = true,
            changelog = ChangelogState.Loading,
        ),
        update = AppUpdate.Checking,
        betaUpdates = null,
        onCheckForUpdatesClick = {},
        onBetaUpdatesChange = {},
        onAction = {},
        onReleasePageClick = {},
        onBack = {},
    )
}

@Preview(name = "About · changelog failed", widthDp = 393, heightDp = 600)
@Composable
private fun AboutChangelogFailedPreview() = SettingsPreviewTheme(dark = true) {
    AboutSettingsContent(
        state = AboutSettingsState(
            changelogVisible = true,
            changelog = ChangelogState.Failed(reason = null),
        ),
        update = AppUpdate.NotAvailable,
        betaUpdates = true,
        onCheckForUpdatesClick = {},
        onBetaUpdatesChange = {},
        onAction = {},
        onReleasePageClick = {},
        onBack = {},
    )
}
