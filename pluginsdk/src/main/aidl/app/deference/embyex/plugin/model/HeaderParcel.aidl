package app.deference.embyex.plugin.model;

/**
 * One HTTP request header. Values often hold tokens: never log them.
 * Names and values must not contain CR or LF.
 */
parcelable HeaderParcel {
    String name;
    String value;
}
