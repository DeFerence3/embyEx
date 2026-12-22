package app.deference.embycl.domain.repository

import app.deference.embycl.domain.model.MediaItem
import app.deference.embycl.domain.model.download.AccountConnection
import kotlinx.serialization.json.JsonObject

data class OfflineRemoteMedia(val item: MediaItem, val userData: JsonObject)
enum class OfflineSyncFailure { AUTHENTICATION, WRONG_SERVER, ITEM_UNAVAILABLE, UNSUPPORTED, TRANSIENT }
class OfflineSyncException(val reason: OfflineSyncFailure) : Exception(reason.name)

interface OfflineSyncRemote {
    suspend fun read(connection: AccountConnection, itemId: String): OfflineRemoteMedia
    /** Empty successful responses are not an acknowledgement; callers must read back. */
    suspend fun write(connection: AccountConnection, itemId: String, userData: JsonObject)
}
