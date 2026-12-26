package app.deference.embycl.ui.screens.search

import app.deference.embycl.domain.model.MediaItem

data class SearchState(
	val query: String = "",
	val results: List<MediaItem> = emptyList(),
	val isLoading: Boolean = false,
	val error: String? = null,
)
