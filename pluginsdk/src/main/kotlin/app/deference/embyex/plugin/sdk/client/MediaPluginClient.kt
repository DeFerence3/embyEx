package app.deference.embyex.plugin.sdk.client

import android.os.DeadObjectException
import android.os.IBinder
import android.os.RemoteException
import android.os.SystemClock
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.PluginException
import app.deference.embyex.plugin.sdk.internal.PendingCall
import app.deference.embyex.plugin.sdk.internal.accountCallback
import app.deference.embyex.plugin.sdk.internal.homeLayoutCallback
import app.deference.embyex.plugin.sdk.internal.infoCallback
import app.deference.embyex.plugin.sdk.internal.infoRequestParcel
import app.deference.embyex.plugin.sdk.internal.itemCallback
import app.deference.embyex.plugin.sdk.internal.pageCallback
import app.deference.embyex.plugin.sdk.internal.playbackCallback
import app.deference.embyex.plugin.sdk.internal.serverCallback
import app.deference.embyex.plugin.sdk.internal.singleLineOrNull
import app.deference.embyex.plugin.sdk.internal.statusCallback
import app.deference.embyex.plugin.sdk.internal.ticketCallback
import app.deference.embyex.plugin.sdk.internal.toParcel
import app.deference.embyex.plugin.sdk.internal.userDataCallback
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.HomeLayout
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginInfo
import app.deference.embyex.plugin.sdk.model.ServerSummary
import app.deference.embyex.plugin.sdk.model.StreamTicket
import app.deference.embyex.plugin.sdk.model.UserData
import app.deference.embyex.plugin.sdk.request.ChildrenRequest
import app.deference.embyex.plugin.sdk.request.HomeLayoutRequest
import app.deference.embyex.plugin.sdk.request.ItemRequest
import app.deference.embyex.plugin.sdk.request.LibrariesRequest
import app.deference.embyex.plugin.sdk.request.PlaybackReportRequest
import app.deference.embyex.plugin.sdk.request.PlaybackRequest
import app.deference.embyex.plugin.sdk.request.SearchRequest
import app.deference.embyex.plugin.sdk.request.SectionRequest
import app.deference.embyex.plugin.sdk.request.ServerInfoRequest
import app.deference.embyex.plugin.sdk.request.SetHomeLayoutRequest
import app.deference.embyex.plugin.sdk.request.SetUserDataRequest
import app.deference.embyex.plugin.sdk.request.SignOutRequest
import app.deference.embyex.plugin.sdk.request.TransferRequest
import app.deference.embyex.plugin.sdk.request.UserDataRequest
import app.deference.embyex.plugin.sdk.request.UserStateRequest
import app.deference.embyex.plugin.sdk.request.VerifyAccountRequest
import app.deference.embyex.plugin.service.IMediaPlugin
import app.deference.embyex.plugin.service.IPluginEvents
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * EmbyEx's view of one bound plugin. Every call is main-safe: it sends a oneway
 * transaction and suspends until the plugin calls back.
 *
 * Failures:
 * - [PluginException] when the plugin reports an error, when a single result
 *   breaks the contract ([ErrorCode.INTERNAL]), or when no answer arrives within
 *   the call timeout ([ErrorCode.TIMEOUT]).
 * - [RemoteException], including [DeadObjectException], when the transaction
 *   fails, usually because the plugin process died. Rebind and create a new client.
 *
 * Cancelling a call tells the plugin to stop its work. List entries that break
 * the contract are dropped rather than failing the whole call. This client checks
 * structure only; trust decisions such as size caps stay with EmbyEx.
 */
