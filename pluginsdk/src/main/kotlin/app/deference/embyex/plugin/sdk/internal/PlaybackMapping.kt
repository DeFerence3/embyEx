package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.model.PlaybackInfoParcel
import app.deference.embyex.plugin.model.StreamTicketParcel
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.StreamTicket

internal fun StreamTicket.toParcel(): StreamTicketParcel = StreamTicketParcel().also { parcel ->
    parcel.url = url
    parcel.headers = headers.toParcels()
    parcel.expiresAtMs = expiresAt.toEpochMillisOr(unknown = 0)
}

/** null when the URL is not an absolute http(s) URL. */
internal fun StreamTicketParcel.toModelOrNull(): StreamTicket? = StreamTicket(
    url = url.httpUrlOrNull() ?: return null,
    headers = headers.toHeaders(),
    expiresAt = expiresAtMs.epochMillisOrNull(unknown = 0),
)

internal fun PlaybackInfo.toParcel(): PlaybackInfoParcel = PlaybackInfoParcel().also { parcel ->
    parcel.stream = stream.toParcel()
    parcel.playSessionId = playSessionId
    parcel.mediaSourceId = mediaSourceId
}

internal fun PlaybackInfoParcel.toModelOrNull(): PlaybackInfo? = PlaybackInfo(
    stream = stream?.toModelOrNull() ?: return null,
    playSessionId = playSessionId.singleLineOrNull(),
    mediaSourceId = mediaSourceId.singleLineOrNull(),
)
