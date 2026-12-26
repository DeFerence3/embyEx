package app.deference.embyex.plugin.sdk.internal

import android.os.RemoteException
import android.os.TransactionTooLargeException
import app.deference.embyex.plugin.model.PluginErrorParcel
import app.deference.embyex.plugin.sdk.ErrorCode

/** Plugin side: sends one request's outcome to EmbyEx's callback. */
internal class Reply<in T>(
    private val deliverResult: (T) -> Unit,
    private val deliverError: (PluginErrorParcel) -> Unit,
) {
    fun success(value: T) {
        try {
            deliverResult(value)
        } catch (_: TransactionTooLargeException) {
            failure(error = errorParcel(code = ErrorCode.RESPONSE_TOO_LARGE))
        } catch (_: RemoteException) {
            // EmbyEx's process is gone, so nobody is waiting for this result.
        }
    }

    fun failure(error: PluginErrorParcel) {
        try {
            deliverError(error)
        } catch (_: RemoteException) {
            // EmbyEx's process is gone, so nobody is waiting for this error.
        }
    }
}
