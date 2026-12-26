package app.deference.embyex.plugin.request;

import app.deference.embyex.plugin.enums.UserStateKindParcel;

/** Input of IMediaPlugin.setUserState. */
parcelable UserStateRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String itemId;
    UserStateKindParcel kind = UserStateKindParcel.FAVORITE;
    boolean value = false;
}
