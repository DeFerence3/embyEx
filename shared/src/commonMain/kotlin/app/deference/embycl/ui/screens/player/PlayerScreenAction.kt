package app.deference.embycl.ui.screens.player

import app.deference.embycl.domain.model.PlaybackRequest
import app.deference.embycl.domain.model.PlaybackPosition

internal sealed interface PlayerScreenAction {
    data object Start : PlayerScreenAction
    data object Retry : PlayerScreenAction
    data object RetrySave : PlayerScreenAction
    data object DismissSaveError : PlayerScreenAction
    data class Update(
        val request: PlaybackRequest,
        val position: PlaybackPosition,
        val finished: Boolean = false,
        /** With [finished]: the queue entry to play next. Null closes the player. */
        val nextItemId: String? = null,
    ) : PlayerScreenAction
}
