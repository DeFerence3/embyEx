package app.deference.embycl.ui.screens.settings.components

/** The active account as the Settings list shows it. */
data class SettingsAccount(
	/** Null while browsing saved files without an account. */
	val username: String? = null,
	/** Null while browsing saved files without an account. */
	val serverName: String? = null,
	/** Blank when there is no picture to show. */
	val imageUrl: String = "",
)
