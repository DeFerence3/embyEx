package app.deference.embycl.data.repository

import app.deference.embycl.core.networking.DataState
import app.deference.embycl.core.networking.dontIntercept
import app.deference.embycl.core.session.Session
import app.deference.embycl.core.utils.toUrl
import app.deference.embycl.core.utils.NetworkUtils.safeDataState
import app.deference.embycl.data.remote.emby.AuthenticateRequest
import app.deference.embycl.data.remote.emby.AuthenticateUserRequest
import app.deference.embycl.domain.model.AuthenticationResult
import app.deference.embycl.domain.model.EmbyServerDiscovery
import app.deference.embycl.domain.model.EmbyUser
import app.deference.embycl.domain.repository.AuthRepo
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import org.koin.core.annotation.Single

@Single
class AuthRepoImpl(
	private val httpClient: HttpClient,
) : AuthRepo {
	
	override suspend fun signIn(
		discovery: EmbyServerDiscovery,
		username: String,
		password: String,
	): DataState<Unit> = safeDataState<AuthenticationResult> {
		httpClient.post("/Users/AuthenticateByName") {
			dontIntercept(
				host = discovery.server.host,
				port = discovery.server.port
			)
			setBody(AuthenticateRequest(username.trim(), password))
		}
	}.activate(discovery = discovery)
	
	override suspend fun signIn(
		discovery: EmbyServerDiscovery,
		user: EmbyUser,
		password: String,
	): DataState<Unit> = safeDataState<AuthenticationResult> {
		httpClient.post("/Users/${user.id}/Authenticate") {
			dontIntercept(
				host = discovery.server.host,
				port = discovery.server.port
			)
			setBody(AuthenticateUserRequest(password))
		}
	}.activate(discovery = discovery)

	private fun DataState<AuthenticationResult>.activate(discovery: EmbyServerDiscovery): DataState<Unit> = when (this) {
		is DataState.Success -> {
			val server = discovery.server
			Session.login(
				userData = data,
				serverUrl = server.host.toUrl(
					port = server.port,
					scheme = server.scheme,
				),
				serverName = discovery.serverInfo.serverName,
				serverId = discovery.serverInfo.id,
			)
			DataState.Success(data = Unit)
		}
		is DataState.Error -> DataState.Error(message = message)
		DataState.Loading -> DataState.Loading
	}
}