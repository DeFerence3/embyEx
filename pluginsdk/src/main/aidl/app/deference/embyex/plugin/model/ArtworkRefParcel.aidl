package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.ArtworkKindParcel;

/** An absolute http(s) URL of one image. */
parcelable ArtworkRefParcel {
    ArtworkKindParcel kind = ArtworkKindParcel.PRIMARY;
    String url;
}
