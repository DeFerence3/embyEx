package app.deference.embycl.data.repository.plugin

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.DeadObjectException
import android.os.IBinder
import app.deference.embycl.core.di.APPLICATION_SCOPE
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embyex.plugin.sdk.PluginContract
import app.deference.embyex.plugin.sdk.client.MediaPluginClient
import app.deference.embyex.plugin.sdk.model.PluginInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Binds approved plugins and runs calls against them. Each plugin has at most one
 * binding, made on first use and released [IDLE_TIMEOUT] after its last call ends.
 *
 * Before every call it checks that the plugin is still approved, installed,
 * compatible and signed with the approved certificate. Android up to 7.1 has no
 * `onBindingDied`, so an update could otherwise reconnect to new code unchecked.
 * When the plugin process dies, calls in flight fail at once with
 * [PluginUnavailableReason.DIED] instead of waiting for their timeout; the next
 * call binds again.
 */
@Single
internal class PluginConnectionManager(
    context: Context,
    private val discovery: AndroidPluginDiscovery,
    private val trust: PluginTrustStore,
    @Named(APPLICATION_SCOPE) private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()

    /** Guarded by [mutex]. */
    private val connections = mutableMapOf<PluginId, Connection>()

    /**
     * Runs [block] with a client for [id], binding first when needed.
     *
     * Throws [PluginUnavailableException] when the plugin can't be reached, and
     * whatever [block] throws, such as `PluginException` for errors the plugin reports.
     */
    suspend fun <T> withClient(
        id: PluginId,
        block: suspend (MediaPluginClient) -> T,
    ): T = withBound(id = id) { bound -> block(bound.client) }

    /**
     * The plugin's name, version and features. Fetched once per binding: updating
     * a plugin restarts it, which binds it again. Throws like [withClient].
     */
    suspend fun info(id: PluginId): PluginInfo = withBound(id = id) { bound ->
        bound.info ?: bound.client.getInfo().also { bound.info = it }
    }

    private suspend fun <T> withBound(
        id: PluginId,
        block: suspend (Bound) -> T,
    ): T {
        val plugin = verified(id = id)
        val connection = acquire(plugin = plugin)
        try {
            val bound = withTimeoutOrNull(timeout = BIND_TIMEOUT) { connection.session.await() }
                ?: throw PluginUnavailableException(reason = PluginUnavailableReason.BIND_FAILED)
            return coroutineScope {
                val work = async { block(bound) }
                select<T> {
                    work.onAwait { it }
                    bound.lost.onAwait {
                        work.cancel()
                        throw PluginUnavailableException(reason = PluginUnavailableReason.DIED)
                    }
                }
            }
        } catch (exception: DeadObjectException) {
            throw PluginUnavailableException(
                reason = PluginUnavailableReason.DIED,
                cause = exception,
            )
        } finally {
            withContext(context = NonCancellable) { release(connection = connection) }
        }
    }

    /** Unbinds [id] at once, for example after the user revokes it. Calls in flight fail with [PluginUnavailableReason.DIED]. */
    suspend fun disconnect(id: PluginId) {
        val connection = mutex.withLock { connections.remove(key = id) } ?: return
        connection.close()
    }

    /**
     * The installed plugin, after checking that it is approved, compatible and
     * still signed with the approved certificate.
     *
     * @throws PluginUnavailableException when any check fails.
     */
    suspend fun verified(id: PluginId): InstalledPlugin {
        val approval = trust.approvals.first()[id]
            ?: throw PluginUnavailableException(reason = PluginUnavailableReason.NOT_APPROVED)
        val plugin = discovery.find(id = id)
            ?: throw PluginUnavailableException(reason = PluginUnavailableReason.NOT_INSTALLED)
        if (plugin.incompatibility != null) {
            throw PluginUnavailableException(reason = PluginUnavailableReason.INCOMPATIBLE)
        }
        val signed = discovery.isSignedWith(
            id = id,
            certificateSha256 = approval.certificateSha256,
        )
        if (!signed) throw PluginUnavailableException(reason = PluginUnavailableReason.SIGNATURE_CHANGED)
        return plugin
    }

    private suspend fun acquire(plugin: InstalledPlugin): Connection = mutex.withLock {
        val existing = connections[plugin.id]
        val connection = if (existing != null && existing.service == plugin.service) {
            existing
        } else {
            existing?.close()
            bind(plugin = plugin).also { connections[plugin.id] = it }
        }
        connection.activeCalls++
        connection.idleRelease?.cancel()
        connection.idleRelease = null
        connection
    }

    /** Called with [mutex] held. */
    private fun bind(plugin: InstalledPlugin): Connection {
        val connection = Connection(
            id = plugin.id,
            service = plugin.service,
        )
        val intent = Intent(PluginContract.ACTION_MEDIA_SERVER).setComponent(plugin.service)
        val bound = try {
            appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        } catch (exception: SecurityException) {
            connection.close()
            throw PluginUnavailableException(
                reason = PluginUnavailableReason.BIND_FAILED,
                cause = exception,
            )
        }
        if (!bound) {
            // Android asks callers to unbind even when binding failed.
            connection.close()
            throw PluginUnavailableException(reason = PluginUnavailableReason.BIND_FAILED)
        }
        return connection
    }

    private suspend fun release(connection: Connection) {
        mutex.withLock {
            connection.activeCalls--
            if (connection.activeCalls > 0 || connections[connection.id] !== connection) return
            connection.idleRelease = scope.launch {
                delay(duration = IDLE_TIMEOUT)
                mutex.withLock {
                    if (connection.activeCalls > 0 || connections[connection.id] !== connection) return@withLock
                    connections.remove(key = connection.id)
                    connection.close()
                }
            }
        }
    }

    /** Drops [connection] after Android ended its binding for good. */
    private fun forget(connection: Connection) {
        scope.launch {
            mutex.withLock {
                if (connections[connection.id] === connection) connections.remove(key = connection.id)
            }
            connection.close()
        }
    }

    /** A live binder, a signal that completes when it dies, and the plugin info once fetched. */
    private class Bound(
        val client: MediaPluginClient,
        val lost: CompletableDeferred<Unit> = CompletableDeferred(),
    ) {
        @Volatile
        var info: PluginInfo? = null
    }

    /**
     * One binding. Android calls the [ServiceConnection] methods on the main thread.
     * [close] runs elsewhere, but only after the connection left [connections], so
     * no new call can pick up what it replaces. [activeCalls] and [idleRelease] are
     * guarded by [mutex].
     */
    private inner class Connection(
        val id: PluginId,
        val service: ComponentName,
    ) : ServiceConnection {
        /** The current binder, or a pending one while (re)connecting. */
        @Volatile
        var session: CompletableDeferred<Bound> = CompletableDeferred()
        var activeCalls = 0
        var idleRelease: Job? = null

        @Volatile
        private var current: Bound? = null

        override fun onServiceConnected(
            name: ComponentName,
            binder: IBinder,
        ) {
            val bound = Bound(client = MediaPluginClient.from(binder = binder))
            current = bound
            if (!session.complete(value = bound)) session = CompletableDeferred(value = bound)
        }

        /** The plugin process died. Android binds again on its own when the plugin restarts. */
        override fun onServiceDisconnected(name: ComponentName) {
            markLost()
        }

        override fun onBindingDied(name: ComponentName) {
            markLost()
            forget(connection = this)
        }

        /** The plugin returned no binder. `MediaPluginService` never does, so the app is broken. */
        override fun onNullBinding(name: ComponentName) {
            session.completeExceptionally(
                exception = PluginUnavailableException(reason = PluginUnavailableReason.BIND_FAILED),
            )
            forget(connection = this)
        }

        fun close() {
            markLost()
            session.completeExceptionally(
                exception = PluginUnavailableException(reason = PluginUnavailableReason.DIED),
            )
            idleRelease?.cancel()
            try {
                appContext.unbindService(this)
            } catch (_: IllegalArgumentException) {
                // Already unbound.
            }
        }

        /** Fails calls on the old binder, and makes new calls wait for the next one. */
        private fun markLost() {
            current?.lost?.complete(value = Unit)
            current = null
            if (session.isCompleted) session = CompletableDeferred()
        }
    }

    private companion object {
        val BIND_TIMEOUT = 10.seconds
        val IDLE_TIMEOUT = 1.minutes
    }
}
