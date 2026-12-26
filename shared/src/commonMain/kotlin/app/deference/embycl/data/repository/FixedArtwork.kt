package app.deference.embycl.data.repository

import app.deference.embycl.domain.model.Artwork

/** An image at one address that can't be resized, such as a plugin's image or a saved file. */
internal data class FixedArtwork(
    private val address: String,
) : Artwork {
    override fun url(maxWidth: Int): String = address
}
