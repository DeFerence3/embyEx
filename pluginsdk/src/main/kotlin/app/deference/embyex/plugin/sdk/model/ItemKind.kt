package app.deference.embyex.plugin.sdk.model

/** What an item is. EmbyEx shows UNKNOWN items as plain videos or folders. */
public enum class ItemKind {
    UNKNOWN,
    MOVIE,
    SERIES,
    SEASON,
    EPISODE,
    LIBRARY,
    FOLDER,
    VIDEO,
    COLLECTION,
}
