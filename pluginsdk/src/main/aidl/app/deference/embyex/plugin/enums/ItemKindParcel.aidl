package app.deference.embyex.plugin.enums;

/** Unknown values mean UNKNOWN. */
@Backing(type="int")
enum ItemKindParcel {
    UNKNOWN = 0,
    MOVIE = 1,
    SERIES = 2,
    SEASON = 3,
    EPISODE = 4,
    LIBRARY = 5,
    FOLDER = 6,
    VIDEO = 7,
    COLLECTION = 8
}
