package app.deference.embycl.ui.screens.home.components

import androidx.compose.runtime.Composable
import app.deference.embycl.ui.screens.home.HomeState
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.account_local_files
import org.jetbrains.compose.resources.stringResource

/** The server's name, or "Local files" while browsing saved files without an account. */
@Composable
internal fun HomeState.serverLabel(): String = serverName ?: stringResource(resource = Res.string.account_local_files)
