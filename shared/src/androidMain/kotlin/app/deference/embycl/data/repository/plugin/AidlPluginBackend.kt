package app.deference.embycl.data.repository.plugin

import android.os.RemoteException
import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginStatus
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.PluginException
import app.deference.embyex.plugin.sdk.model.AccountInfo
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.request.VerifyAccountRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.koin.core.annotation.Single

/**
 * Plugins as Android apps bound over AIDL. [AndroidPluginDiscovery] finds them,
 * [PluginTrustStore] remembers approvals, and [PluginConnectionManager] checks
 * both again before every call. Values from plugins pass EmbyEx's own limits
 * here, on top of the SDK's structural checks.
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

    override suspend fun verifyAccount(
        id: PluginId,
        accountId: String,
    ): PluginAccountCheck {
        // The id came from the plugin's setup screen; don't send or store one EmbyEx won't keep.
        if (!isStorableId(value = accountId)) return PluginAccountCheck.Unavailable
        return try {
            val state = connections.withClient(id = id) { client ->
                client.verifyAccount(request = VerifyAccountRequest(accountId = accountId))
            }
            state.toCheck(
                id = id,
                accountId = accountId,
            )
        } catch (exception: PluginUnavailableException) {
            exception.reason.toCheck()
        } catch (exception: PluginException) {
            exception.code.toCheck()
        } catch (_: RemoteException) {
            PluginAccountCheck.Unavailable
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

    private companion object {
        /** The longest plugin id EmbyEx stores. Ids are opaque, so this only bounds storage. */
        const val MAX_ID_LENGTH = 256

        fun isStorableId(value: String): Boolean =
            value.isNotBlank() && value.length <= MAX_ID_LENGTH && value.none { it.isISOControl() }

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

        fun AccountState.toCheck(
            id: PluginId,
            accountId: String,
        ): PluginAccountCheck = when (this) {
            is AccountState.Connected -> account
                .toPluginAccount(
                    id = id,
                    accountId = accountId,
                )
                ?.let { PluginAccountCheck.Connected(account = it) }
                ?: PluginAccountCheck.Unavailable
            AccountState.SignInRequired -> PluginAccountCheck.SignInRequired
            AccountState.WrongServer -> PluginAccountCheck.WrongServer
            AccountState.Unavailable -> PluginAccountCheck.Unavailable
        }

        /** Null when the plugin answered for another account, or sent ids EmbyEx won't store. */
        fun AccountInfo.toPluginAccount(
            id: PluginId,
            accountId: String,
        ): PluginAccount? {
            if (this.accountId != accountId || !isStorableId(value = serverId) || !isStorableId(value = userId)) {
                return null
            }
            return PluginAccount(
                accountId = accountId,
                serverId = serverId,
                userId = userId,
                serverName = pluginDisplayText(value = serverName) ?: id.packageName,
                userName = pluginDisplayText(value = userName) ?: pluginDisplayText(value = userId) ?: userId,
            )
        }

        fun ErrorCode.toCheck(): PluginAccountCheck = when (this) {
            ErrorCode.AUTH_REQUIRED,
            ErrorCode.NOT_FOUND,
            -> PluginAccountCheck.SignInRequired
            ErrorCode.WRONG_SERVER -> PluginAccountCheck.WrongServer
            ErrorCode.INTERNAL,
            ErrorCode.NETWORK,
            ErrorCode.SERVER,
            ErrorCode.UNSUPPORTED,
            ErrorCode.RATE_LIMITED,
            ErrorCode.ACCESS_DENIED,
            ErrorCode.RESPONSE_TOO_LARGE,
            ErrorCode.INVALID_REQUEST,
            ErrorCode.TIMEOUT,
            -> PluginAccountCheck.Unavailable
        }

        fun PluginUnavailableReason.toCheck(): PluginAccountCheck = when (this) {
            PluginUnavailableReason.NOT_APPROVED,
            PluginUnavailableReason.SIGNATURE_CHANGED,
            -> PluginAccountCheck.NotApproved
            PluginUnavailableReason.NOT_INSTALLED,
            PluginUnavailableReason.INCOMPATIBLE,
            PluginUnavailableReason.BIND_FAILED,
            PluginUnavailableReason.DIED,
            -> PluginAccountCheck.Unavailable
        }
    }
}
