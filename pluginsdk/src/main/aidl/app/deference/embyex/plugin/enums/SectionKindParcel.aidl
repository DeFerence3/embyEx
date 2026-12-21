package app.deference.embyex.plugin.enums;

/** A request with an unknown value is answered UNSUPPORTED. */
@Backing(type="int")
enum SectionKindParcel {
    CONTINUE_WATCHING = 0,
    LATEST_IN_LIBRARY = 1,
    FAVORITES = 2
}
