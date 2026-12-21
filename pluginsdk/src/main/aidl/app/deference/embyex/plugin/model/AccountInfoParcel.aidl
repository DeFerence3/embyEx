package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.model.HeaderParcel;

/** A signed-in account. Ids are opaque to EmbyEx. */
parcelable AccountInfoParcel {
    String accountId;
    String serverId;
    String userId;
    String serverName;
    String userName;
    @nullable String userImageUrl;
    /** Headers EmbyEx sends with artwork requests to imageOrigins. */
    @nullable HeaderParcel[] imageHeaders;
    /** Origins (scheme://host:port) that receive imageHeaders. */
    @nullable String[] imageOrigins;
}
