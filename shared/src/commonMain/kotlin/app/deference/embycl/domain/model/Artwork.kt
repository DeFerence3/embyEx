package app.deference.embycl.domain.model

/**
 * One image of an item or person. Screens ask for the width they draw at; a server that resizes images returns an
 * address for that size, and any other source returns the same address for every width.
 */
interface Artwork {
    fun url(maxWidth: Int): String
}
