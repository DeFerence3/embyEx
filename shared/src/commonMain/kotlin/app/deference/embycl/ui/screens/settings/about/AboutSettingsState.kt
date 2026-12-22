package app.deference.embycl.ui.screens.settings.about

data class AboutSettingsState(
    val changelogVisible: Boolean = false,
    /** Null until the changelog is first opened; loaded notes are kept for later openings. */
    val changelog: ChangelogState? = null,
)
