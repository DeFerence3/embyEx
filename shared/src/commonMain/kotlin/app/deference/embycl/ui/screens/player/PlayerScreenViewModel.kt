package app.deference.embycl.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.PlaybackRequest
import app.deference.embycl.domain.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration.Companion.milliseconds

@KoinViewModel
internal class PlayerScreenViewModel(
    @InjectedParam private val destination: PlayerScreen,
    private val repository: MediaRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(value = PlayerScreenState())
    val state = mutableState.asStateFlow()
    private val updates = Channel<PlayerScreenAction.Update>(capacity = Channel.CONFLATED)
    private var pendingSave: PlayerScreenAction.Update? = null
    private var reportedSession: String? = null
    private var preparation: Job? = null

    /** The queue entry that failed to start, so Retry tries it again instead of the first item. */
    private var failedSwitch: QueueSwitch? = null
    private var started = false

    init {
        viewModelScope.launch {
            for (update in updates) savePlayback(update = update)
        }
    }

    fun onAction(
        action: PlayerScreenAction,
    ) {
        when (action) {
            PlayerScreenAction.Start -> if (!started) {
                started = true
                prepare()
            }
            PlayerScreenAction.Retry -> failedSwitch?.let { switchTo(switch = it) } ?: prepare()
            is PlayerScreenAction.Update -> {
                if (state.value.request?.stream?.sessionId == action.request.stream.sessionId && !state.value.saving) {
                    if (action.finished) mutableState.update { it.copy(saving = true) }
                    updates.trySend(element = action)
                }
            }
            PlayerScreenAction.RetrySave -> pendingSave?.let { update ->
                if (!state.value.saving) {
                    pendingSave = null
                    mutableState.update { it.copy(saving = update.finished, saveFailed = false) }
                    updates.trySend(element = update)
                }
            }
            PlayerScreenAction.DismissSaveError -> {
                val leaving = pendingSave?.finished == true
                pendingSave = null
                mutableState.update { it.copy(saveFailed = false, finished = leaving) }
            }
        }
    }

    private fun prepare() {
        if (preparation?.isActive == true) return
        mutableState.update { it.copy(preparing = true, failed = false) }
        preparation = viewModelScope.launch {
            try {
                val item = repository.item(id = destination.id)
                // Local playback holds its file lease until the screen reports completion.
                val request = if (destination.fromServer) repository.playFromServer(item = item)
                    else repository.play(item = item)
                mutableState.update { it.copy(request = request, preparing = false, finished = request == null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                mutableState.update { it.copy(preparing = false, failed = true) }
            }
        }
    }

    /** Plays another entry of the queue. Its stream is asked for now, because a plugin's stream can expire. */
    private fun switchTo(switch: QueueSwitch) {
        if (preparation?.isActive == true) return
        failedSwitch = null
        mutableState.update { it.copy(request = null, saving = false, preparing = true, failed = false) }
        preparation = viewModelScope.launch {
            try {
                val request = repository.playAt(
                    request = switch.request,
                    index = switch.index,
                )
                mutableState.update { it.copy(request = request, preparing = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                failedSwitch = switch
                mutableState.update { it.copy(preparing = false, failed = true) }
            }
        }
    }

    private suspend fun savePlayback(
        update: PlayerScreenAction.Update,
    ) {
        val milliseconds = update.position.positionMs
        if (milliseconds == null || milliseconds !in 0..Long.MAX_VALUE / 10_000L) {
            if (update.finished) mutableState.update { it.copy(saving = false, finished = true) }
            return
        }
        try {
            if (reportedSession != update.request.stream.sessionId) {
                repository.reportPlayback(
                    request = update.request,
                    position = milliseconds.milliseconds,
                    event = PlaybackEvent.Started,
                    isPaused = update.position.paused,
                )
                reportedSession = update.request.stream.sessionId
            }
            repository.reportPlayback(
                request = update.request,
                position = milliseconds.milliseconds,
                event = if (update.finished) PlaybackEvent.Stopped else PlaybackEvent.Progress,
                isPaused = update.position.paused,
            )
            pendingSave = null
            mutableState.update { it.copy(saveFailed = false) }
            if (update.finished) {
                // The player decides: a chosen episode, or the next one when it ended with autoplay on.
                val next = update.nextItemId?.let { id -> update.request.items.indexOfFirst { it.id == id } } ?: -1
                if (next >= 0) {
                    switchTo(
                        switch = QueueSwitch(
                            request = update.request,
                            index = next,
                        ),
                    )
                } else {
                    mutableState.update { it.copy(saving = false, finished = true) }
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            pendingSave = update
            mutableState.update { it.copy(saveFailed = true, saving = false) }
        }
    }

    private data class QueueSwitch(
        val request: PlaybackRequest,
        val index: Int,
    )
}
