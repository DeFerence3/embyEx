package app.deference.embycl.data.remote.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AuthenticateRequest(
	@SerialName("Username")
	val username: String,
	@SerialName("Password")
	val password: String,
	@SerialName("Pw")
	val pw: String = password,
)
