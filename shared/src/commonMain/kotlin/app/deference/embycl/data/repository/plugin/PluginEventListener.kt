package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.repository.AccountSession
import app.deference.embycl.domain.repository.DownloadEnvironment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Listens to the active plugin account's events while the app is visible, which keeps the plugin bound meanwhile.
 * A content change reloads Home, Libraries and Search, at most once every [MIN_CHANGE_INTERVAL] however often the
 * plugin sends it. An invalid account is expired, as a 401 does for Emby. When the plugin can't be reached or its
 * process dies, it listens again after a delay that grows to [LAST_RETRY_DELAY].
 */
@Single
internal class PluginEventListener(
    private val backend: PluginBackend,
    private val environment: DownloadEnvironment,
    private val session: AccountSession,
    private val catalog: PluginCatalogRepository,
    private val images: PluginImageAccessStore,
) {
    /** Runs until cancelled. [foreground] says whether the app is visible. */
    suspend fun run(foreground: StateFlow<Boolean>) {
        combine(
            foreground,
            environment.connection,
        ) { visible, connection ->
            when (connection) {
                is AccountConnection.Plugin -> connection.takeIf { visible }
                is AccountConnection.Emby, null -> null
            }
        }
            .distinctUntilChanged()
            .collectLatest { account -> if (account != null) listen(account = account) }
    }

    /** Ends only when cancelled: by the app leaving the foreground, or another account becoming active. */
    private suspend fun listen(account: AccountConnection.Plugin) = coroutineScope {
        val changes = Channel<Unit>(capacity = Channel.CONFLATED)
        launch {
            changes.consumeEach {
                catalog.contentChanged()
                delay(duration = MIN_CHANGE_INTERVAL)
            }
        }
        var retryDelay = FIRST_RETRY_DELAY
        while (true) {
            val started = TimeSource.Monotonic.markNow()
            try {
                backend.events(account = account).collect { event ->
                    when (event) {
                        PluginAccountEvent.CHANGED -> changes.trySend(element = Unit)
                        PluginAccountEvent.ACCOUNT_INVALID -> expire(account = account)
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                // The plugin is unreachable, not approved any more, or died: listen again after the delay.
            }
            if (started.elapsedNow() >= STEADY_LISTENING) retryDelay = FIRST_RETRY_DELAY
            delay(duration = retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(maximumValue = LAST_RETRY_DELAY)
        }
    }

    /** Expiring clears the active connection, which stops this listener. */
    private fun expire(account: AccountConnection.Plugin) {
        images.remember(
            pluginId = account.pluginId,
            accountId = account.accountId,
            access = PluginImageAccess(),
        )
        session.expire(connection = account)
    }

    private companion object {
        val MIN_CHANGE_INTERVAL = 5.seconds
        val FIRST_RETRY_DELAY = 5.seconds
        val LAST_RETRY_DELAY = 5.minutes

        /** Listening that lasted this long before failing starts the delays over. */
        val STEADY_LISTENING = 1.minutes
    }
}
