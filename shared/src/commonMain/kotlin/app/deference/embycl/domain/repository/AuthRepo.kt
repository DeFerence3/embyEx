package app.deference.embycl.domain.repository

import app.deference.embycl.core.networking.DataState
import app.deference.embycl.domain.model.EmbyServerDiscovery
import app.deference.embycl.domain.model.EmbyUser
import org.koin.core.annotation.Single

/** Emby sign-in. A successful sign-in makes the account the active one, replacing any other. */
@Single
interface AuthRepo {
	suspend fun signIn(discovery: EmbyServerDiscovery, username: String, password: String): DataState<Unit>
	suspend fun signIn(discovery: EmbyServerDiscovery, user: EmbyUser, password: String): DataState<Unit>
}
