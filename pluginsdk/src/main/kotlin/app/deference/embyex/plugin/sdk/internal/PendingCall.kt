package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.model.PluginErrorParcel
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation

/**
 * EmbyEx side: one call waiting for its callback. Only the first outcome counts,
 * so a plugin calling back twice cannot resume the caller twice. The continuation
 * is released afterwards, so a plugin holding the callback cannot leak it.
 */
internal class PendingCall<T>(
    continuation: CancellableContinuation<T>,
) {
    private val waiting = AtomicReference<CancellableContinuation<T>?>(continuation)

    /** Completes with [read]'s value, or with the exception [read] throws. */
    fun complete(read: () -> T) {
        val continuation = waiting.getAndSet(null) ?: return
        val result = try {
            Result.success(read())
        } catch (exception: Exception) {
            Result.failure(exception)
        }
        continuation.resumeWith(result)
    }

    fun fail(error: PluginErrorParcel?) {
        waiting.getAndSet(null)?.resumeWithException(error.toException())
    }

    fun fail(exception: Exception) {
        waiting.getAndSet(null)?.resumeWithException(exception)
    }
}
