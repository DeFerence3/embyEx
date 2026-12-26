package app.deference.embycl.data.repository.download

import app.deference.embycl.core.session.Session
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.repository.AccountSession
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

@Single(binds = [AccountSession::class])
class AccountSessionImpl : AccountSession {
    override val localFiles get() = Session.browseLocalFiles
    override val account get() = Session.offlineAccount
    override val signedIn: StateFlow<Boolean> get() = Session.isLoggedInState.asStateFlow()
    override val connected get() = Session.isConnected
    override fun address() = Session.preferences.getString("server-url") ?: ""
    override fun lastServerAddress() = Session.getLastServerUrl()
    override fun browseLocalFiles() = Session.browseLocalFiles()
    override fun setConnected(value: Boolean) = Session.setConnected(value)
    override fun acceptAddress(address: String) = Session.updateServerUrl(address)
    override fun signOut() = Session.logout()
    override fun expire(connection: AccountConnection) = when (connection) {
        is AccountConnection.Emby -> Session.expireAuthentication(connection.accessToken)
        is AccountConnection.Plugin -> Session.expirePluginAccount(connection.accountId)
    }
}
