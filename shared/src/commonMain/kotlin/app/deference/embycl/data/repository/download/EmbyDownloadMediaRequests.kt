package app.deference.embycl.data.repository.download

import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.model.download.DownloadKey
import io.ktor.client.request.HttpRequestBuilder
import org.koin.core.annotation.Single

/** Emby's download endpoint, authenticated with the account's token. */
@Single(binds = [DownloadMediaRequests::class])
internal class EmbyDownloadMediaRequests : DownloadMediaRequests {
    override suspend fun media(
        connection: DownloadConnection,
        key: DownloadKey,
    ): HttpRequestBuilder = DownloadRequests.media(
        connection = connection,
        key = key,
    )
}
