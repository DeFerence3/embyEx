package app.deference.embyex.plugin.request;

import app.deference.embyex.plugin.model.UserDataParcel;

/** Input of IMediaPlugin.setUserData. */
parcelable SetUserDataRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String itemId;
    UserDataParcel userData;
}
