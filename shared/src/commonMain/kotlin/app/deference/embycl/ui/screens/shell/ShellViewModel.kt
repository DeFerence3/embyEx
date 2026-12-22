package app.deference.embycl.ui.screens.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.repository.EmbyRepository
import app.deference.embycl.domain.repository.OfflineUiSession
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class ShellViewModel(
    private val session: OfflineUiSession,
    private val repository: EmbyRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ShellState())
    val state = _state.asStateFlow()
    private val _events = Channel<ShellEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        combine(
            session.account,
            session.signedIn,
            session.localFiles,
        ) { account, _, localFiles -> if (localFiles) null else account?.userName }
            .onEach { name ->
                val image = repository.userImageUrl()
                _state.update {
                    it.copy(
                        accountName = name,
                        accountImageUrl = image,
                    )
                }
            }
            .launchIn(scope = viewModelScope)
    }

    fun onAction(action: ShellAction) {
        when (action) {
            is ShellAction.SelectTab -> _state.update { it.copy(selectedTab = action.tab) }
            is ShellAction.SetAccountMenuOpen -> _state.update { it.copy(isAccountMenuOpen = action.isOpen) }
            ShellAction.SignOut -> {
                _state.update { it.copy(isAccountMenuOpen = false) }
                session.signOut()
                _events.trySend(ShellEvent.SignedOut)
            }
        }
    }
}
