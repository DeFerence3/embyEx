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
import app.deference.embyex.plugin.sdk.model.AccountState
import app.deference.embyex.plugin.sdk.model.HomeLayout
import app.deference.embyex.plugin.sdk.model.ItemPage
import app.deference.embyex.plugin.sdk.model.MediaItem
import app.deference.embyex.plugin.sdk.model.PlaybackInfo
import app.deference.embyex.plugin.sdk.model.PluginInfo
import app.deference.embyex.plugin.sdk.model.ServerSummary
import app.deference.embyex.plugin.sdk.model.StreamTicket
import app.deference.embyex.plugin.sdk.model.UserData

// Plugin side: adapts EmbyEx's callbacks to replies that convert models to parcels.

internal fun IInfoCallback.reply(): Reply<PluginInfo> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IAccountCallback.reply(): Reply<AccountState> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IServerCallback.reply(): Reply<ServerSummary> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IItemPageCallback.reply(): Reply<ItemPage> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IItemCallback.reply(): Reply<MediaItem> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IPlaybackCallback.reply(): Reply<PlaybackInfo> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun ITicketCallback.reply(): Reply<StreamTicket> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IUserDataCallback.reply(): Reply<UserData> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IHomeLayoutCallback.reply(): Reply<HomeLayout?> = Reply(
    deliverResult = { onResult(it.toParcel()) },
    deliverError = { onError(it) },
)

internal fun IStatusCallback.reply(): Reply<Unit> = Reply(
    deliverResult = { onSuccess() },
    deliverError = { onError(it) },
)
