package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.ItemKindParcel;
import app.deference.embyex.plugin.enums.LibraryKindParcel;
import app.deference.embyex.plugin.model.ArtworkRefParcel;
import app.deference.embyex.plugin.model.MediaSourceParcel;
import app.deference.embyex.plugin.model.MediaStreamParcel;
import app.deference.embyex.plugin.model.PersonParcel;
import app.deference.embyex.plugin.model.UserDataParcel;

/**
 * One library, folder, movie, series, season or episode.
 * Listing calls may leave streams, sources and people empty; getItem fills them.
 */
parcelable MediaItemParcel {
    /** premiereDateMs value meaning unknown. Dates before 1970 are negative. */
    const long UNKNOWN_DATE_MS = -9223372036854775807 - 1;

    String id;
    ItemKindParcel kind = ItemKindParcel.UNKNOWN;
    String name;
    LibraryKindParcel libraryKind = LibraryKindParcel.UNKNOWN;
    boolean isFolder = false;
    @nullable String overview;
    @nullable String[] genres;
    /** 0 means unknown. */
    int productionYear = 0;
    @nullable String officialRating;
    /** 0 to 10. A negative value means unknown. */
    float communityRating = -1.0f;
    /** Milliseconds. -1 means unknown. */
    long runtimeMs = -1;
    /** Milliseconds since the Unix epoch (UTC). UNKNOWN_DATE_MS means unknown. */
    long premiereDateMs = UNKNOWN_DATE_MS;
    @nullable String parentId;
    @nullable String seriesId;
    @nullable String seriesName;
    @nullable String seasonId;
    @nullable String seasonName;
    /** Episode or season number. -1 means unknown. */
    int indexNumber = -1;
    /** Season number of an episode. -1 means unknown. */
    int parentIndexNumber = -1;
    @nullable String container;
    @nullable ArtworkRefParcel[] artwork;
    @nullable UserDataParcel userData;
    @nullable MediaStreamParcel[] streams;
    @nullable MediaSourceParcel[] sources;
    @nullable PersonParcel[] people;
    boolean canDownload = false;
}
