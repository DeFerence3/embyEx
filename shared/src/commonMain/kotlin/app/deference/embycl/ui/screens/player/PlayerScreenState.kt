package app.deference.embycl.ui.screens.player

import app.deference.embycl.domain.model.PlaybackRequest

internal data class PlayerScreenState(
    val request: PlaybackRequest? = null,
    val preparing: Boolean = true,
    val failed: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val finished: Boolean = false,
)
