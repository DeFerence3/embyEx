package app.deference.embycl.data.repository.download

import app.deference.embycl.domain.model.download.DownloadConnection
import app.deference.embycl.domain.model.download.DownloadKey
import io.ktor.client.request.HttpRequestBuilder

/** Builds the request that fetches a download's media file. Runtime only: never persist what it returns. */
internal interface DownloadMediaRequests {
    /**
     * A new request for [key]'s file on [connection]'s server. Call it once per
     * transfer attempt, because a server may hand out addresses that expire.
     * Throws [IllegalArgumentException] when [key] belongs to another account.
     */
    suspend fun media(
        connection: DownloadConnection,
        key: DownloadKey,
    ): HttpRequestBuilder
}
