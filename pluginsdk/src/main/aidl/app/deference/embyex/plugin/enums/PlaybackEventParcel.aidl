package app.deference.embyex.plugin.enums;

/** A request with an unknown value is answered UNSUPPORTED. */
@Backing(type="int")
enum PlaybackEventParcel {
    STARTED = 0,
    PROGRESS = 1,
    STOPPED = 2
}
