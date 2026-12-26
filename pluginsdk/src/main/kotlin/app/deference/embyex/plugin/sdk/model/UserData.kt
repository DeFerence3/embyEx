package app.deference.embyex.plugin.sdk.model

import kotlin.time.Duration
import kotlin.time.Instant

/** The signed-in user's state for one item. */
public data class UserData(
    /** Where to resume. null means from the start. */
    public val position: Duration? = null,
    public val played: Boolean = false,
    public val favorite: Boolean = false,
    /** null means unknown. */
    public val playCount: Int? = null,
    public val lastPlayedAt: Instant? = null,
)
