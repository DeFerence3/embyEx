package app.deference.embyex.plugin.sdk.internal

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** Wire milliseconds to a duration. Zero or less means absent. */
internal fun Long.positiveMillisOrNull(): Duration? = takeIf { it > 0 }?.milliseconds

/** A duration to wire milliseconds, with [absent] for null. */
internal fun Duration?.toMillisOr(absent: Long): Long = this?.inWholeMilliseconds ?: absent

/** Wire epoch milliseconds to an instant. [unknown] means absent. */
internal fun Long.epochMillisOrNull(unknown: Long): Instant? =
    takeIf { it != unknown }?.let { Instant.fromEpochMilliseconds(epochMilliseconds = it) }

/** An instant to wire epoch milliseconds, with [unknown] for null. */
internal fun Instant?.toEpochMillisOr(unknown: Long): Long = this?.toEpochMilliseconds() ?: unknown
