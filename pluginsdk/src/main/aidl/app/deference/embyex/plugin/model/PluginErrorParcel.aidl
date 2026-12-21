package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.ErrorCodeParcel;

/**
 * Why a request failed. EmbyEx may show the message, so it must not contain
 * secrets such as tokens or credential-bearing URLs.
 */
parcelable PluginErrorParcel {
    ErrorCodeParcel code = ErrorCodeParcel.INTERNAL;
    @nullable String message;
    /** How long to wait before retrying, in milliseconds. 0 means no advice. */
    long retryAfterMs = 0;
}
