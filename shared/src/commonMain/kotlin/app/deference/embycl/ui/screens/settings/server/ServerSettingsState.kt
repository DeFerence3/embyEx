package app.deference.embycl.ui.screens.settings.server

import app.deference.embycl.domain.model.ServerDetails

data class ServerSettingsState(
    val isLoading: Boolean = false,
    /** Null until the server has answered once. */
    val details: ServerDetails? = null,
    val refreshFailed: Boolean = false,
    /** The account's server; null while browsing saved files. */
    val serverName: String? = null,
    /** The Emby server address; blank for plugin accounts and saved files. */
    val address: String = "",
)
