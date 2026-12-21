package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.model.HomeLayoutParcel
import app.deference.embyex.plugin.request.HomeLayoutRequestParcel
import app.deference.embyex.plugin.request.SetHomeLayoutRequestParcel
import app.deference.embyex.plugin.sdk.model.HomeLayout
import app.deference.embyex.plugin.sdk.request.HomeLayoutRequest
import app.deference.embyex.plugin.sdk.request.SetHomeLayoutRequest

internal fun HomeLayout?.toParcel(): HomeLayoutParcel = HomeLayoutParcel().also { parcel ->
    parcel.layout = this?.value
}

/** null when the server stores no layout. */
internal fun HomeLayoutParcel.toModel(): HomeLayout? = layout?.let { HomeLayout(value = it) }

internal fun HomeLayoutRequest.toParcel(requestId: Long): HomeLayoutRequestParcel =
    HomeLayoutRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
    }

internal fun HomeLayoutRequestParcel.toRequest(): HomeLayoutRequest = HomeLayoutRequest(accountId = accountId.requireId())

internal fun SetHomeLayoutRequest.toParcel(requestId: Long): SetHomeLayoutRequestParcel =
    SetHomeLayoutRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
        parcel.layout = layout.value
    }

internal fun SetHomeLayoutRequestParcel.toRequest(): SetHomeLayoutRequest = SetHomeLayoutRequest(
    accountId = accountId.requireId(),
    layout = HomeLayout(value = layout.orInvalid()),
)
