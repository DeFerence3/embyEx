package app.deference.embycl.ui.screens.settings.server

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.ui.screens.settings.components.InfoSection
import app.deference.embycl.ui.screens.settings.components.SettingsPageScaffold
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.account_local_files
import embyex.shared.generated.resources.settings_no
import embyex.shared.generated.resources.settings_page_server
import embyex.shared.generated.resources.settings_server_address
import embyex.shared.generated.resources.settings_server_connection
import embyex.shared.generated.resources.settings_server_details
import embyex.shared.generated.resources.settings_server_http_port
import embyex.shared.generated.resources.settings_server_library_monitor
import embyex.shared.generated.resources.settings_server_local_addresses
import embyex.shared.generated.resources.settings_server_name
import embyex.shared.generated.resources.settings_server_os
import embyex.shared.generated.resources.settings_server_package
import embyex.shared.generated.resources.settings_server_protocol
import embyex.shared.generated.resources.settings_server_refresh_failed
import embyex.shared.generated.resources.settings_server_remote_addresses
import embyex.shared.generated.resources.settings_server_version
import embyex.shared.generated.resources.settings_yes
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ServerSettingsContent(
    state: ServerSettingsState,
    onAction: (ServerSettingsAction) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val info = state.details?.info
    val connection = connectionDetails(
        info = info,
        address = state.address,
    )
    SettingsPageScaffold(
        title = stringResource(resource = Res.string.settings_page_server),
        onBack = onBack,
        modifier = modifier,
    ) {
        InfoSection(
            title = stringResource(resource = Res.string.settings_server_details),
            details = serverDetails(
                info = info,
                serverName = state.serverName ?: stringResource(resource = Res.string.account_local_files),
            ),
            isLoading = state.isLoading,
            onRefresh = { onAction(ServerSettingsAction.Refresh) },
            error = if (state.refreshFailed) {
                stringResource(resource = Res.string.settings_server_refresh_failed)
            } else {
                null
            },
        )
        if (connection.isNotEmpty()) {
            InfoSection(
                title = stringResource(resource = Res.string.settings_server_connection),
                details = connection,
            )
        }
    }
}

@Composable
private fun serverDetails(
    info: ServerInfo?,
    serverName: String,
): List<Pair<String, String>> {
    val monitor = info?.supportsLibraryMonitor?.let { supported ->
        stringResource(resource = if (supported) Res.string.settings_yes else Res.string.settings_no)
    }
    return detailsOf(
        stringResource(resource = Res.string.settings_server_name) to
            (info?.serverName?.takeIf { it.isNotBlank() } ?: serverName),
        stringResource(resource = Res.string.settings_server_version) to info?.version,
        stringResource(resource = Res.string.settings_server_os) to info?.operatingSystem,
        stringResource(resource = Res.string.settings_server_package) to info?.packageName,
        stringResource(resource = Res.string.settings_server_library_monitor) to monitor,
    )
}

/** Only Emby accounts have an address of their own. */
@Composable
private fun connectionDetails(
    info: ServerInfo?,
    address: String,
): List<Pair<String, String>> {
    val hasAddress = address.isNotBlank()
    return detailsOf(
        stringResource(resource = Res.string.settings_server_address) to address.takeIf { hasAddress },
        stringResource(resource = Res.string.settings_server_protocol) to protocolOf(address = address).takeIf { hasAddress },
        stringResource(resource = Res.string.settings_server_local_addresses) to info?.localAddresses.orEmpty().joinToString(separator = "\n"),
        stringResource(resource = Res.string.settings_server_remote_addresses) to info?.remoteAddresses.orEmpty().joinToString(separator = "\n"),
        stringResource(resource = Res.string.settings_server_http_port) to info?.httpPort?.toString(),
    )
}

private fun protocolOf(address: String): String =
    if (address.startsWith(prefix = "https://", ignoreCase = true)) "HTTPS" else "HTTP"

/** Leaves out rows the server didn't report. */
private fun detailsOf(vararg rows: Pair<String, String?>): List<Pair<String, String>> =
    rows.mapNotNull { (label, value) -> value?.takeIf { it.isNotBlank() }?.let { label to it } }
