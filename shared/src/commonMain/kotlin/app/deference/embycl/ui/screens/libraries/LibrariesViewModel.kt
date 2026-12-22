package app.deference.embycl.ui.screens.libraries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.repository.MediaRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class LibrariesViewModel(private val repository: MediaRepository) : ViewModel() {
	
	private val _state = MutableStateFlow(LibrariesState())
	val state = _state.asStateFlow()
	private val _events = Channel<LibrariesEvent>(Channel.BUFFERED)
	val events = _events.receiveAsFlow()
	
	private var loadJob: Job? = null
	init {
		load()
        viewModelScope.launch { repository.changes.collect { load() } }
	}
	
	fun onAction(action: LibrariesAction) {
		when (action) {
			LibrariesAction.Retry -> load()
		}
	}
	
	private fun load() {
		_state.value = LibrariesState()
		loadJob?.cancel()
		loadJob = viewModelScope.launch {
			val result = runCatching { repository.libraries() }
            currentCoroutineContext().ensureActive()
			_state.value = LibrariesState(result)
			result.exceptionOrNull()?.let { _events.send(LibrariesEvent.Error(it.message ?: "Could not load libraries.")) }
		}
	}
}
