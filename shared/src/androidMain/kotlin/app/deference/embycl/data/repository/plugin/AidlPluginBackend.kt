package app.deference.embycl.data.repository.plugin

import android.os.RemoteException
import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.PlaybackEvent
import app.deference.embycl.domain.model.ServerInfo
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginStatus
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.PluginException
import app.deference.embyex.plugin.sdk.client.MediaPluginClient
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.HomeLayout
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
import app.deference.embyex.plugin.sdk.request.UserStateRequest
import app.deference.embyex.plugin.sdk.request.VerifyAccountRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.Single
import kotlin.time.Duration

/**
 * Plugins as Android apps bound over AIDL. [AndroidPluginDiscovery] finds them,
 * [PluginTrustStore] remembers approvals, and [PluginConnectionManager] checks
 * both again before every call. Results pass [PluginModelMapper], which applies
 * EmbyEx's own limits on top of the SDK's structural checks.
 */
@Single(binds = [PluginBackend::class])
internal class AidlPluginBackend(
    private val discovery: AndroidPluginDiscovery,
    private val trust: PluginTrustStore,
    private val connections: PluginConnectionManager,
) : PluginBackend {
    override val plugins: Flow<List<Plugin>> = combine(
        flow = discovery.installed,
        flow2 = trust.approvals,
    ) { installed, approvals ->
        val listed = installed.map { plugin ->
            plugin.toPlugin(
                status = status(
                    plugin = plugin,
                    approval = approvals[plugin.id],
                ),
            )
        }
        val installedIds = installed.map { it.id }.toSet()
        val uninstalled = approvals.values
            .filter { it.id !in installedIds }
            .map { it.toUninstalledPlugin() }
        (listed + uninstalled).sortedBy { it.name.lowercase() }
    }

    override suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult {
        val plugin = discovery.find(id = id) ?: return PluginApprovalResult.NotInstalled
        if (plugin.certificateSha256 != certificateSha256) return PluginApprovalResult.CertificateChanged
        trust.approve(
            approval = PluginApproval(
                id = id,
                certificateSha256 = certificateSha256,
                name = plugin.name,
                versionName = plugin.versionName,
            ),
        )
        return PluginApprovalResult.Approved
    }

    override suspend fun revoke(id: PluginId) {
        trust.revoke(id = id)
        connections.disconnect(id = id)
    }

    override suspend fun signInScreenAddress(id: PluginId): String? = try {
        connections.verified(id = id).setupActivity?.flattenToString()
    } catch (_: PluginUnavailableException) {
        null
    }

    override suspend fun verifyAccount(
        id: PluginId,
        accountId: String,
    ): PluginAccountCheck {
        // The id came from the plugin's setup screen; don't send or store one EmbyEx won't keep.
        if (!PluginTrustPolicy.isStorableId(value = accountId)) return PluginAccountCheck.Unavailable
        val state = try {
            failingAsPluginCall {
                connections.withClient(id = id) { client ->
                    client.verifyAccount(request = VerifyAccountRequest(accountId = accountId))
                }
            }
        } catch (exception: PluginCallException) {
            return accountCheck(failure = exception.failure)
        }
        return when (state) {
            is AccountState.Connected -> PluginModelMapper
                .account(
                    info = state.account,
                    id = id,
                    accountId = accountId,
                )
                ?.let { PluginAccountCheck.Connected(account = it) }
                ?: PluginAccountCheck.Unavailable
            AccountState.SignInRequired -> PluginAccountCheck.SignInRequired
            AccountState.WrongServer -> PluginAccountCheck.WrongServer
            AccountState.Unavailable -> PluginAccountCheck.Unavailable
        }
    }

    override suspend fun details(id: PluginId): PluginDetails = failingAsPluginCall {
        PluginModelMapper.details(info = connections.info(id = id))
    }

    override suspend fun serverInfo(account: AccountConnection.Plugin): ServerInfo = call(account = account) { client ->
        val request = ServerInfoRequest(accountId = account.accountId)
        PluginModelMapper.serverInfo(summary = client.getServerInfo(request = request))
    }

    override suspend fun libraries(account: AccountConnection.Plugin): List<MediaItem> = call(account = account) { client ->
        val request = LibrariesRequest(accountId = account.accountId)
        PluginModelMapper.libraries(page = client.getLibraries(request = request))
    }

    override suspend fun section(
        account: AccountConnection.Plugin,
        section: PluginSection,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage = call(account = account) { client ->
        val request = SectionRequest(
            accountId = account.accountId,
            section = PluginModelMapper.section(section = section),
            startIndex = startIndex,
            limit = limit,
        )
        PluginModelMapper.page(
            page = client.getSection(request = request),
            limit = limit,
        )
    }

    override suspend fun children(
        account: AccountConnection.Plugin,
        parentId: String,
        startIndex: Int,
        limit: Int,
    ): PluginItemPage = call(account = account) { client ->
        val request = ChildrenRequest(
            accountId = account.accountId,
            parentId = parentId,
            startIndex = startIndex,
            limit = limit,
        )
        PluginModelMapper.page(
            page = client.getChildren(request = request),
            limit = limit,
        )
    }

    override suspend fun search(
        account: AccountConnection.Plugin,
        term: String,
        limit: Int,
    ): PluginItemPage = call(account = account) { client ->
        val request = SearchRequest(
            accountId = account.accountId,
            term = term,
            limit = limit,
        )
        PluginModelMapper.page(
            page = client.search(request = request),
            limit = limit,
        )
    }

    /** An item without a usable id, or with another item's id, breaks the contract. */
    override suspend fun item(
        account: AccountConnection.Plugin,
        itemId: String,
    ): MediaItem = call(account = account) { client ->
        val request = ItemRequest(
            accountId = account.accountId,
            itemId = itemId,
        )
        PluginModelMapper.item(item = client.getItem(request = request))
            ?.takeIf { it.id == itemId }
            ?: throw PluginCallException(failure = PluginFailure.UNAVAILABLE)
    }

    override suspend fun setUserState(
        account: AccountConnection.Plugin,
        itemId: String,
        state: PluginUserState,
        value: Boolean,
    ) = call(account = account) { client ->
        val request = UserStateRequest(
            accountId = account.accountId,
            itemId = itemId,
            kind = PluginModelMapper.userState(state = state),
            value = value,
        )
        client.setUserState(request = request)
    }

    override suspend fun resolvePlayback(
        account: AccountConnection.Plugin,
        itemId: String,
        startPosition: Duration,
    ): PluginPlayback = call(account = account) { client ->
        val request = PlaybackRequest(
            accountId = account.accountId,
            itemId = itemId,
            startPosition = startPosition.coerceAtLeast(minimumValue = Duration.ZERO),
        )
        PluginModelMapper.playback(info = client.resolvePlayback(request = request))
            ?: throw PluginCallException(failure = PluginFailure.UNAVAILABLE)
    }

    override suspend fun reportPlayback(
        account: AccountConnection.Plugin,
        itemId: String,
        event: PlaybackEvent,
        position: Duration,
        paused: Boolean,
        playSessionId: String?,
        mediaSourceId: String?,
    ) = call(account = account) { client ->
        val request = PlaybackReportRequest(
            accountId = account.accountId,
            itemId = itemId,
            event = PluginModelMapper.playbackEvent(event = event),
            position = position.coerceAtLeast(minimumValue = Duration.ZERO),
            paused = paused,
            playSessionId = playSessionId,
            mediaSourceId = mediaSourceId,
        )
        client.reportPlayback(request = request)
    }

    override suspend fun homeLayout(account: AccountConnection.Plugin): String? = call(account = account) { client ->
        val layout = client.getHomeLayout(request = HomeLayoutRequest(accountId = account.accountId)) ?: return@call null
        PluginTrustPolicy.homeLayoutOrNull(value = layout.value) ?: throw PluginCallException(failure = PluginFailure.UNAVAILABLE)
    }

    override suspend fun setHomeLayout(
        account: AccountConnection.Plugin,
        layout: String,
    ) = call(account = account) { client ->
        val request = SetHomeLayoutRequest(
            accountId = account.accountId,
            layout = HomeLayout(value = layout),
        )
        client.setHomeLayout(request = request)
    }

    // A channel flow: the connection manager runs the call in a child coroutine, which may not emit into a plain flow.
    override fun events(account: AccountConnection.Plugin): Flow<PluginAccountEvent> = channelFlow {
        call(account = account) { client ->
            client.events().collect { event ->
                PluginModelMapper.accountEvent(
                    event = event,
                    accountId = account.accountId,
                )?.let { send(element = it) }
            }
        }
    }

    /** A changed certificate wins over other problems, so the user sees the security warning first. */
    private suspend fun status(
        plugin: InstalledPlugin,
        approval: PluginApproval?,
    ): PluginStatus {
        val incompatibility = plugin.incompatibility
        val signatureChanged = approval != null && !discovery.isSignedWith(
            id = plugin.id,
            certificateSha256 = approval.certificateSha256,
        )
        return when {
            signatureChanged -> PluginStatus.SignatureChanged
            incompatibility != null -> PluginStatus.Incompatible(reason = incompatibility)
            approval == null -> PluginStatus.NeedsApproval
            else -> PluginStatus.Approved
        }
    }

    private suspend fun <T> call(
        account: AccountConnection.Plugin,
        block: suspend (MediaPluginClient) -> T,
    ): T = failingAsPluginCall {
        connections.withClient(
            id = account.pluginId,
            block = block,
        )
    }

    /** Turns every way a plugin call can fail into a [PluginCallException]. The plugin's own message is dropped. */
    private suspend fun <T> failingAsPluginCall(block: suspend () -> T): T = try {
        block()
    } catch (exception: PluginUnavailableException) {
        throw PluginCallException(
            failure = failure(reason = exception.reason),
            cause = exception,
        )
    } catch (exception: PluginException) {
        throw PluginCallException(
            failure = failure(code = exception.code),
            cause = exception,
        )
    } catch (exception: RemoteException) {
        throw PluginCallException(
            failure = PluginFailure.UNAVAILABLE,
            cause = exception,
        )
    }

    private companion object {
        fun InstalledPlugin.toPlugin(status: PluginStatus): Plugin = Plugin(
            id = id,
            name = name,
            versionName = versionName,
            certificateSha256 = certificateSha256,
            status = status,
        )

        fun PluginApproval.toUninstalledPlugin(): Plugin = Plugin(
            id = id,
            name = name,
            versionName = versionName,
            certificateSha256 = certificateSha256,
            status = PluginStatus.NotInstalled,
        )

        /** What a failed account check means for signing in or reconnecting. */
        fun accountCheck(failure: PluginFailure): PluginAccountCheck = when (failure) {
            PluginFailure.NOT_APPROVED -> PluginAccountCheck.NotApproved
            PluginFailure.SIGN_IN_REQUIRED,
            PluginFailure.NOT_FOUND,
            -> PluginAccountCheck.SignInRequired
            PluginFailure.WRONG_SERVER -> PluginAccountCheck.WrongServer
            PluginFailure.NOT_INSTALLED,
            PluginFailure.UNSUPPORTED,
            PluginFailure.UNAVAILABLE,
            -> PluginAccountCheck.Unavailable
        }

        fun failure(reason: PluginUnavailableReason): PluginFailure = when (reason) {
            PluginUnavailableReason.NOT_APPROVED,
            PluginUnavailableReason.SIGNATURE_CHANGED,
            -> PluginFailure.NOT_APPROVED
            PluginUnavailableReason.NOT_INSTALLED -> PluginFailure.NOT_INSTALLED
            PluginUnavailableReason.INCOMPATIBLE,
            PluginUnavailableReason.BIND_FAILED,
            PluginUnavailableReason.DIED,
            -> PluginFailure.UNAVAILABLE
        }

        fun failure(code: ErrorCode): PluginFailure = when (code) {
            ErrorCode.AUTH_REQUIRED -> PluginFailure.SIGN_IN_REQUIRED
            ErrorCode.NOT_FOUND -> PluginFailure.NOT_FOUND
            ErrorCode.UNSUPPORTED -> PluginFailure.UNSUPPORTED
            ErrorCode.WRONG_SERVER -> PluginFailure.WRONG_SERVER
            ErrorCode.INTERNAL,
            ErrorCode.NETWORK,
            ErrorCode.SERVER,
            ErrorCode.RATE_LIMITED,
            ErrorCode.ACCESS_DENIED,
            ErrorCode.RESPONSE_TOO_LARGE,
            ErrorCode.INVALID_REQUEST,
            ErrorCode.TIMEOUT,
            -> PluginFailure.UNAVAILABLE
        }
    }
}
