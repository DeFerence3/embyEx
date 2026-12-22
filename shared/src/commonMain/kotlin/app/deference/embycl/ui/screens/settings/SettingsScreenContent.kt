package app.deference.embycl.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.deference.embycl.BuildConfig
import app.deference.embycl.ui.core.components.DetailTopBar
import app.deference.embycl.ui.core.components.SignOutConfirmationDialog
import app.deference.embycl.ui.core.components.ItemPosition
import app.deference.embycl.ui.screens.settings.components.SettingsAccountCard
import app.deference.embycl.ui.screens.settings.components.SettingsCategoryRow
import app.deference.embycl.ui.screens.settings.components.icon
import app.deference.embycl.ui.screens.settings.components.title
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.account_local_files
import embyex.shared.generated.resources.app_name
import embyex.shared.generated.resources.settings_app_version
import embyex.shared.generated.resources.settings_plugins_to_review
import embyex.shared.generated.resources.settings_title
import embyex.shared.generated.resources.settings_update_available
import org.jetbrains.compose.resources.stringResource

/**
 * The account and the categories. [selectedPage] is the page shown beside the
 * list, or null when only one pane fits.
 */
@Composable
internal fun SettingsScreenContent(
    state: SettingsState,
    updateAvailable: Boolean,
    selectedPage: SettingsPage?,
    onAction: (SettingsAction) -> Unit,
    onPageClick: (SettingsPage) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    if (confirmSignOut) {
        SignOutConfirmationDialog(
            serverName = state.account.serverName ?: stringResource(resource = Res.string.account_local_files),
            onConfirm = {
                confirmSignOut = false
                onAction(SettingsAction.SignOut)
            },
            onDismiss = { confirmSignOut = false },
        )
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            DetailTopBar(
                title = stringResource(resource = Res.string.settings_title),
                onBack = onBack,
            )
        },
        bottomBar = { AppVersion() },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(all = 20.dp),
                verticalArrangement = Arrangement.spacedBy(space = 3.dp),
            ) {
                item(key = "account") {
                    SettingsAccountCard(
                        account = state.account,
                        onSignOutClick = { confirmSignOut = true },
                        modifier = Modifier.padding(bottom = 17.dp),
                    )
                }
                itemsIndexed(
                    items = state.pages,
                    key = { _, page -> page.name },
                ) { index, page ->
                    val summary = page.summary(
                        state = state,
                        updateAvailable = updateAvailable,
                    )
                    val itemPosition = ItemPosition.of(
                        index = index,
                        lastIndex = state.pages.lastIndex,
                    )
                    SettingsCategoryRow(
                        title = stringResource(resource = page.title()),
                        icon = page.icon(),
                        selected = selectedPage?.let { it == page },
                        shape = itemPosition.shape,
                        onClick = { onPageClick(page) },
                        summary = summary?.text,
                        summaryNeedsAttention = summary?.needsAttention == true,
                    )
                }
            }
        }
    }
}

/** A fact shown under a category's name; [needsAttention] when it asks the user to act. */
private data class CategorySummary(
    val text: String,
    val needsAttention: Boolean,
)

@Composable
private fun SettingsPage.summary(
    state: SettingsState,
    updateAvailable: Boolean,
): CategorySummary? = when (this) {
    SettingsPage.PLUGINS -> state.pluginsToReview.takeIf { it > 0 }?.let { count ->
        CategorySummary(
            text = stringResource(
                resource = Res.string.settings_plugins_to_review,
                count,
            ),
            needsAttention = true,
        )
    }
    SettingsPage.SERVER -> state.account.serverName?.let { name ->
        CategorySummary(
            text = name,
            needsAttention = false,
        )
    }
    SettingsPage.ABOUT -> if (updateAvailable) {
        CategorySummary(
            text = stringResource(resource = Res.string.settings_update_available),
            needsAttention = true,
        )
    } else {
        null
    }
    SettingsPage.HOME,
    SettingsPage.PLAYBACK,
    SettingsPage.APPEARANCE,
    -> null
}

/** The running version, centered at the bottom of the list. */
@Composable
private fun AppVersion() {
    Text(
        text = stringResource(
            resource = Res.string.settings_app_version,
            stringResource(resource = Res.string.app_name),
            BuildConfig.VERSION_NAME,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
