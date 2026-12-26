package app.deference.embyex.plugin.sdk.model

/** A Home screen row EmbyEx asks a plugin to fill. */
public sealed interface HomeSection {
    /** Items the user started and has not finished. */
    public data object ContinueWatching : HomeSection

    /** Recently added items of one library. */
    public data class LatestInLibrary(
        public val libraryId: String,
    ) : HomeSection

    /** Items the user marked as favorite. */
    public data object Favorites : HomeSection
}
