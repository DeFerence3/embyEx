package app.deference.embycl.ui.screens

import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.ui.core.nav.Navigator
import app.deference.embycl.ui.screens.details.DetailsScreen
import app.deference.embycl.ui.screens.library.LibraryScreen

fun openItem(item: MediaItem, backStack: Navigator) {
	backStack.openItem(
		id = item.id,
		name = item.name,
		kind = item.kind,
		isFolder = item.isFolder
	)
}

fun Navigator.openItem(
	id: String,
	name: String,
	kind: ItemKind,
	isFolder: Boolean
) {
	if (isFolder || kind.opensAsLibrary()) {
		this.goTo(LibraryScreen(id, name))
	} else {
		this.goTo(DetailsScreen(id))
	}
}

private fun ItemKind.opensAsLibrary(): Boolean = when (this) {
	ItemKind.SERIES,
	ItemKind.SEASON,
	ItemKind.FOLDER,
	ItemKind.LIBRARY,
	ItemKind.COLLECTION,
	-> true
	ItemKind.MOVIE,
	ItemKind.EPISODE,
	ItemKind.VIDEO,
	ItemKind.UNKNOWN,
	-> false
}
