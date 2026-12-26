package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginApprovalResult
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embycl.domain.model.plugin.PluginSignInResult
import app.deference.embycl.domain.model.plugin.PluginSignInScreen
import app.deference.embycl.domain.repository.PluginRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

@Single(binds = [PluginRepository::class])
internal class PluginRepositoryImpl(
    private val backend: PluginBackend,
    private val session: PluginAccountSession,
    private val images: PluginImageAccessStore,
) : PluginRepository {
    override val plugins: Flow<List<Plugin>> = backend.plugins

    override suspend fun approve(
        id: PluginId,
        certificateSha256: String,
    ): PluginApprovalResult = backend.approve(
        id = id,
        certificateSha256 = certificateSha256,
    )

    /** Also signs out when the active account belongs to [id]. */
    override suspend fun revoke(id: PluginId) {
        backend.revoke(id = id)
        if (session.activePlugin() == id) session.signOut()
    }

    override suspend fun signInScreen(id: PluginId): PluginSignInScreen? =
        backend.signInScreenAddress(id = id)?.let { address ->
            PluginSignInScreen(
                pluginId = id,
                address = address,
            )
        }

    override suspend fun signIn(
        id: PluginId,
        accountId: String,
    ): PluginSignInResult = when (
        val check = backend.verifyAccount(
            id = id,
            accountId = accountId,
        )
    ) {
        is PluginAccountCheck.Connected -> {
            session.signIn(
                pluginId = id,
                account = check.account,
            )
            images.remember(
                pluginId = id,
                accountId = check.account.accountId,
                access = check.account.imageAccess,
            )
            PluginSignInResult.SignedIn
        }
        PluginAccountCheck.SignInRequired -> PluginSignInResult.SignInRequired
        PluginAccountCheck.WrongServer -> PluginSignInResult.WrongServer
        PluginAccountCheck.Unavailable -> PluginSignInResult.Unavailable
        PluginAccountCheck.NotApproved -> PluginSignInResult.NotApproved
    }
}
