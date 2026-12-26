package app.deference.embycl.data.repository.plugin

import app.deference.embycl.core.session.Session
import app.deference.embycl.domain.model.download.OfflineAccountKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single
import kotlin.time.Duration

/**
 * EmbyEx's own "hide from Continue watching", for plugins without
 * `HIDE_FROM_RESUME`. Stored per account in the app preferences, like the Home
 * layout. An item stays hidden while its resume position is the one it had when
 * hidden, so watching it again brings it back, as on Emby.
 */
@Single
internal class HiddenFromResumeStore {
    private val mutex = Mutex()
    private val serializer = MapSerializer(
        keySerializer = String.serializer(),
        valueSerializer = Long.serializer(),
    )

    /** Hidden item ids with the resume position, in whole milliseconds, they had when hidden. */
    suspend fun hidden(account: OfflineAccountKey): Map<String, Long> {
        val stored = Session.preferences.observeString(key = key(account = account)).first() ?: return emptyMap()
        return try {
            Json.decodeFromString(
                deserializer = serializer,
                string = stored,
            )
        } catch (_: SerializationException) {
            emptyMap()
        } catch (_: IllegalArgumentException) {
            emptyMap()
        }
    }

    suspend fun hide(
        account: OfflineAccountKey,
        itemId: String,
        position: Duration,
    ) = update(account = account) { hidden ->
        // Re-adding moves the item to the end, so the oldest entries go first when full.
        (hidden - itemId + (itemId to position.inWholeMilliseconds)).entries
            .toList()
            .takeLast(n = MAX_ITEMS)
            .associate { it.key to it.value }
    }

    suspend fun unhide(
        account: OfflineAccountKey,
        itemId: String,
    ) = update(account = account) { hidden -> hidden - itemId }

    private suspend fun update(
        account: OfflineAccountKey,
        change: (Map<String, Long>) -> Map<String, Long>,
    ) = mutex.withLock {
        val updated = change(hidden(account = account))
        Session.preferences.setString(
            key = key(account = account),
            value = if (updated.isEmpty()) {
                null
            } else {
                Json.encodeToString(
                    serializer = serializer,
                    value = updated,
                )
            },
        )
    }

    private fun key(account: OfflineAccountKey) = "resume_hidden:${account.serverId}:${account.userId}"

    private companion object {
        /** Bounds the stored list; the oldest hidden items reappear first. */
        const val MAX_ITEMS = 500
    }
}
