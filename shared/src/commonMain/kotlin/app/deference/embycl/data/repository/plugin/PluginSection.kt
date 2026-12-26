package app.deference.embycl.data.repository.plugin

/** A Home row a plugin fills. Downloaded comes from this device, so it has no counterpart. */
internal sealed interface PluginSection {
    data object ContinueWatching : PluginSection

    data class LatestIn(
        val libraryId: String,
    ) : PluginSection

    data object Favorites : PluginSection
}
