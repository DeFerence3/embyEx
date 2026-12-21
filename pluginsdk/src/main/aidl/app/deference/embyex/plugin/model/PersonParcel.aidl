package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.PersonKindParcel;

/** One cast or crew member. */
parcelable PersonParcel {
    String id;
    String name;
    @nullable String role;
    PersonKindParcel kind = PersonKindParcel.OTHER;
    /** Absolute http(s) URL. */
    @nullable String imageUrl;
}
