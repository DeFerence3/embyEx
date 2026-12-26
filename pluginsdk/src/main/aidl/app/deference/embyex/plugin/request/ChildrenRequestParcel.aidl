package app.deference.embyex.plugin.request;

/** Input of IMediaPlugin.getChildren. */
parcelable ChildrenRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    String parentId;
    int startIndex = 0;
    int limit = 50;
}
