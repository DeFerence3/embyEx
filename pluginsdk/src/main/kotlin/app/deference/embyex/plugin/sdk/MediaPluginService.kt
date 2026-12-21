package app.deference.embyex.plugin.sdk

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import android.os.RemoteCallbackList
import android.os.RemoteException
import app.deference.embyex.plugin.callback.IAccountCallback
import app.deference.embyex.plugin.callback.IHomeLayoutCallback
import app.deference.embyex.plugin.callback.IInfoCallback
import app.deference.embyex.plugin.callback.IItemCallback
import app.deference.embyex.plugin.callback.IItemPageCallback
import app.deference.embyex.plugin.callback.IPlaybackCallback
import app.deference.embyex.plugin.callback.IServerCallback
import app.deference.embyex.plugin.callback.IStatusCallback
import app.deference.embyex.plugin.callback.ITicketCallback
import app.deference.embyex.plugin.callback.IUserDataCallback
import app.deference.embyex.plugin.request.ChildrenRequestParcel
import app.deference.embyex.plugin.request.HomeLayoutRequestParcel
import app.deference.embyex.plugin.request.InfoRequestParcel
import app.deference.embyex.plugin.request.ItemRequestParcel
import app.deference.embyex.plugin.request.LibrariesRequestParcel
import app.deference.embyex.plugin.request.PlaybackReportRequestParcel
import app.deference.embyex.plugin.request.PlaybackRequestParcel
import app.deference.embyex.plugin.request.SearchRequestParcel
import app.deference.embyex.plugin.request.SectionRequestParcel
import app.deference.embyex.plugin.request.ServerInfoRequestParcel
import app.deference.embyex.plugin.request.SetHomeLayoutRequestParcel
import app.deference.embyex.plugin.request.SetUserDataRequestParcel
import app.deference.embyex.plugin.request.SignOutRequestParcel
import app.deference.embyex.plugin.request.TransferRequestParcel
import app.deference.embyex.plugin.request.UserDataRequestParcel
import app.deference.embyex.plugin.request.UserStateRequestParcel
import app.deference.embyex.plugin.request.VerifyAccountRequestParcel
import app.deference.embyex.plugin.sdk.internal.HostVerifier
import app.deference.embyex.plugin.sdk.internal.PluginRequests
import app.deference.embyex.plugin.sdk.internal.Reply
import app.deference.embyex.plugin.sdk.internal.RequestKey
import app.deference.embyex.plugin.sdk.internal.errorParcel
import app.deference.embyex.plugin.sdk.internal.orInvalid
import app.deference.embyex.plugin.sdk.internal.reply
import app.deference.embyex.plugin.sdk.internal.toErrorParcel
import app.deference.embyex.plugin.sdk.internal.toRequest
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.HomeLayout
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginCapability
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Base class of a plugin's media server service. Declare the subclass in the
 * manifest as described in docs/plugins/plugin-contract.md.
 *
 * Each call runs as a coroutine on [Dispatchers.IO] and is cancelled when EmbyEx
 * cancels it or the service is destroyed. Throw [PluginException] to report an
 * error EmbyEx can act on; any other exception reaches EmbyEx as
 * [ErrorCode.INTERNAL] without its message.
 *
 * Required methods are abstract. Optional methods answer [ErrorCode.UNSUPPORTED]
 * until overridden; override one and list its [PluginCapability] in [capabilities],
 * or EmbyEx never calls it.
 */
