package app.deference.embycl.ui.screens.library

import app.deference.embycl.domain.model.MediaItemsResult

data class LibraryState(
	val content: Result<MediaItemsResult>? = null,
)
