package app.deference.embycl.data.remote.emby

import app.deference.embycl.core.session.Session
import app.deference.embycl.core.utils.buildUrl
import app.deference.embycl.domain.model.Artwork

/**
 * An image on the Emby server, which resizes it to the requested width. The address is built when asked, against
 * the server address in use at that moment, as before artwork moved out of the domain.
 */
internal data class EmbyArtwork(
    val itemId: String,
    /** Emby's image type: Primary, Backdrop or Logo. */
    val imageType: String,
    val tag: String?,
) : Artwork {
    override fun url(maxWidth: Int): String = buildUrl(
        Session.serverUrl,
        "/Items/$itemId/Images/$imageType",
        mapOf(
            "MaxWidth" to maxWidth.toString(),
            "Quality" to "90",
            "Tag" to tag,
        ),
    ).toString()
}
