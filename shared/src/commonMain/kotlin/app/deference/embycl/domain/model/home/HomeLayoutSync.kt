package app.deference.embycl.domain.model.home

enum class HomeLayoutSync {
    Saved,
    Saving,

    /** Saved on this device only for now; it is sent to the server when the account can reach it. */
    LocalOnly,

    /** Saved on this device only, with no server copy: in Local files mode, or for an account whose server keeps none. */
    DeviceOnly,
}
