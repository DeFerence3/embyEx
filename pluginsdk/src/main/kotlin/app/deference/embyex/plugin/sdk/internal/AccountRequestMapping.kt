package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.request.ServerInfoRequestParcel
import app.deference.embyex.plugin.request.SignOutRequestParcel
import app.deference.embyex.plugin.request.VerifyAccountRequestParcel
import app.deference.embyex.plugin.sdk.request.ServerInfoRequest
import app.deference.embyex.plugin.sdk.request.SignOutRequest
import app.deference.embyex.plugin.sdk.request.VerifyAccountRequest

// Request to parcel runs in EmbyEx. Parcel to request runs in the plugin and
// throws PluginException(INVALID_REQUEST or UNSUPPORTED) for unusable input.

internal fun VerifyAccountRequest.toParcel(requestId: Long): VerifyAccountRequestParcel =
    VerifyAccountRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
    }

internal fun VerifyAccountRequestParcel.toRequest(): VerifyAccountRequest =
    VerifyAccountRequest(accountId = accountId.requireId())

internal fun SignOutRequest.toParcel(requestId: Long): SignOutRequestParcel = SignOutRequestParcel().also { parcel ->
    parcel.requestId = requestId
    parcel.accountId = accountId
}

internal fun SignOutRequestParcel.toRequest(): SignOutRequest = SignOutRequest(accountId = accountId.requireId())

internal fun ServerInfoRequest.toParcel(requestId: Long): ServerInfoRequestParcel =
    ServerInfoRequestParcel().also { parcel ->
        parcel.requestId = requestId
        parcel.accountId = accountId
    }

internal fun ServerInfoRequestParcel.toRequest(): ServerInfoRequest =
    ServerInfoRequest(accountId = accountId.requireId())
