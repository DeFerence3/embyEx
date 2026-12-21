package app.deference.embyex.plugin.model;

import app.deference.embyex.plugin.enums.StreamKindParcel;

/** One video, audio or subtitle stream of a media source. */
parcelable MediaStreamParcel {
    StreamKindParcel kind = StreamKindParcel.UNKNOWN;
    /** The server's stream index. -1 means unknown. */
    int index = -1;
    @nullable String codec;
    /** ISO 639 language code. */
    @nullable String language;
    @nullable String displayLanguage;
    @nullable String title;
    /** Pixels. 0 means unknown. */
    int width = 0;
    /** Pixels. 0 means unknown. */
    int height = 0;
    boolean isDefault = false;
    boolean isForced = false;
    boolean isExternal = false;
    boolean isText = false;
    /** Subtitle format, for example srt or ass. */
    @nullable String format;
}
