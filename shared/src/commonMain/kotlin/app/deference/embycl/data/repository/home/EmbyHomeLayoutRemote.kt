package app.deference.embycl.data.repository.home

import app.deference.embycl.core.session.Session
import app.deference.embycl.core.utils.NetworkUtils.safeApiCall
import app.deference.embycl.domain.model.home.HomeLayoutPrefs
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import org.koin.core.annotation.Single

/** Keeps the Home layout in the Emby user's DisplayPreferences for EmbyEx. */
// Bound to itself only: `HomeLayoutRouter` is the app's `HomeLayoutRemote`.
@Single(binds = [EmbyHomeLayoutRemote::class])
internal class EmbyHomeLayoutRemote(
    private val httpClient: HttpClient,
) : HomeLayoutRemote {

    override suspend fun isSupported(): Boolean = true

    override suspend fun fetch(): HomeLayoutPrefs? {
        val stored = safeApiCall {
            httpClient.get(urlString = "/DisplayPreferences/$PREFERENCES_ID") {
                parameter(
                    key = "UserId",
                    value = Session.userId,
                )
                parameter(
                    key = "Client",
                    value = CLIENT,
                )
            }.body<DisplayPreferencesDto>()
        }
        return HomeLayoutCodec.decode(values = stored.customPrefs)
    }

    override suspend fun send(layout: HomeLayoutPrefs) {
        safeApiCall {
            httpClient.post(urlString = "/DisplayPreferences/$PREFERENCES_ID") {
                parameter(
                    key = "UserId",
                    value = Session.userId,
                )
                setBody(
                    body = DisplayPreferencesDto(
                        id = PREFERENCES_ID,
                        client = CLIENT,
                        sortBy = "SortName",
                        sortOrder = "Ascending",
                        customPrefs = HomeLayoutCodec.encode(layout = layout),
                    ),
                )
            }
        }
    }

    private companion object {
        const val PREFERENCES_ID = "embyex-home"
        const val CLIENT = "EmbyEx"
    }
}
