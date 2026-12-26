package app.deference.embycl.data.repository.download

import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.model.download.DownloadKey
import io.ktor.client.request.HttpRequestBuilder
import org.koin.core.annotation.Single

/**
 * Emby's download endpoint, authenticated with the account's token. Plugin
 * accounts never get here: the source resolver rejects them before any transfer.
 */
@Single(binds = [DownloadMediaRequests::class])
internal class EmbyDownloadMediaRequests : DownloadMediaRequests {
    override suspend fun media(
        connection: AccountConnection,
        key: DownloadKey,
    ): HttpRequestBuilder = when (connection) {
        is AccountConnection.Emby -> DownloadRequests.media(
            connection = connection,
            key = key,
        )
        is AccountConnection.Plugin -> throw IllegalArgumentException("Emby can't download a plugin account's media.")
    }
}
