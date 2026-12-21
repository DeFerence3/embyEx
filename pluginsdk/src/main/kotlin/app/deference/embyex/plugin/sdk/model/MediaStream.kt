package app.deference.embyex.plugin.sdk.model

/** One video, audio or subtitle stream of a media source. */
public data class MediaStream(
    public val kind: StreamKind,
    /** The server's stream index. */
    public val index: Int? = null,
    public val codec: String? = null,
    /** ISO 639 language code. */
    public val language: String? = null,
    public val displayLanguage: String? = null,
    public val title: String? = null,
    /** Pixels. */
    public val width: Int? = null,
    /** Pixels. */
    public val height: Int? = null,
    public val isDefault: Boolean = false,
    public val isForced: Boolean = false,
    public val isExternal: Boolean = false,
    public val isText: Boolean = false,
    /** Subtitle format, for example srt or ass. */
    public val format: String? = null,
)
