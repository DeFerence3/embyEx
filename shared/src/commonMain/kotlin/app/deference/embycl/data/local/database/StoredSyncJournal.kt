package app.deference.embycl.data.local.database

import app.deference.embycl.data.remote.emby.EmbyUserDataDto
import app.deference.embycl.domain.model.download.PlaybackSyncAttempt
import app.deference.embycl.domain.model.download.PlaybackSyncBlock
import kotlinx.serialization.Serializable

/** How a pending sync's journal is stored. Its JSON matches what earlier versions wrote. */
@Serializable
internal data class StoredSyncJournal(
    val block: PlaybackSyncBlock? = null,
    val serverState: EmbyUserDataDto? = null,
    val attempt: PlaybackSyncAttempt? = null,
)
