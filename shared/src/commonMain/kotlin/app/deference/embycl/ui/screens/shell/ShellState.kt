package app.deference.embycl.ui.screens.shell

data class ShellState(
	val selectedTab: EmbyTab = EmbyTab.Home,
	val isAccountMenuOpen: Boolean = false,
	/** The signed-in user's name; null while browsing saved files without an account. */
	val accountName: String? = null,
	/** Blank when there is no picture to show. */
	val accountImageUrl: String = "",
)
