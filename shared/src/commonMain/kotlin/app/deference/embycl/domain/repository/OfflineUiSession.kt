package app.deference.embycl.domain.repository

import app.deference.embycl.domain.model.download.*
import kotlinx.coroutines.flow.StateFlow

/**
 * The app's single active account, as screens see it. Plugin and Emby accounts
 * look alike here; only [address] is Emby-only and blank for plugin accounts.
 */
interface OfflineUiSession {
    /** True while browsing saved files without an account. */
    val localFiles: StateFlow<Boolean>
    val browsingLocalFiles: Boolean get() = localFiles.value
    val account: StateFlow<OfflineAccount?>
    /** True while the account can use its server: false once signed out, or while it must sign in again. */
    val signedIn: StateFlow<Boolean>
    val connected: StateFlow<Boolean>
    fun address(): String
    /** The last Emby server address signed in to, to fill in the sign-in screen. */
    fun lastServerAddress(): String?
    fun setConnected(value: Boolean)
    fun acceptAddress(address: String)
    fun browseLocalFiles()
    fun signOut()
    fun expire(connection: DownloadConnection)
}

enum class OfflineServerResult { CONNECTED, SIGN_IN_REQUIRED, WRONG_SERVER, UNAVAILABLE }
/** Probes a server address. Emby accounts only: plugin accounts have no address. */
interface OfflineServerConnector {
    suspend fun verify(account: OfflineAccountKey, address: String, connection: DownloadConnection.Emby?): OfflineServerResult
}
