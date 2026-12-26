package app.deference.embycl.ui.screens.settings.server

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.repository.AccountSession
import app.deference.embycl.domain.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class ServerSettingsViewModel(
    private val repository: MediaRepository,
    session: AccountSession,
) : ViewModel() {

    private val _state = MutableStateFlow(
        value = session.account.value
            .takeUnless { session.browsingLocalFiles }
            .let { account ->
                ServerSettingsState(
                    serverName = account?.serverName,
                    address = if (account == null) "" else session.address(),
                )
            },
    )
    val state: StateFlow<ServerSettingsState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun onAction(action: ServerSettingsAction) {
        when (action) {
            ServerSettingsAction.Refresh -> refresh()
        }
    }

    /** Keeps the last details on failure, so the page still shows them under the error. */
    private fun refresh() {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, refreshFailed = false) }
        viewModelScope.launch {
            try {
                val details = repository.serverInfo()
                _state.update { it.copy(isLoading = false, details = details) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(isLoading = false, refreshFailed = true) }
            }
        }
    }
}
