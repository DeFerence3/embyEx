package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.enums.ErrorCodeParcel
import app.deference.embyex.plugin.model.PluginErrorParcel
import app.deference.embyex.plugin.sdk.ErrorCode
import app.deference.embyex.plugin.sdk.PluginException
import java.io.IOException
import kotlinx.coroutines.TimeoutCancellationException
import kotlin.time.Duration

/** Longest plugin error message EmbyEx keeps. */
private const val MAX_MESSAGE_LENGTH = 300

internal fun errorParcel(
    code: ErrorCode,
    message: String? = null,
    retryAfter: Duration = Duration.ZERO,
): PluginErrorParcel = PluginErrorParcel().also { parcel ->
    parcel.code = code.toParcel()
    parcel.message = message
    parcel.retryAfterMs = retryAfter.inWholeMilliseconds.coerceAtLeast(minimumValue = 0)
}

/**
 * Plugin side. Only [PluginException] keeps its message: other exception
 * messages may contain URLs with tokens, so they are not sent.
 */
internal fun Throwable.toErrorParcel(): PluginErrorParcel = when (this) {
    is PluginException -> errorParcel(
        code = code,
        message = message,
        retryAfter = retryAfter,
    )
    is TimeoutCancellationException -> errorParcel(code = ErrorCode.TIMEOUT)
    is IOException -> errorParcel(code = ErrorCode.NETWORK)
    else -> errorParcel(code = ErrorCode.INTERNAL)
}

/** EmbyEx side. */
internal fun PluginErrorParcel?.toException(): PluginException = PluginException(
    code = this?.code?.toErrorCode() ?: ErrorCode.INTERNAL,
    message = this?.message.textOrNull()?.take(n = MAX_MESSAGE_LENGTH),
    retryAfter = this?.retryAfterMs?.positiveMillisOrNull() ?: Duration.ZERO,
)

/** EmbyEx side: the plugin broke the contract. */
internal fun malformedResponse(): PluginException = PluginException(
    code = ErrorCode.INTERNAL,
    message = "The plugin sent invalid data.",
)

/** Plugin side: EmbyEx sent a request without a required value, or with an invalid one. */
internal fun invalidRequest(): PluginException = PluginException(code = ErrorCode.INVALID_REQUEST)

/** Plugin side: EmbyEx sent a value newer than this SDK. */
internal fun unsupportedValue(): PluginException = PluginException(code = ErrorCode.UNSUPPORTED)

internal fun <T : Any> T?.orMalformed(): T = this ?: throw malformedResponse()

internal fun <T : Any> T?.orInvalid(): T = this ?: throw invalidRequest()

internal fun ErrorCode.toParcel(): Int = when (this) {
    ErrorCode.INTERNAL -> ErrorCodeParcel.INTERNAL
    ErrorCode.AUTH_REQUIRED -> ErrorCodeParcel.AUTH_REQUIRED
    ErrorCode.NOT_FOUND -> ErrorCodeParcel.NOT_FOUND
    ErrorCode.NETWORK -> ErrorCodeParcel.NETWORK
    ErrorCode.SERVER -> ErrorCodeParcel.SERVER
    ErrorCode.UNSUPPORTED -> ErrorCodeParcel.UNSUPPORTED
    ErrorCode.RATE_LIMITED -> ErrorCodeParcel.RATE_LIMITED
    ErrorCode.WRONG_SERVER -> ErrorCodeParcel.WRONG_SERVER
    ErrorCode.ACCESS_DENIED -> ErrorCodeParcel.ACCESS_DENIED
    ErrorCode.RESPONSE_TOO_LARGE -> ErrorCodeParcel.RESPONSE_TOO_LARGE
    ErrorCode.INVALID_REQUEST -> ErrorCodeParcel.INVALID_REQUEST
    ErrorCode.TIMEOUT -> ErrorCodeParcel.TIMEOUT
}

internal fun Int.toErrorCode(): ErrorCode = when (this) {
    ErrorCodeParcel.AUTH_REQUIRED -> ErrorCode.AUTH_REQUIRED
    ErrorCodeParcel.NOT_FOUND -> ErrorCode.NOT_FOUND
    ErrorCodeParcel.NETWORK -> ErrorCode.NETWORK
    ErrorCodeParcel.SERVER -> ErrorCode.SERVER
    ErrorCodeParcel.UNSUPPORTED -> ErrorCode.UNSUPPORTED
    ErrorCodeParcel.RATE_LIMITED -> ErrorCode.RATE_LIMITED
    ErrorCodeParcel.WRONG_SERVER -> ErrorCode.WRONG_SERVER
    ErrorCodeParcel.ACCESS_DENIED -> ErrorCode.ACCESS_DENIED
    ErrorCodeParcel.RESPONSE_TOO_LARGE -> ErrorCode.RESPONSE_TOO_LARGE
    ErrorCodeParcel.INVALID_REQUEST -> ErrorCode.INVALID_REQUEST
    ErrorCodeParcel.TIMEOUT -> ErrorCode.TIMEOUT
    else -> ErrorCode.INTERNAL
}
