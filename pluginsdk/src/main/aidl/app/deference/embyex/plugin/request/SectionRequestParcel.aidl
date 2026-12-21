package app.deference.embyex.plugin.request;

import app.deference.embyex.plugin.enums.SectionKindParcel;

/** Input of IMediaPlugin.getSection. */
parcelable SectionRequestParcel {
    /** Chosen by EmbyEx, unique per call. Used to cancel the call. */
    long requestId = 0;
    String accountId;
    SectionKindParcel kind = SectionKindParcel.CONTINUE_WATCHING;
    /** Set only when kind is LATEST_IN_LIBRARY. */
    @nullable String libraryId;
    int startIndex = 0;
    int limit = 50;
}