public class MediaPluginClient private constructor(
    private val plugin: IMediaPlugin,
    private val callTimeout: Duration,
) {
    public suspend fun getInfo(): PluginInfo = call { requestId, pending ->
        plugin.getInfo(
            infoRequestParcel(requestId = requestId),
            pending.infoCallback(),
        )
    }

    public suspend fun verifyAccount(request: VerifyAccountRequest): AccountState = call { requestId, pending ->
        plugin.verifyAccount(
            request.toParcel(requestId = requestId),
            pending.accountCallback(),
        )
    }

    public suspend fun signOut(request: SignOutRequest): Unit = call { requestId, pending ->
        plugin.signOut(
            request.toParcel(requestId = requestId),
            pending.statusCallback(),
        )
    }

    public suspend fun getServerInfo(request: ServerInfoRequest): ServerSummary = call { requestId, pending ->
        plugin.getServerInfo(
            request.toParcel(requestId = requestId),
            pending.serverCallback(),
        )
    }

    public suspend fun getLibraries(request: LibrariesRequest): ItemPage = call { requestId, pending ->
        plugin.getLibraries(
            request.toParcel(requestId = requestId),
            pending.pageCallback(),
        )
    }

    public suspend fun getSection(request: SectionRequest): ItemPage = call { requestId, pending ->
        plugin.getSection(
            request.toParcel(requestId = requestId),
            pending.pageCallback(),
        )
    }

    public suspend fun getChildren(request: ChildrenRequest): ItemPage = call { requestId, pending ->
        plugin.getChildren(
            request.toParcel(requestId = requestId),
            pending.pageCallback(),
        )
    }

    public suspend fun search(request: SearchRequest): ItemPage = call { requestId, pending ->
        plugin.search(
            request.toParcel(requestId = requestId),
            pending.pageCallback(),
        )
    }

    public suspend fun getItem(request: ItemRequest): MediaItem = call { requestId, pending ->
        plugin.getItem(
            request.toParcel(requestId = requestId),
            pending.itemCallback(),
        )
    }

    public suspend fun setUserState(request: UserStateRequest): Unit = call { requestId, pending ->
        plugin.setUserState(
            request.toParcel(requestId = requestId),
            pending.statusCallback(),
        )
    }

    public suspend fun resolvePlayback(request: PlaybackRequest): PlaybackInfo = call { requestId, pending ->
        plugin.resolvePlayback(
            request.toParcel(requestId = requestId),
            pending.playbackCallback(),
        )
    }

    public suspend fun reportPlayback(request: PlaybackReportRequest): Unit = call { requestId, pending ->
        plugin.reportPlayback(
            request.toParcel(requestId = requestId),
            pending.statusCallback(),
        )
    }

    public suspend fun resolveTransfer(request: TransferRequest): StreamTicket = call { requestId, pending ->
        plugin.resolveTransfer(
            request.toParcel(requestId = requestId),
            pending.ticketCallback(),
        )
    }

    public suspend fun getUserData(request: UserDataRequest): UserData = call { requestId, pending ->
        plugin.getUserData(
            request.toParcel(requestId = requestId),
            pending.userDataCallback(),
        )
    }

    public suspend fun setUserData(request: SetUserDataRequest): Unit = call { requestId, pending ->
        plugin.setUserData(
            request.toParcel(requestId = requestId),
            pending.statusCallback(),
        )
    }

    /** null when the server stores no layout. */
    public suspend fun getHomeLayout(request: HomeLayoutRequest): HomeLayout? = call { requestId, pending ->
        plugin.getHomeLayout(
            request.toParcel(requestId = requestId),
            pending.homeLayoutCallback(),
        )
    }

    public suspend fun setHomeLayout(request: SetHomeLayoutRequest): Unit = call { requestId, pending ->
        plugin.setHomeLayout(
            request.toParcel(requestId = requestId),
            pending.statusCallback(),
        )
    }

    /**
     * The plugin's events while collected. Registration ends when collection stops.
     * The flow fails with [DeadObjectException] when the plugin process dies.
     * Events beyond the buffer are dropped, because they are hints.
     */
    public fun events(): Flow<PluginEvent> = callbackFlow {
        val listener = object : IPluginEvents.Stub() {
            override fun onChanged(accountId: String?) {
                accountId.singleLineOrNull()?.let { trySend(PluginEvent.Changed(accountId = it)) }
            }

            override fun onAccountInvalid(accountId: String?) {
                accountId.singleLineOrNull()?.let { trySend(PluginEvent.AccountInvalid(accountId = it)) }
            }
        }
        val binder = plugin.asBinder()
        val deathRecipient = IBinder.DeathRecipient { close(cause = DeadObjectException()) }
        binder.linkToDeath(
            deathRecipient,
            0,
        )
        plugin.registerEvents(listener)
        awaitClose {
            binder.unlinkToDeath(
                deathRecipient,
                0,
            )
            try {
                plugin.unregisterEvents(listener)
            } catch (_: RemoteException) {
                // The plugin process is gone, and the registration with it.
            }
        }
    }

    private suspend fun <T> call(send: (requestId: Long, pending: PendingCall<T>) -> Unit): T {
        val requestId = requestIds.incrementAndGet()
        return try {
            withTimeout(timeout = callTimeout) {
                suspendCancellableCoroutine { continuation ->
                    val pending = PendingCall(continuation = continuation)
                    try {
                        send(
                            requestId,
                            pending,
                        )
                    } catch (exception: RemoteException) {
                        pending.fail(exception = exception)
                        return@suspendCancellableCoroutine
                    }
                    continuation.invokeOnCancellation { cancelQuietly(requestId = requestId) }
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            // A timeout of an enclosing scope cancels this coroutine too; let that one propagate.
            currentCoroutineContext().ensureActive()
            throw PluginException(
                code = ErrorCode.TIMEOUT,
                cause = timeout,
            )
        }
    }

    private fun cancelQuietly(requestId: Long) {
        try {
            plugin.cancel(requestId)
        } catch (_: RemoteException) {
            // The plugin process is gone, and its work with it.
        }
    }

    public companion object {
        /** How long a call waits for the plugin's answer by default. */
        public val DEFAULT_CALL_TIMEOUT: Duration = 30.seconds

        /**
         * Shared by all clients and seeded from the boot clock, so ids stay unique
         * across rebinds and across EmbyEx process restarts.
         */
        private val requestIds = AtomicLong(SystemClock.elapsedRealtimeNanos())

        /** Wraps the binder received in ServiceConnection.onServiceConnected. */
        public fun from(
            binder: IBinder,
            callTimeout: Duration = DEFAULT_CALL_TIMEOUT,
        ): MediaPluginClient = MediaPluginClient(
            plugin = IMediaPlugin.Stub.asInterface(binder),
            callTimeout = callTimeout,
        )
    }
}
