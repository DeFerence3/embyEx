package app.deference.embycl.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.repository.AccountSession
import app.deference.embycl.domain.repository.MediaRepository
import app.deference.embycl.domain.repository.PluginRepository
import app.deference.embycl.ui.screens.settings.components.SettingsAccount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class SettingsViewModel(
	private val repository: MediaRepository,
	pluginRepository: PluginRepository,
	private val session: AccountSession,
) : ViewModel() {

	private val pages = SettingsPage.entries.filter { page -> page.isAvailable() }

	// Connecting again reads the account again: a plugin account's picture comes with its account check.
	private val account = combine(
		session.account,
		session.localFiles,
		session.connected,
	) { _, _, _ -> account() }

	// A failure shows no count here; the Plugins page shows it with a way to retry.
	private val pluginsToReview = pluginRepository.plugins
		.map { plugins -> plugins.count { plugin -> plugin.status.needsReview } }
		.onStart { emit(value = 0) }
		.catch { emit(value = 0) }

	val state: StateFlow<SettingsState> = combine(
		account,
		pluginsToReview,
	) { account, pluginsToReview ->
		SettingsState(
			account = account,
			pages = pages,
			pluginsToReview = pluginsToReview,
		)
	}.stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
		initialValue = SettingsState(
			account = account(),
			pages = pages,
		),
	)

	fun onAction(action: SettingsAction) {
		when (action) {
			SettingsAction.SignOut -> session.signOut()
		}
	}

	private fun account(): SettingsAccount {
		val account = session.account.value?.takeUnless { session.browsingLocalFiles }
		return SettingsAccount(
			username = account?.userName,
			serverName = account?.serverName,
			imageUrl = repository.userImageUrl(),
		)
	}

	private fun SettingsPage.isAvailable(): Boolean = when (this) {
		SettingsPage.PLAYBACK -> hasPlayerSettings
		SettingsPage.HOME,
		SettingsPage.PLUGINS,
		SettingsPage.APPEARANCE,
		SettingsPage.SERVER,
		SettingsPage.ABOUT,
		-> true
	}
}
