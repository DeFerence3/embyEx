package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.callback.IAccountCallback
import app.deference.embyex.plugin.callback.IHomeLayoutCallback
import app.deference.embyex.plugin.callback.IInfoCallback
import app.deference.embyex.plugin.callback.IItemCallback
import app.deference.embyex.plugin.callback.IItemPageCallback
import app.deference.embyex.plugin.callback.IPlaybackCallback
import app.deference.embyex.plugin.callback.IServerCallback
import app.deference.embyex.plugin.callback.IStatusCallback
import app.deference.embyex.plugin.callback.ITicketCallback
import app.deference.embyex.plugin.callback.IUserDataCallback
import app.deference.embyex.plugin.model.AccountStateParcel
import app.deference.embyex.plugin.model.HomeLayoutParcel
import app.deference.embyex.plugin.model.ItemPageParcel
import app.deference.embyex.plugin.model.MediaItemParcel
import app.deference.embyex.plugin.model.PlaybackInfoParcel
import app.deference.embyex.plugin.model.PluginErrorParcel
import app.deference.embyex.plugin.model.PluginInfoParcel
import app.deference.embyex.plugin.model.ServerSummaryParcel
import app.deference.embyex.plugin.model.StreamTicketParcel
import app.deference.embyex.plugin.model.UserDataParcel
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.HomeLayout
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginInfo
import app.deference.embyex.plugin.sdk.model.ServerSummary
import app.deference.embyex.plugin.sdk.model.StreamTicket
import app.deference.embyex.plugin.sdk.model.UserData

// EmbyEx side: callbacks that convert parcels to models and complete the pending call.
// A single result that breaks the contract fails the call; list entries are dropped instead.

internal fun PendingCall<PluginInfo>.infoCallback(): IInfoCallback = object : IInfoCallback.Stub() {
    override fun onResult(info: PluginInfoParcel?) = complete { info.orMalformed().toModel() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<AccountState>.accountCallback(): IAccountCallback = object : IAccountCallback.Stub() {
    override fun onResult(state: AccountStateParcel?) = complete { state.orMalformed().toModel() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<ServerSummary>.serverCallback(): IServerCallback = object : IServerCallback.Stub() {
    override fun onResult(server: ServerSummaryParcel?) = complete { server.orMalformed().toModel() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<ItemPage>.pageCallback(): IItemPageCallback = object : IItemPageCallback.Stub() {
    override fun onResult(page: ItemPageParcel?) = complete { page.orMalformed().toModel() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<MediaItem>.itemCallback(): IItemCallback = object : IItemCallback.Stub() {
    override fun onResult(item: MediaItemParcel?) = complete { item?.toModelOrNull().orMalformed() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<PlaybackInfo>.playbackCallback(): IPlaybackCallback = object : IPlaybackCallback.Stub() {
    override fun onResult(info: PlaybackInfoParcel?) = complete { info?.toModelOrNull().orMalformed() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<StreamTicket>.ticketCallback(): ITicketCallback = object : ITicketCallback.Stub() {
    override fun onResult(ticket: StreamTicketParcel?) = complete { ticket?.toModelOrNull().orMalformed() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<UserData>.userDataCallback(): IUserDataCallback = object : IUserDataCallback.Stub() {
    override fun onResult(userData: UserDataParcel?) = complete { userData.orMalformed().toModel() }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}

internal fun PendingCall<HomeLayout?>.homeLayoutCallback(): IHomeLayoutCallback =
    object : IHomeLayoutCallback.Stub() {
        override fun onResult(layout: HomeLayoutParcel?) = complete { layout?.toModel() }

        override fun onError(error: PluginErrorParcel?) = fail(error = error)
    }

internal fun PendingCall<Unit>.statusCallback(): IStatusCallback = object : IStatusCallback.Stub() {
    override fun onSuccess() = complete { }

    override fun onError(error: PluginErrorParcel?) = fail(error = error)
}
