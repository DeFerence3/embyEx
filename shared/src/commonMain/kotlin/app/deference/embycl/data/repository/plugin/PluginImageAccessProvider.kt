package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.download.AccountConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single

/**
 * A plugin account's image access, for images and the lock-screen artwork. When the account hasn't been checked
 * since the app started, the first caller checks it once and the others wait for that answer. After a failed check
 * images go without headers until the next successful one, such as at reconnect.
 */
@Single
internal class PluginImageAccessProvider(
    private val images: PluginImageAccessStore,
    private val connector: PluginServerConnector,
) {
    private val firstCheck = Mutex()

    suspend fun access(account: AccountConnection.Plugin): PluginImageAccess =
        images.get(account = account) ?: firstCheck.withLock {
            images.get(account = account) ?: check(account = account)
        }

    private suspend fun check(account: AccountConnection.Plugin): PluginImageAccess {
        try {
            connector.verify(connection = account)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // Recorded below as a failed check, so each image doesn't ask the plugin again.
        }
        return images.get(account = account) ?: PluginImageAccess().also { empty ->
            images.remember(
                pluginId = account.pluginId,
                accountId = account.accountId,
                access = empty,
            )
        }
    }
}
