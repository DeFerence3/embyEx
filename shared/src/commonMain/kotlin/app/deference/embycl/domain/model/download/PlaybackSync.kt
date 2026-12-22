package app.deference.embycl.domain.model.download

import app.deference.embycl.domain.model.UserData
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
enum class PlaybackSyncBlock { CONFLICT, ITEM_UNAVAILABLE, UNSUPPORTED }

/**
 * Durable intent is written before POST. Retries keep its watch state, refreshing unrelated server flags.
 * [userData] is the server's own user-data document, kept whole so a retry doesn't reset fields EmbyEx doesn't model.
 */
@Serializable
data class PlaybackSyncAttempt(val revision: Long, val userData: JsonObject)

data class PlaybackSyncJournal(
    val block: PlaybackSyncBlock? = null,
    val serverState: UserData? = null,
    val attempt: PlaybackSyncAttempt? = null,
)

fun UserData.sameWatchState(other: UserData): Boolean =
    playbackPosition == other.playbackPosition && played == other.played &&
        playCount == other.playCount && lastPlayedDate == other.lastPlayedDate

enum class PlaybackSyncChoice { KEEP_LOCAL, USE_SERVER, RETRY }
