package app.deference.embyex.plugin.sdk

/** Why a request failed. EmbyEx treats codes it does not know as [INTERNAL]. */
public enum class ErrorCode {
    /** A bug or an unexpected state in the plugin. */
    INTERNAL,

    /** The account's credentials no longer work. EmbyEx asks the user to sign in again. */
    AUTH_REQUIRED,

    /** The item or account does not exist. */
    NOT_FOUND,

    /** The server could not be reached. */
    NETWORK,

    /** The server answered with an error. */
    SERVER,

    /** The plugin does not support this call or one of its values. */
    UNSUPPORTED,

    /** The server asked to slow down. Set retryAfter when it says how long. */
    RATE_LIMITED,

    /** A server answered, but not the one this account belongs to. */
    WRONG_SERVER,

    /** The caller is not allowed to use the plugin. */
    ACCESS_DENIED,

    /** The result did not fit in one Binder transaction. Return smaller pages. */
    RESPONSE_TOO_LARGE,

    /** A request was missing a required value or had an invalid one. */
    INVALID_REQUEST,

    /** The request took too long, upstream or in the plugin. */
    TIMEOUT,
}
