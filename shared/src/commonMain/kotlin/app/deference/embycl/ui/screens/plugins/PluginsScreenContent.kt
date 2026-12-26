package app.deference.embycl.ui.screens.plugins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.deference.embycl.ui.core.components.DetailTopBar
import app.deference.embycl.ui.core.components.EmptyState
import app.deference.embycl.ui.core.components.ErrorState
import app.deference.embycl.ui.core.components.ExpressiveLoading
import app.deference.embycl.ui.core.components.InfoHeader
import app.deference.embycl.ui.core.components.ItemPosition
import app.deference.embycl.ui.screens.plugins.components.AccountSwitchDialog
import app.deference.embycl.ui.screens.plugins.components.ApprovePluginDialog
import app.deference.embycl.ui.screens.plugins.components.PluginCard
import app.deference.embycl.ui.screens.plugins.components.PluginsNoticeCard
import app.deference.embycl.ui.screens.plugins.components.RemoveTrustDialog
import app.deference.embycl.ui.screens.plugins.components.message
import app.deference.embycl.ui.screens.plugins.components.title
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_empty_body
import embyex.shared.generated.resources.plugins_empty_title
import embyex.shared.generated.resources.plugins_load_failed
import embyex.shared.generated.resources.plugins_title
import org.jetbrains.compose.resources.stringResource

/** [onBack] is null while the page is shown beside the Settings list. */
@Composable
internal fun PluginsScreenContent(
    state: PluginsState,
    onAction: (PluginsAction) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    PluginsDialogs(
        state = state,
        onAction = onAction,
    )
    Scaffold(
        modifier = modifier,
        topBar = {
            DetailTopBar(
                title = stringResource(resource = Res.string.plugins_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                state.isLoading -> ExpressiveLoading(modifier = Modifier.align(alignment = Alignment.Center))
                state.loadFailed -> ErrorState(
                    message = stringResource(resource = Res.string.plugins_load_failed),
                    onRetry = { onAction(PluginsAction.Retry) },
                )
                state.groups.isEmpty() -> PluginsEmpty(
                    state = state,
                    onAction = onAction,
                )
                else -> PluginList(
                    state = state,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun PluginsDialogs(
    state: PluginsState,
    onAction: (PluginsAction) -> Unit,
) {
    state.review?.let { plugin ->
        ApprovePluginDialog(
            plugin = plugin,
            onApproveClick = { onAction(PluginsAction.Approve) },
            onDismiss = { onAction(PluginsAction.DismissReview) },
        )
    }
    state.removal?.let { plugin ->
        RemoveTrustDialog(
            pluginName = plugin.name,
            onConfirmClick = { onAction(PluginsAction.ConfirmRemoveTrust) },
            onDismiss = { onAction(PluginsAction.DismissRemoveTrust) },
        )
    }
    state.accountSwitch?.let { switch ->
        AccountSwitchDialog(
            pluginName = switch.plugin.name,
            serverName = switch.serverName,
            onConfirmClick = { onAction(PluginsAction.ConfirmAccountSwitch) },
            onDismiss = { onAction(PluginsAction.DismissAccountSwitch) },
        )
    }
}

@Composable
private fun PluginsEmpty(
    state: PluginsState,
    onAction: (PluginsAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        state.notice?.let { notice ->
            PluginsNoticeCard(
                message = stringResource(
                    resource = notice.kind.message(),
                    notice.pluginName,
                ),
                onDismissClick = { onAction(PluginsAction.DismissNotice) },
                modifier = Modifier.padding(all = 20.dp),
            )
        }
        Box(modifier = Modifier.weight(weight = 1f)) {
            EmptyState(
                title = stringResource(resource = Res.string.plugins_empty_title),
                message = stringResource(resource = Res.string.plugins_empty_body),
            )
        }
    }
}

@Composable
private fun PluginList(
    state: PluginsState,
    onAction: (PluginsAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(all = 20.dp),
        verticalArrangement = Arrangement.spacedBy(space = 3.dp),
    ) {
        state.notice?.let { notice ->
            item(key = "notice") {
                PluginsNoticeCard(
                    message = stringResource(
                        resource = notice.kind.message(),
                        notice.pluginName,
                    ),
                    onDismissClick = { onAction(PluginsAction.DismissNotice) },
                    modifier = Modifier.padding(bottom = 17.dp),
                )
            }
        }
        state.groups.forEachIndexed { groupIndex, group ->
            item(key = "group:${group.kind}") {
                InfoHeader(
                    title = stringResource(resource = group.kind.title()),
                    modifier = Modifier.padding(top = if (groupIndex == 0) 0.dp else 17.dp),
                    onRefresh = null,
                )
            }
            itemsIndexed(
                items = group.plugins,
                key = { _, plugin -> plugin.id.packageName },
            ) { index, plugin ->
                PluginCard(
                    plugin = plugin,
                    shape = ItemPosition.of(
                        index = index,
                        lastIndex = group.plugins.lastIndex,
                    ).shape,
                    isBusy = state.busyPlugin == plugin.id,
                    actionsEnabled = state.busyPlugin == null,
                    onReviewClick = { onAction(PluginsAction.Review(id = plugin.id)) },
                    onSignInClick = { onAction(PluginsAction.SignIn(id = plugin.id)) },
                    onRemoveTrustClick = { onAction(PluginsAction.RemoveTrust(id = plugin.id)) },
                )
            }
        }
    }
}
