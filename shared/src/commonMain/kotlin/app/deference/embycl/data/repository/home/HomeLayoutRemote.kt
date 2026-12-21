package app.deference.embycl.data.repository.home

import app.deference.embycl.domain.model.home.HomeLayoutPrefs

/**
 * The copy of the Home layout that the signed-in account keeps on its server.
 * [HomeLayoutRepositoryImpl] owns the local copy, the pending flag and conflict
 * handling; this only moves the layout to and from the server.
 */
internal interface HomeLayoutRemote {
    /** The layout saved on the server, or null when it has none. Throws when the server can't be reached or fails. */
    suspend fun fetch(): HomeLayoutPrefs?

    /** Replaces the server's layout with [layout]. Throws when the server can't be reached or fails. */
    suspend fun send(layout: HomeLayoutPrefs)
}
