package app.deference.embycl.domain.model.home

enum class HomeLayoutSync {
    Saved,
    Saving,

    /** Saved on this device only for now; it is sent to the server when the account can reach it. */
    LocalOnly,

    /** Saved on this device only, with no server to sync to, as in Local files mode. */
    DeviceOnly,
}