public abstract class MediaPluginService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requests = PluginRequests(
        scope = scope,
        onFailure = ::onRequestFailed,
    )
    private val listeners = RemoteCallbackList<IPluginEvents>()
    private val binder = PluginBinder()

    /** Set in [onBind], which runs before EmbyEx holds the binder, so every call sees it. */
    @Volatile
    private var hostVerifier: HostVerifier? = null

    /** The name EmbyEx shows for this plugin. */
    protected abstract val displayName: String

    /** The optional features this plugin overrides. */
    protected abstract val capabilities: Set<PluginCapability>

    /** The version EmbyEx shows next to [displayName]. */
    protected open val versionName: String? = null

    /**
     * SHA-256 digests of the signing certificates of the EmbyEx builds this plugin
     * answers, as hex with or without colons. A malformed entry makes binding fail.
     */
    protected open val trustedHostCertificates: Set<String> = PluginContract.EMBYEX_CERTIFICATES_SHA256

    /**
     * Also answer an EmbyEx build signed with this plugin's own key, for example
     * when one developer builds both apps with the same debug key. Off by default.
     */
    protected open val trustSameSignerHost: Boolean = false

    /** Checks the account still works and describes it. */
    protected abstract suspend fun verifyAccount(request: VerifyAccountRequest): AccountState

    /** The account's libraries. */
    protected abstract suspend fun getLibraries(request: LibrariesRequest): ItemPage

    /** One page of a Home screen row. */
    protected abstract suspend fun getSection(request: SectionRequest): ItemPage

    /** One page of the items inside a library, folder, series or season. */
    protected abstract suspend fun getChildren(request: ChildrenRequest): ItemPage

    /** One item with streams, sources and people filled in. */
    protected abstract suspend fun getItem(request: ItemRequest): MediaItem

    /** How to stream an item. */
    protected abstract suspend fun resolvePlayback(request: PlaybackRequest): PlaybackInfo

    /** Forgets the account's credentials. Called when the user removes the account. */
    protected open suspend fun signOut(request: SignOutRequest): Unit = unsupported()

    /** Server details. Capability: [PluginCapability.SERVER_INFO]. */
    protected open suspend fun getServerInfo(request: ServerInfoRequest): ServerSummary = unsupported()

    /** Capability: [PluginCapability.SEARCH]. */
    protected open suspend fun search(request: SearchRequest): ItemPage = unsupported()

    /**
     * Capabilities: [PluginCapability.FAVORITES], [PluginCapability.PLAYED_STATE]
     * and [PluginCapability.HIDE_FROM_RESUME], one per [UserStateRequest.kind].
     */
    protected open suspend fun setUserState(request: UserStateRequest): Unit = unsupported()

    /** Capability: [PluginCapability.PROGRESS]. */
    protected open suspend fun reportPlayback(request: PlaybackReportRequest): Unit = unsupported()

    /** Capability: [PluginCapability.DOWNLOADS]. */
    protected open suspend fun resolveTransfer(request: TransferRequest): StreamTicket = unsupported()

    /** Capability: [PluginCapability.USER_DATA_SYNC]. */
    protected open suspend fun getUserData(request: UserDataRequest): UserData = unsupported()

    /** Capability: [PluginCapability.USER_DATA_SYNC]. */
    protected open suspend fun setUserData(request: SetUserDataRequest): Unit = unsupported()

    /** The stored layout, or null when none is stored. Capability: [PluginCapability.HOME_LAYOUT_SYNC]. */
    protected open suspend fun getHomeLayout(request: HomeLayoutRequest): HomeLayout? = unsupported()

    /** Capability: [PluginCapability.HOME_LAYOUT_SYNC]. */
    protected open suspend fun setHomeLayout(request: SetHomeLayoutRequest): Unit = unsupported()

    /** Called for every failed request except cancellation, for example to log it. Never log tokens. */
    protected open fun onRequestFailed(exception: Exception) {}

    /** Tells EmbyEx that something in the account changed on the server, so it reloads. */
    protected fun notifyChanged(accountId: String) {
        broadcast { it.onChanged(accountId) }
    }

    /** Tells EmbyEx that the account needs a new sign-in. */
    protected fun notifyAccountInvalid(accountId: String) {
        broadcast { it.onAccountInvalid(accountId) }
    }

    final override fun onBind(intent: Intent?): IBinder {
        hostVerifier = HostVerifier(
            packageManager = packageManager,
            certificates = trustedHostCertificates,
            trustSameSigner = trustSameSignerHost,
        )
        return binder
    }

    override fun onDestroy() {
        scope.cancel()
        listeners.kill()
        super.onDestroy()
    }

    private fun broadcast(send: (IPluginEvents) -> Unit) {
        synchronized(listeners) {
            val count = listeners.beginBroadcast()
            try {
                for (index in 0 until count) {
                    try {
                        send(listeners.getBroadcastItem(index))
                    } catch (_: RemoteException) {
                        // RemoteCallbackList removes listeners whose process died.
                    }
                }
            } finally {
                listeners.finishBroadcast()
            }
        }
    }

    private fun pluginInfo(): PluginInfo = PluginInfo(
        apiVersion = PluginContract.API_VERSION,
        displayName = displayName,
        versionName = versionName,
        capabilities = capabilities,
    )

    /**
     * True when the caller holds the bind permission and is signed with a trusted
     * certificate. Must run on the binder thread of the incoming call.
     */
    private fun isHost(): Boolean {
        val verifier = hostVerifier ?: return false
        return checkCallingPermission(PluginContract.PERMISSION_BIND) == PackageManager.PERMISSION_GRANTED &&
            verifier.isTrusted(uid = Binder.getCallingUid())
    }

    /** Must run on the binder thread of the incoming call. */
    private fun <R, T> handle(
        requestId: Long?,
        reply: Reply<T>,
        parse: () -> R,
        work: suspend (R) -> T,
    ) {
        if (!isHost()) {
            reply.failure(error = errorParcel(code = ErrorCode.ACCESS_DENIED))
            return
        }
        if (requestId == null) {
            reply.failure(error = errorParcel(code = ErrorCode.INVALID_REQUEST))
            return
        }
        val request = try {
            parse()
        } catch (exception: PluginException) {
            reply.failure(error = exception.toErrorParcel())
            return
        }
        requests.start(
            key = RequestKey(
                callerUid = Binder.getCallingUid(),
                requestId = requestId,
            ),
            reply = reply,
            work = { work(request) },
        )
    }

    private inner class PluginBinder : IMediaPlugin.Stub() {
        private val service = this@MediaPluginService

        override fun getInfo(
            request: InfoRequestParcel?,
            callback: IInfoCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = {},
                work = { pluginInfo() },
            )
        }

        override fun registerEvents(events: IPluginEvents?) {
            if (events == null || !isHost()) return
            listeners.register(events)
        }

        override fun unregisterEvents(events: IPluginEvents?) {
            if (events == null) return
            listeners.unregister(events)
        }

        override fun cancel(requestId: Long) {
            if (!isHost()) return
            requests.cancel(
                key = RequestKey(
                    callerUid = Binder.getCallingUid(),
                    requestId = requestId,
                ),
            )
        }

        override fun verifyAccount(
            request: VerifyAccountRequestParcel?,
            callback: IAccountCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.verifyAccount(request = it) },
            )
        }

        override fun signOut(
            request: SignOutRequestParcel?,
            callback: IStatusCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.signOut(request = it) },
            )
        }

        override fun getServerInfo(
            request: ServerInfoRequestParcel?,
            callback: IServerCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getServerInfo(request = it) },
            )
        }

        override fun getLibraries(
            request: LibrariesRequestParcel?,
            callback: IItemPageCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getLibraries(request = it) },
            )
        }

        override fun getSection(
            request: SectionRequestParcel?,
            callback: IItemPageCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getSection(request = it) },
            )
        }

        override fun getChildren(
            request: ChildrenRequestParcel?,
            callback: IItemPageCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getChildren(request = it) },
            )
        }

        override fun search(
            request: SearchRequestParcel?,
            callback: IItemPageCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.search(request = it) },
            )
        }

        override fun getItem(
            request: ItemRequestParcel?,
            callback: IItemCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getItem(request = it) },
            )
        }

        override fun setUserState(
            request: UserStateRequestParcel?,
            callback: IStatusCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.setUserState(request = it) },
            )
        }

        override fun resolvePlayback(
            request: PlaybackRequestParcel?,
            callback: IPlaybackCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.resolvePlayback(request = it) },
            )
        }

        override fun reportPlayback(
            request: PlaybackReportRequestParcel?,
            callback: IStatusCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.reportPlayback(request = it) },
            )
        }

        override fun resolveTransfer(
            request: TransferRequestParcel?,
            callback: ITicketCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.resolveTransfer(request = it) },
            )
        }

        override fun getUserData(
            request: UserDataRequestParcel?,
            callback: IUserDataCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getUserData(request = it) },
            )
        }

        override fun setUserData(
            request: SetUserDataRequestParcel?,
            callback: IStatusCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.setUserData(request = it) },
            )
        }

        override fun getHomeLayout(
            request: HomeLayoutRequestParcel?,
            callback: IHomeLayoutCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.getHomeLayout(request = it) },
            )
        }

        override fun setHomeLayout(
            request: SetHomeLayoutRequestParcel?,
            callback: IStatusCallback?,
        ) {
            val reply = callback?.reply() ?: return
            handle(
                requestId = request?.requestId,
                reply = reply,
                parse = { request.orInvalid().toRequest() },
                work = { service.setHomeLayout(request = it) },
            )
        }
    }

    private companion object {
        fun unsupported(): Nothing = throw PluginException(code = ErrorCode.UNSUPPORTED)
    }
}
