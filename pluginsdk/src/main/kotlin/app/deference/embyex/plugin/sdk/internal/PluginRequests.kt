package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.sdk.ErrorCode
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Plugin side: runs each request in [scope] and replies exactly once, unless
 * EmbyEx cancels the request first. [onFailure] sees every failure except cancellation.
 */
internal class PluginRequests(
    private val scope: CoroutineScope,
    private val onFailure: (Exception) -> Unit,
) {
    private val running = ConcurrentHashMap<RequestKey, Job>()

    fun <T> start(
        key: RequestKey,
        reply: Reply<T>,
        work: suspend () -> T,
    ) {
        if (!scope.isActive) {
            reply.failure(error = errorParcel(code = ErrorCode.INTERNAL))
            return
        }
        val job = scope.launch(start = CoroutineStart.LAZY) {
            val result = try {
                work()
            } catch (cancellation: CancellationException) {
                // Rethrows when EmbyEx cancelled this request; otherwise plugin code
                // threw it, for example from withTimeout, and it is a failure.
                ensureActive()
                reply.failure(error = cancellation.toErrorParcel())
                return@launch
            } catch (exception: Exception) {
                onFailure(exception)
                reply.failure(error = exception.toErrorParcel())
                return@launch
            }
            reply.success(value = result)
        }
        val existing = running.putIfAbsent(
            key,
            job,
        )
        if (existing != null) {
            job.cancel()
            reply.failure(
                error = errorParcel(
                    code = ErrorCode.INVALID_REQUEST,
                    message = "Duplicate request id.",
                ),
            )
            return
        }
        job.invokeOnCompletion {
            running.remove(
                key,
                job,
            )
        }
        job.start()
    }

    fun cancel(key: RequestKey) {
        running[key]?.cancel()
    }
}
