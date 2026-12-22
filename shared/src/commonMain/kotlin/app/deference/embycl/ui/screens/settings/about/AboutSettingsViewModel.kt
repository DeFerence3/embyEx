package app.deference.embycl.ui.screens.settings.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.deference.embycl.data.repository.ReleaseNotesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class AboutSettingsViewModel(
    private val releaseNotesRepository: ReleaseNotesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(value = AboutSettingsState())
    val state: StateFlow<AboutSettingsState> = _state.asStateFlow()

    fun onAction(action: AboutSettingsAction) {
        when (action) {
            AboutSettingsAction.OpenChangelog -> {
                _state.update { it.copy(changelogVisible = true) }
                loadChangelog()
            }
            AboutSettingsAction.RetryChangelog -> loadChangelog()
            AboutSettingsAction.DismissChangelog -> _state.update { it.copy(changelogVisible = false) }
        }
    }

    /** Does nothing while loading or once loaded. */
    private fun loadChangelog() {
        when (_state.value.changelog) {
            ChangelogState.Loading, is ChangelogState.Loaded -> return
            is ChangelogState.Failed, null -> Unit
        }
        _state.update { it.copy(changelog = ChangelogState.Loading) }
        viewModelScope.launch {
            val changelog = try {
                ChangelogState.Loaded(notes = releaseNotesRepository.currentBuildChangelog())
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalStateException) {
                // The repository explains HTTP failures, such as notes not published yet.
                ChangelogState.Failed(reason = e.message)
            } catch (_: Exception) {
                ChangelogState.Failed(reason = null)
            }
            _state.update { it.copy(changelog = changelog) }
        }
    }
}
