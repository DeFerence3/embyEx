package app.deference.embycl.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.repository.MediaRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class LibraryViewModel(
	@InjectedParam private val id: String,
	private val repository: MediaRepository,
) : ViewModel() {
	
	private val _state = MutableStateFlow(LibraryState())
	val state = _state.asStateFlow()
	private val _events = Channel<LibraryEvent>(Channel.BUFFERED)
	val events = _events.receiveAsFlow()
	
	init {
		load()
	}
	
	fun onAction(action: LibraryAction) {
		when (action) {
			LibraryAction.Retry -> load()
		}
	}
	
	private fun load() {
		_state.value = _state.value.copy(content = null)
		viewModelScope.launch {
			val result = runCatching { repository.items(id) }
			_state.value = _state.value.copy(content = result)
			result.exceptionOrNull()?.let { _events.send(LibraryEvent.Error(it.message ?: "Could not load library.")) }
		}
	}
}
