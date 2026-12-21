package app.deference.embycl.data.remote.emby

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AuthenticateUserRequest(
	@SerialName("Password")
	val password: String,
	@SerialName("Pw")
	val pw: String = password,
)
