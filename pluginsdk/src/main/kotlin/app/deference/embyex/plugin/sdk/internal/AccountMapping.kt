package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.enums.AccountStatusParcel
import app.deference.embyex.plugin.model.AccountInfoParcel
import app.deference.embyex.plugin.model.AccountStateParcel
import app.deference.embyex.plugin.model.HeaderParcel
import app.deference.embyex.plugin.model.ServerSummaryParcel
import app.deference.embyex.plugin.sdk.model.AccountInfo
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.Header
import app.deference.embyex.plugin.sdk.model.ServerSummary

internal fun Header.toParcel(): HeaderParcel = HeaderParcel().also { parcel ->
    parcel.name = name
    parcel.value = value
}

internal fun HeaderParcel.toModelOrNull(): Header? = Header(
    name = name.headerNameOrNull() ?: return null,
    value = value.headerValueOrNull() ?: return null,
)

internal fun List<Header>.toParcels(): Array<HeaderParcel> = map { it.toParcel() }.toTypedArray()

/** Drops headers that could split or inject HTTP headers. */
internal fun Array<out HeaderParcel?>?.toHeaders(): List<Header> = this?.mapNotNull { it?.toModelOrNull() }.orEmpty()

internal fun AccountInfo.toParcel(): AccountInfoParcel = AccountInfoParcel().also { parcel ->
    parcel.accountId = accountId
    parcel.serverId = serverId
    parcel.userId = userId
    parcel.serverName = serverName
    parcel.userName = userName
    parcel.userImageUrl = userImageUrl
    parcel.imageHeaders = imageHeaders.toParcels()
    parcel.imageOrigins = imageOrigins.toTypedArray()
}

internal fun AccountInfoParcel.toModelOrNull(): AccountInfo? = AccountInfo(
    accountId = accountId.singleLineOrNull() ?: return null,
    serverId = serverId.singleLineOrNull() ?: return null,
    userId = userId.singleLineOrNull() ?: return null,
    serverName = serverName.singleLineOrNull().orEmpty(),
    userName = userName.singleLineOrNull().orEmpty(),
    userImageUrl = userImageUrl.httpUrlOrNull(),
    imageHeaders = imageHeaders.toHeaders(),
    imageOrigins = imageOrigins?.mapNotNull { it.httpUrlOrNull() }.orEmpty(),
)

internal fun AccountState.toParcel(): AccountStateParcel = AccountStateParcel().also { parcel ->
    parcel.status = when (this) {
        is AccountState.Connected -> AccountStatusParcel.CONNECTED
        AccountState.SignInRequired -> AccountStatusParcel.SIGN_IN_REQUIRED
        AccountState.WrongServer -> AccountStatusParcel.WRONG_SERVER
        AccountState.Unavailable -> AccountStatusParcel.UNAVAILABLE
    }
    parcel.account = (this as? AccountState.Connected)?.account?.toParcel()
}

/** A connected state without a valid account is malformed. Unknown statuses mean unavailable. */
internal fun AccountStateParcel.toModel(): AccountState = when (status) {
    AccountStatusParcel.CONNECTED -> AccountState.Connected(account = account?.toModelOrNull().orMalformed())
    AccountStatusParcel.SIGN_IN_REQUIRED -> AccountState.SignInRequired
    AccountStatusParcel.WRONG_SERVER -> AccountState.WrongServer
    else -> AccountState.Unavailable
}

internal fun ServerSummary.toParcel(): ServerSummaryParcel = ServerSummaryParcel().also { parcel ->
    parcel.name = name
    parcel.productName = productName
    parcel.version = version
    parcel.operatingSystem = operatingSystem
    parcel.localAddress = localAddress
    parcel.remoteAddress = remoteAddress
}

internal fun ServerSummaryParcel.toModel(): ServerSummary = ServerSummary(
    name = name.singleLineOrNull(),
    productName = productName.singleLineOrNull(),
    version = version.singleLineOrNull(),
    operatingSystem = operatingSystem.singleLineOrNull(),
    localAddress = localAddress.singleLineOrNull(),
    remoteAddress = remoteAddress.singleLineOrNull(),
)
