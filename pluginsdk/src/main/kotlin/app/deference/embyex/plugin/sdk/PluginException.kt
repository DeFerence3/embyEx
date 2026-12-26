package app.deference.embyex.plugin.sdk

import kotlin.time.Duration

/**
 * A failure EmbyEx can act on. Plugins throw it from MediaPluginService methods,
 * and MediaPluginClient throws it to EmbyEx. EmbyEx may show [message], so it
 * must not contain tokens or credential-bearing URLs.
 */
public class PluginException(
    public val code: ErrorCode,
    message: String? = null,
    /** How long to wait before retrying. [Duration.ZERO] means no advice. */
    public val retryAfter: Duration = Duration.ZERO,
    cause: Throwable? = null,
) : Exception(
    message,
    cause,
)
