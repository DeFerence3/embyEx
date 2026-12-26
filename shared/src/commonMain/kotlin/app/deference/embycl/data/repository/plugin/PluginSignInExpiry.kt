package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.repository.AccountSession

/**
 * Runs [block] for [account]. When the plugin says the account must sign in again, expires it, as a 401 does for
 * Emby, then rethrows.
 */
internal suspend fun <T> AccountSession.expiringWhenSignInRequired(
    account: AccountConnection.Plugin,
    block: suspend () -> T,
): T = try {
    block()
} catch (exception: PluginCallException) {
    if (exception.failure == PluginFailure.SIGN_IN_REQUIRED) expire(connection = account)
    throw exception
}
