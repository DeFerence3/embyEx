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

    /** Its service doesn't require EmbyEx's bind permission, so any app could use it and its accounts. */
    NOT_PROTECTED,

    /** Its app is signed by more than one certificate, so there is no single fingerprint to approve. */
    SEVERAL_SIGNERS,
}
