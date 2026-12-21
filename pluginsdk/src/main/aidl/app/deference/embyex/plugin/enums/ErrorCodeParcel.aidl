package app.deference.embyex.plugin.enums;

/** Why a request failed. Unknown values mean INTERNAL. */
@Backing(type="int")
enum ErrorCodeParcel {
    INTERNAL = 0,
    AUTH_REQUIRED = 1,
    NOT_FOUND = 2,
    NETWORK = 3,
    SERVER = 4,
    UNSUPPORTED = 5,
    RATE_LIMITED = 6,
    WRONG_SERVER = 7,
    ACCESS_DENIED = 8,
    RESPONSE_TOO_LARGE = 9,
    INVALID_REQUEST = 10,
    TIMEOUT = 11
}
