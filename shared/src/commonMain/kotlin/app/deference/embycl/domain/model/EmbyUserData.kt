package app.deference.embycl.domain.model

import kotlin.time.Duration
import kotlin.time.Instant

data class EmbyUserData(
    val playbackPosition: Duration = Duration.ZERO,
    val playedPercentage: Double? = null,
    val played: Boolean = false,
    val isFavorite: Boolean = false,
    val playCount: Int? = null,
    val lastPlayedDate: Instant? = null,
)
