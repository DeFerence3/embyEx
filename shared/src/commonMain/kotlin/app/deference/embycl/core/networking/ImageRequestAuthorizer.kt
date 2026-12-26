package app.deference.embycl.core.networking

import app.deference.embycl.core.session.Session
import app.deference.embycl.core.utils.toHttpUrl
import app.deference.embycl.data.repository.plugin.PluginImageAccessProvider
import app.deference.embycl.domain.model.download.AccountConnection
import app.deference.embycl.domain.repository.DownloadEnvironment
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import io.ktor.util.AttributeKey
import org.koin.core.annotation.Single

/**
 * Chooses what an image request carries, by the signed-in account, for every hop of it, redirects included.
 *
 * Emby's images, and every image while no plugin account is active, go to the Emby server with its token, as
 * before plugins existed. A plugin account's images go where their address says, never with the Emby token; the
 * plugin's image headers go only to its listed origins, and never follow a redirect elsewhere.
 */
@Single
internal class ImageRequestAuthorizer(
    private val environment: DownloadEnvironment,
    private val pluginImages: PluginImageAccessProvider,
) {
    suspend fun authorize(request: HttpRequestBuilder) {
        // A redirect copies the previous hop's headers; drop the ones added there before deciding again.
        request.attributes.getOrNull(key = ADDED_HEADERS)?.forEach { name -> request.headers.remove(name = name) }
        val headers = when (val connection = environment.connection.value) {
            is AccountConnection.Plugin -> pluginImages.access(account = connection)
                .headersFor(url = request.url.build())
                .filterKeys { name -> !HttpHeaders.isUnsafe(header = name) }
            is AccountConnection.Emby, null -> {
                pointAtEmbyServer(request = request)
                mapOf(EMBY_TOKEN to (Session.accessToken ?: ""))
            }
        }
        headers.forEach { (name, value) -> request.headers[name] = value }
        request.attributes.put(
            key = ADDED_HEADERS,
            value = headers.keys,
        )
    }

    /** Emby's artwork addresses follow the server's current address, so they keep working after it changes. */
    private fun pointAtEmbyServer(request: HttpRequestBuilder) {
        if (request.attributes.getOrNull(key = DONT_INTERCEPT) == true) return
        val server = Session.serverUrl.toHttpUrl()
        request.url.host = server.host
        request.url.port = server.port
    }

    private companion object {
        const val EMBY_TOKEN = "X-Emby-Token"
        val ADDED_HEADERS = AttributeKey<Set<String>>(name = "ImageRequestAuthorizer.addedHeaders")
    }
}
