package app.deference.embyex.plugin.enums;

/** Unknown values mean UNAVAILABLE. */
@Backing(type="int")
enum AccountStatusParcel {
    UNAVAILABLE = 0,
    CONNECTED = 1,
    SIGN_IN_REQUIRED = 2,
    WRONG_SERVER = 3
}
