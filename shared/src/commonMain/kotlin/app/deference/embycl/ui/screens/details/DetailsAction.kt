package app.deference.embycl.ui.screens.details

import app.deference.embycl.domain.model.download.DownloadKey
import app.deference.embycl.ui.screens.details.model.PersonUi

sealed interface DetailsAction {
	data object Retry : DetailsAction
	data object Download : DetailsAction
	data class SelectSource(val key: DownloadKey) : DetailsAction
	data object ConfirmDownload : DetailsAction
	data object DismissDownload : DetailsAction
	data object RequestRemoveDownload : DetailsAction
	data object ConfirmRemoveDownload : DetailsAction
	data object DismissRemoveDownload : DetailsAction
	data object ToggleFavorite : DetailsAction
	data object ToggleWatched : DetailsAction
	data object UndoWatched : DetailsAction
	data class SelectAudio(val index: Int) : DetailsAction
	data class SelectSubtitle(val index: Int?) : DetailsAction
	data object DismissNotice : DetailsAction
	data class ShowPerson(val person: PersonUi) : DetailsAction
	data object DismissPerson : DetailsAction
}
