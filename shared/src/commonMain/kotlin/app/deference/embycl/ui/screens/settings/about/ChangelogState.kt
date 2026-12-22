package app.deference.embycl.ui.screens.settings.about

/** The current build's release notes. */
sealed interface ChangelogState {
    data object Loading : ChangelogState

    /** [notes] is Markdown; blank when the release has none. */
    data class Loaded(val notes: String) : ChangelogState

    /** [reason] is the release service's explanation, or null for a generic failure. */
    data class Failed(val reason: String?) : ChangelogState
}
