package app.deference.embycl.domain.model

/** What a catalogue item is. Each server's mapper maps its own types here; anything else is [UNKNOWN]. */
enum class ItemKind {
    MOVIE,
    SERIES,
    SEASON,
    EPISODE,
    VIDEO,
    COLLECTION,
    LIBRARY,
    FOLDER,
    UNKNOWN,
}
