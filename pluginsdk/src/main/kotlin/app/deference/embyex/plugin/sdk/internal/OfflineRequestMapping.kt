package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.enums.TransferKindParcel
import app.deference.embyex.plugin.request.SetUserDataRequestParcel
import app.deference.embyex.plugin.request.TransferRequestParcel
import app.deference.embyex.plugin.request.UserDataRequestParcel
import app.deference.embyex.plugin.sdk.request.SetUserDataRequest
import app.deference.embyex.plugin.sdk.request.TransferRequest
import app.deference.embyex.plugin.sdk.request.UserDataRequest

internal fun TransferRequest.toParcel(requestId: Long): TransferRequestParcel = TransferRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.itemId = itemId
    when (val request = this) {
        is TransferRequest.Media -> {
            parcel.kind = TransferKindParcel.MEDIA
            parcel.mediaSourceId = request.mediaSourceId
        }
        is TransferRequest.Subtitle -> {
            parcel.kind = TransferKindParcel.SUBTITLE
            parcel.mediaSourceId = request.mediaSourceId
            parcel.streamIndex = request.streamIndex
        }
        is TransferRequest.Artwork -> {
            parcel.kind = TransferKindParcel.ARTWORK
            parcel.artworkKind = request.kind.toParcel()
        }
    }
}

internal fun TransferRequestParcel.toRequest(): TransferRequest {
    val account = accountId.requireId()
    val item = itemId.requireId()
    return when (kind) {
        TransferKindParcel.MEDIA -> TransferRequest.Media(
            accountId = account,
            itemId = item,
            mediaSourceId = mediaSourceId.singleLineOrNull(),
        )
        TransferKindParcel.SUBTITLE -> TransferRequest.Subtitle(
            accountId = account,
            itemId = item,
            streamIndex = streamIndex.requireNonNegative(),
            mediaSourceId = mediaSourceId.singleLineOrNull(),
        )
        TransferKindParcel.ARTWORK -> TransferRequest.Artwork(
            accountId = account,
            itemId = item,
            kind = artworkKind.toArtworkKind() ?: throw unsupportedValue(),
        )
        else -> throw unsupportedValue()
    }
}

internal fun UserDataRequest.toParcel(requestId: Long): UserDataRequestParcel = UserDataRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
    parcel.itemId = itemId
}

internal fun UserDataRequestParcel.toRequest(): UserDataRequest = UserDataRequest(
    accountId = accountId.requireId(),
    itemId = itemId.requireId(),
)

internal fun SetUserDataRequest.toParcel(requestId: Long): SetUserDataRequestParcel =
    SetUserDataRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
        parcel.itemId = itemId
        parcel.userData = userData.toParcel()
    }

internal fun SetUserDataRequestParcel.toRequest(): SetUserDataRequest = SetUserDataRequest(
    accountId = accountId.requireId(),
    itemId = itemId.requireId(),
    userData = userData.orInvalid().toModel(),
)
