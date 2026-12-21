package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.request.PlaybackReportRequestParcel
import app.deference.embyex.plugin.request.PlaybackRequestParcel
import app.deference.embyex.plugin.sdk.request.PlaybackReportRequest
import app.deference.embyex.plugin.sdk.request.PlaybackRequest
import kotlin.time.Duration.Companion.milliseconds

internal fun PlaybackRequest.toParcel(requestId: Long): PlaybackRequestParcel = PlaybackRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.itemId = itemId
    parcel.mediaSourceId = mediaSourceId
    parcel.startPositionMs = startPosition.inWholeMilliseconds.coerceAtLeast(minimumValue = 0)
}

internal fun PlaybackRequestParcel.toRequest(): PlaybackRequest = PlaybackRequest(
    accountId = accountId.requireId(),
    itemId = itemId.requireId(),
    mediaSourceId = mediaSourceId.singleLineOrNull(),
    startPosition = startPositionMs.coerceAtLeast(minimumValue = 0).milliseconds,
)

internal fun PlaybackReportRequest.toParcel(requestId: Long): PlaybackReportRequestParcel =
    PlaybackReportRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
        parcel.playSessionId = playSessionId
        parcel.itemId = itemId
        parcel.mediaSourceId = mediaSourceId
        parcel.event = event.toParcel()
        parcel.positionMs = position.inWholeMilliseconds.coerceAtLeast(minimumValue = 0)
        parcel.paused = paused
    }

internal fun PlaybackReportRequestParcel.toRequest(): PlaybackReportRequest = PlaybackReportRequest(
    accountId = accountId.requireId(),
    itemId = itemId.requireId(),
    event = event.toPlaybackEvent() ?: throw unsupportedValue(),
    position = positionMs.coerceAtLeast(minimumValue = 0).milliseconds,
    paused = paused,
    playSessionId = playSessionId.singleLineOrNull(),
    mediaSourceId = mediaSourceId.singleLineOrNull(),
)
