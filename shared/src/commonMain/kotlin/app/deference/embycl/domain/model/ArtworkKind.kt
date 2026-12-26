package app.deference.embycl.domain.model

enum class ArtworkKind {
    PRIMARY,
    BACKDROP,
    LOGO,
    THUMB,

    /** An episode's or season's series poster. Screens show the item's own images; saved downloads fall back to this poster. */
    SERIES_PRIMARY,
}
