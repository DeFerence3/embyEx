package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.model.MediaStreamParcel;

/** One playable version of an item. */
parcelable MediaSourceParcel {
    String id;
    @nullable String name;
    @nullable String container;
    /** -1 means unknown. */
    long sizeBytes = -1;
    /** Milliseconds. -1 means unknown. */
    long runtimeMs = -1;
    @nullable MediaStreamParcel[] streams;
}
