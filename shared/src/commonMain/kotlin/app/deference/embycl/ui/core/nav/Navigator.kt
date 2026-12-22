package app.deference.embycl.ui.core.nav

import androidx.compose.runtime.mutableStateListOf
import app.deference.embycl.ui.Screen

class Navigator(startDestination: Screen) {
	
	val backStack = mutableStateListOf(startDestination)
	
	fun goTo(destination: Screen) {
		backStack.add(destination)
	}
	
	/** Shows [destination] in place of the top entry, such as switching the page beside the Settings list. */
	fun replaceTop(destination: Screen) {
		backStack[backStack.lastIndex] = destination
	}
	
	/**
	 * Closes [destination] and everything opened from it, such as Settings with
	 * the page beside its list. Falls back to [goBack] when it is not open.
	 */
	fun leave(destination: Screen) {
		val index = backStack.lastIndexOf(destination)
		if (index < 1) return goBack()
		while (backStack.size > index) backStack.removeAt(backStack.lastIndex)
	}
	
	fun goBack() {
		if (backStack.size > 1) backStack.removeLastOrNull()
	}
}
