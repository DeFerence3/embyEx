package app.deference.embycl.ui.screens.libraries

import app.deference.embycl.domain.model.MediaItem

data class LibrariesState(val content: Result<List<MediaItem>>? = null)
