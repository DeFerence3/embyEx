package app.deference.embycl.data.repository.home

import app.deference.embycl.core.session.Session
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import app.deference.embycl.domain.model.home.HomeLayoutSync
import app.deference.embycl.domain.repository.HomeLayoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single

/**
 * The Home layout of the signed-in account. This device's copy is what Home shows; when the account's server keeps
 * one, it mirrors it through [HomeLayoutRemote]. Changes not yet sent win over the server's copy, otherwise the
 * server's wins.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Single(binds = [HomeLayoutRepository::class])
internal class HomeLayoutRepositoryImpl(
    private val remote: HomeLayoutRemote,
) : HomeLayoutRepository {

    private val mutex = Mutex()
    private val _sync = MutableStateFlow(HomeLayoutSync.Saved)
    override val sync: StateFlow<HomeLayoutSync> = _sync.asStateFlow()

    private val accountKey: Flow<String> = combine(
        Session.offlineAccount,
        Session.browseLocalFiles,
    ) { account, local ->
        if (local || account == null) LOCAL_ACCOUNT else "${account.key.serverId}:${account.key.userId}"
    }.distinctUntilChanged()

    override val layout: Flow<HomeLayoutPrefs> = accountKey.flatMapLatest { account ->
        channelFlow {
            if (account != LOCAL_ACCOUNT) {
                launch {
                    showStoredState(account = account)
                    Session.isConnected.filter { it }.collect { synchronize(account = account) }
                }
            }
            Session.preferences.observeString(key = storeKey(account = account)).collect { stored ->
                send(element = stored?.let { HomeLayoutCodec.decodeFromString(value = it) } ?: HomeLayoutPrefs())
            }
        }
    }.distinctUntilChanged()

    override suspend fun update(transform: (HomeLayoutPrefs) -> HomeLayoutPrefs) {
        mutex.withLock {
            val account = accountKey.first()
            val next = transform(read(account = account))
            write(
                account = account,
                layout = next,
            )
            if (account == LOCAL_ACCOUNT) return
            setPending(
                account = account,
                pending = true,
            )
            push(
                account = account,
                layout = next,
            )
        }
    }

    override suspend fun reset() = update { HomeLayoutPrefs() }

    /** Before [account] reaches its server: kept on this device only, waiting to be sent, or saved. */
    private suspend fun showStoredState(account: String) {
        mutex.withLock {
            if (!hasRemote()) return
            _sync.value = if (isPending(account = account)) HomeLayoutSync.LocalOnly else HomeLayoutSync.Saved
        }
    }

    private suspend fun synchronize(account: String) {
        mutex.withLock {
            if (!hasRemote()) return
            if (isPending(account = account)) {
                push(
                    account = account,
                    layout = read(account = account),
                )
                return
            }
            val remote = try {
                fetch()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                return
            }
            if (remote != null && remote != read(account = account)) {
                write(
                    account = account,
                    layout = remote,
                )
            }
            _sync.value = HomeLayoutSync.Saved
        }
    }

    private suspend fun push(
        account: String,
        layout: HomeLayoutPrefs,
    ) {
        // Without a server copy the change stays pending, so a plugin that adds sync later receives it first.
        if (!hasRemote()) return
        if (!online()) {
            _sync.value = HomeLayoutSync.LocalOnly
            return
        }
        _sync.value = HomeLayoutSync.Saving
        try {
            remote.send(layout = layout)
            setPending(
                account = account,
                pending = false,
            )
            _sync.value = HomeLayoutSync.Saved
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            _sync.value = HomeLayoutSync.LocalOnly
        }
    }

    /**
     * Whether the active account's server keeps a layout. When it doesn't, the layout is [HomeLayoutSync.DeviceOnly];
     * when that can't be known now, [HomeLayoutSync.LocalOnly] until the next try.
     */
    private suspend fun hasRemote(): Boolean {
        val supported = try {
            remote.isSupported()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            _sync.value = HomeLayoutSync.LocalOnly
            return false
        }
        if (!supported) _sync.value = HomeLayoutSync.DeviceOnly
        return supported
    }

    private suspend fun fetch(): HomeLayoutPrefs? = if (online()) remote.fetch() else null

    private suspend fun read(account: String): HomeLayoutPrefs =
        Session.preferences.observeString(key = storeKey(account = account))
            .first()
            ?.let { HomeLayoutCodec.decodeFromString(value = it) }
            ?: HomeLayoutPrefs()

    private suspend fun write(
        account: String,
        layout: HomeLayoutPrefs,
    ) {
        Session.preferences.setString(
            key = storeKey(account = account),
            value = HomeLayoutCodec.encodeToString(layout = layout),
        )
    }

    private suspend fun isPending(account: String): Boolean =
        Session.preferences.observeString(key = pendingKey(account = account)).first() != null

    private suspend fun setPending(
        account: String,
        pending: Boolean,
    ) {
        Session.preferences.setString(
            key = pendingKey(account = account),
            value = if (pending) "1" else null,
        )
    }

    private fun online(): Boolean =
        !Session.browseLocalFiles.value && Session.accountConnection.value != null && Session.isConnected.value

    private fun storeKey(account: String) = "home_layout:$account"

    private fun pendingKey(account: String) = "home_layout_pending:$account"

    private companion object {
        const val LOCAL_ACCOUNT = "local"
    }
}
