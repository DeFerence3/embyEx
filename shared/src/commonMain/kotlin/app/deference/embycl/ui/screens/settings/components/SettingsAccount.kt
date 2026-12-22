package app.deference.embycl.ui.screens.settings.components

/** The active account as Settings shows it. */
data class SettingsAccount(
	/** Null while browsing saved files without an account. */
	val username: String? = null,
	/** Null while browsing saved files without an account. */
	val serverName: String? = null,
	/** The Emby server address; blank for plugin accounts and saved files. */
	val address: String = "",
	/** Blank when there is no picture to show. */
	val imageUrl: String = "",
)
