package app.deference.embyex.plugin.service;

import app.deference.embyex.plugin.callback.IAccountCallback;
import app.deference.embyex.plugin.callback.IHomeLayoutCallback;
import app.deference.embyex.plugin.callback.IInfoCallback;
import app.deference.embyex.plugin.callback.IItemCallback;
import app.deference.embyex.plugin.callback.IItemPageCallback;
import app.deference.embyex.plugin.callback.IPlaybackCallback;
import app.deference.embyex.plugin.callback.IServerCallback;
import app.deference.embyex.plugin.callback.IStatusCallback;
import app.deference.embyex.plugin.callback.ITicketCallback;
import app.deference.embyex.plugin.callback.IUserDataCallback;
import app.deference.embyex.plugin.request.ChildrenRequestParcel;
import app.deference.embyex.plugin.request.HomeLayoutRequestParcel;
import app.deference.embyex.plugin.request.InfoRequestParcel;
import app.deference.embyex.plugin.request.ItemRequestParcel;
import app.deference.embyex.plugin.request.LibrariesRequestParcel;
import app.deference.embyex.plugin.request.PlaybackReportRequestParcel;
import app.deference.embyex.plugin.request.PlaybackRequestParcel;
import app.deference.embyex.plugin.request.SearchRequestParcel;
import app.deference.embyex.plugin.request.SectionRequestParcel;
import app.deference.embyex.plugin.request.ServerInfoRequestParcel;
import app.deference.embyex.plugin.request.SetHomeLayoutRequestParcel;
import app.deference.embyex.plugin.request.SetUserDataRequestParcel;
import app.deference.embyex.plugin.request.SignOutRequestParcel;
import app.deference.embyex.plugin.request.TransferRequestParcel;
import app.deference.embyex.plugin.request.UserDataRequestParcel;
import app.deference.embyex.plugin.request.UserStateRequestParcel;
import app.deference.embyex.plugin.request.VerifyAccountRequestParcel;
import app.deference.embyex.plugin.service.IPluginEvents;

/**
 * The service a plugin exposes to EmbyEx. Plugins extend MediaPluginService
 * instead of implementing this directly.
 *
 * Every method is oneway, so a slow plugin cannot block EmbyEx. Results come
 * back through the callback. Transaction ids are permanent: append new
 * methods with new ids, never change or reuse one.
 */
oneway interface IMediaPlugin {
    // Plugin: 0-9
    void getInfo(in InfoRequestParcel request, IInfoCallback callback) = 0;
    void registerEvents(IPluginEvents events) = 1;
    void unregisterEvents(IPluginEvents events) = 2;
    void cancel(long requestId) = 3;

    // Account: 10-19
    void verifyAccount(in VerifyAccountRequestParcel request, IAccountCallback callback) = 10;
    void signOut(in SignOutRequestParcel request, IStatusCallback callback) = 11;
    void getServerInfo(in ServerInfoRequestParcel request, IServerCallback callback) = 12;

    // Catalogue: 20-29
    void getLibraries(in LibrariesRequestParcel request, IItemPageCallback callback) = 20;
    void getSection(in SectionRequestParcel request, IItemPageCallback callback) = 21;
    void getChildren(in ChildrenRequestParcel request, IItemPageCallback callback) = 22;
    void search(in SearchRequestParcel request, IItemPageCallback callback) = 23;
    void getItem(in ItemRequestParcel request, IItemCallback callback) = 24;
    void setUserState(in UserStateRequestParcel request, IStatusCallback callback) = 25;

    // Playback: 30-39
    void resolvePlayback(in PlaybackRequestParcel request, IPlaybackCallback callback) = 30;
    void reportPlayback(in PlaybackReportRequestParcel request, IStatusCallback callback) = 31;

    // Offline: 40-49
    void resolveTransfer(in TransferRequestParcel request, ITicketCallback callback) = 40;
    void getUserData(in UserDataRequestParcel request, IUserDataCallback callback) = 41;
    void setUserData(in SetUserDataRequestParcel request, IStatusCallback callback) = 42;

    // Home layout: 50-59
    void getHomeLayout(in HomeLayoutRequestParcel request, IHomeLayoutCallback callback) = 50;
    void setHomeLayout(in SetHomeLayoutRequestParcel request, IStatusCallback callback) = 51;
}
