package app.deference.embycl.ui.screens.plugins

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginSignInResult
import app.deference.embycl.domain.model.plugin.PluginSignInScreen
import app.deference.embycl.domain.repository.AccountSession
import app.deference.embycl.domain.repository.PluginRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

/**
 * Lists plugins, trusts and untrusts them, and signs in with them. Opening a
 * plugin's sign-in screen is the route's job: this ViewModel puts the screen in
 * [PluginsState.signInScreen] and verifies whatever account comes back.
 */
@KoinViewModel
class PluginsViewModel(
    private val repository: PluginRepository,
    private val session: AccountSession,
) : ViewModel() {
    private val retryRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val interaction = MutableStateFlow(value = Interaction())

    private val listing: Flow<Listing> = repository.plugins
        .map<List<Plugin>, Listing> { plugins -> Listing.Loaded(groups = plugins.toGroups()) }
        .onStart { emit(value = Listing.Loading) }
        .retryWhen { _, _ ->
            // Listing failed: show it, then list again when the user asks.
            emit(value = Listing.Failed)
            retryRequests.first()
            true
        }

    val state: StateFlow<PluginsState> = combine(
        flow = listing,
        flow2 = interaction,
    ) { listing, interaction ->
        PluginsState(
            isLoading = listing is Listing.Loading,
            loadFailed = listing is Listing.Failed,
            groups = when (listing) {
                is Listing.Loaded -> listing.groups
                Listing.Loading, Listing.Failed -> emptyList()
            },
            review = interaction.review,
            removal = interaction.removal,
            accountSwitch = interaction.accountSwitch,
            signInScreen = interaction.signInScreen,
            busyPlugin = interaction.busyPlugin,
            notice = interaction.notice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = PluginsState(),
    )

    fun onAction(action: PluginsAction) {
        when (action) {
            PluginsAction.Retry -> retryRequests.tryEmit(value = Unit)
            is PluginsAction.Review -> plugin(id = action.id)?.let { plugin ->
                interaction.update { it.copy(review = plugin) }
            }
            PluginsAction.Approve -> approve()
            PluginsAction.DismissReview -> interaction.update { it.copy(review = null) }
            is PluginsAction.RemoveTrust -> plugin(id = action.id)?.let { plugin ->
                interaction.update { it.copy(removal = plugin) }
            }
            PluginsAction.ConfirmRemoveTrust -> removeTrust()
            PluginsAction.DismissRemoveTrust -> interaction.update { it.copy(removal = null) }
            is PluginsAction.SignIn -> signIn(id = action.id)
            PluginsAction.ConfirmAccountSwitch -> confirmAccountSwitch()
            PluginsAction.DismissAccountSwitch -> interaction.update { it.copy(accountSwitch = null) }
            PluginsAction.SignInScreenOpened -> interaction.update { it.copy(signInScreen = null) }
            is PluginsAction.SignInScreenClosed -> signInScreenClosed(
                id = action.id,
                outcome = action.outcome,
            )
            PluginsAction.DismissNotice -> interaction.update { it.copy(notice = null) }
        }
    }

    /** Pins the fingerprint the dialog showed, never the one installed now. */
    private fun approve() {
        val plugin = interaction.value.review ?: return
        val certificate = plugin.certificateSha256 ?: return
        if (!startWork(plugin = plugin)) return
        interaction.update { it.copy(review = null) }
        viewModelScope.launch {
            val notice = try {
                when (repository.approve(id = plugin.id, certificateSha256 = certificate)) {
                    PluginApprovalResult.Approved -> null
                    PluginApprovalResult.CertificateChanged -> PluginsNoticeKind.SIGNING_KEY_CHANGED
                    PluginApprovalResult.NotInstalled -> PluginsNoticeKind.NOT_INSTALLED
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                PluginsNoticeKind.SAVE_FAILED
            }
            finishWork(
                pluginName = plugin.name,
                notice = notice,
            )
        }
    }

    private fun removeTrust() {
        val plugin = interaction.value.removal ?: return
        if (!startWork(plugin = plugin)) return
        interaction.update { it.copy(removal = null) }
        viewModelScope.launch {
            val notice = try {
                repository.revoke(id = plugin.id)
                null
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                PluginsNoticeKind.SAVE_FAILED
            }
            finishWork(
                pluginName = plugin.name,
                notice = notice,
            )
        }
    }

    /** A plugin account replaces the active one, so ask first when there is one. */
    private fun signIn(id: PluginId) {
        val plugin = plugin(id = id) ?: return
        val account = session.account.value?.takeUnless { session.browsingLocalFiles }
        if (account == null) {
            openSignInScreen(plugin = plugin)
        } else {
            interaction.update {
                it.copy(
                    accountSwitch = PluginAccountSwitch(
                        plugin = plugin,
                        serverName = account.serverName,
                    ),
                )
            }
        }
    }

    private fun confirmAccountSwitch() {
        val switch = interaction.value.accountSwitch ?: return
        interaction.update { it.copy(accountSwitch = null) }
        openSignInScreen(plugin = switch.plugin)
    }

    private fun openSignInScreen(plugin: Plugin) {
        if (!startWork(plugin = plugin)) return
        viewModelScope.launch {
            val screen: PluginSignInScreen? = try {
                repository.signInScreen(id = plugin.id)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                null
            }
            interaction.update {
                if (screen == null) {
                    it.copy(
                        busyPlugin = null,
                        notice = PluginsNotice(
                            pluginName = plugin.name,
                            kind = PluginsNoticeKind.SIGN_IN_SCREEN_UNAVAILABLE,
                        ),
                    )
                } else {
                    it.copy(
                        busyPlugin = null,
                        signInScreen = screen,
                    )
                }
            }
        }
    }

    /** May arrive after the app was recreated, before the list loaded again. */
    private fun signInScreenClosed(
        id: PluginId,
        outcome: PluginSignInOutcome,
    ) {
        val pluginName = plugin(id = id)?.name ?: id.packageName
        when (outcome) {
            is PluginSignInOutcome.SignedIn -> verifyAccount(
                id = id,
                pluginName = pluginName,
                accountId = outcome.accountId,
            )
            PluginSignInOutcome.Cancelled -> Unit
            PluginSignInOutcome.CouldNotOpen -> interaction.update {
                it.copy(
                    notice = PluginsNotice(
                        pluginName = pluginName,
                        kind = PluginsNoticeKind.SIGN_IN_SCREEN_UNAVAILABLE,
                    ),
                )
            }
        }
    }

    /** A connected account becomes the active one, and the app moves to it. */
    private fun verifyAccount(
        id: PluginId,
        pluginName: String,
        accountId: String,
    ) {
        interaction.update { it.copy(busyPlugin = id) }
        viewModelScope.launch {
            val notice = try {
                when (repository.signIn(id = id, accountId = accountId)) {
                    PluginSignInResult.SignedIn -> null
                    PluginSignInResult.SignInRequired -> PluginsNoticeKind.SIGN_IN_REQUIRED
                    PluginSignInResult.WrongServer -> PluginsNoticeKind.WRONG_SERVER
                    PluginSignInResult.Unavailable -> PluginsNoticeKind.UNAVAILABLE
                    PluginSignInResult.NotApproved -> PluginsNoticeKind.NOT_TRUSTED
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                PluginsNoticeKind.SIGN_IN_FAILED
            }
            finishWork(
                pluginName = pluginName,
                notice = notice,
            )
        }
    }

    /** One action at a time. False when another one is still running. */
    private fun startWork(plugin: Plugin): Boolean {
        while (true) {
            val current = interaction.value
            if (current.busyPlugin != null) return false
            val started = interaction.compareAndSet(
                expect = current,
                update = current.copy(busyPlugin = plugin.id),
            )
            if (started) return true
        }
    }

    private fun finishWork(
        pluginName: String,
        notice: PluginsNoticeKind?,
    ) = interaction.update { current ->
        current.copy(
            busyPlugin = null,
            notice = notice?.let {
                PluginsNotice(
                    pluginName = pluginName,
                    kind = it,
                )
            } ?: current.notice,
        )
    }

    private fun plugin(id: PluginId): Plugin? =
        state.value.groups.firstNotNullOfOrNull { group -> group.plugins.firstOrNull { it.id == id } }

    private sealed interface Listing {
        data object Loading : Listing

        data object Failed : Listing

        data class Loaded(
            val groups: List<PluginGroup>,
        ) : Listing
    }

    /** Everything on the page that the plugin list doesn't decide. */
    private data class Interaction(
        val review: Plugin? = null,
        val removal: Plugin? = null,
        val accountSwitch: PluginAccountSwitch? = null,
        val signInScreen: PluginSignInScreen? = null,
        val busyPlugin: PluginId? = null,
        val notice: PluginsNotice? = null,
    )
}
