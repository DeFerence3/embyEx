package app.deference.embycl.ui.screens

import app.deference.embycl.domain.model.EmbyItem
import app.deference.embycl.domain.model.ItemKind
import app.deference.embycl.ui.core.nav.Navigator
import app.deference.embycl.ui.screens.details.EmbyDetailsScreen
import app.deference.embycl.ui.screens.library.EmbyLibraryScreen

fun openItem(item: EmbyItem, backStack: Navigator) {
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
		this.goTo(EmbyLibraryScreen(id, name))
	} else {
		this.goTo(EmbyDetailsScreen(id))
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
