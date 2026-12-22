package app.deference.embycl.core.utils

import kotlin.time.Duration

fun Duration.asRuntime(): String {
	val totalMinutes = inWholeMinutes
	val hours = totalMinutes / 60
	val minutes = totalMinutes % 60
	return if (hours > 0) "$hours h $minutes m" else "$minutes m"
}
