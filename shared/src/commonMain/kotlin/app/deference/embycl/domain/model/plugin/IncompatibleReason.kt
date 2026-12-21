package app.deference.embycl.domain.model.plugin

/** Why EmbyEx can't use an installed plugin. */
enum class IncompatibleReason {
    /** Built for an older plugin API than EmbyEx supports. */
    API_TOO_OLD,

    /** Built for a newer plugin API. Updating EmbyEx fixes it. */
    API_TOO_NEW,

    /** Declares no sign-in screen, so no account can be added. */
    NO_SETUP_SCREEN,

    /** Its app declares more than one plugin service. EmbyEx allows one per app. */
    SEVERAL_SERVICES,
}
