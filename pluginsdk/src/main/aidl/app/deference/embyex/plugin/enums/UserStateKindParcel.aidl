package app.deference.embyex.plugin.enums;

/** A request with an unknown value is answered UNSUPPORTED. */
@Backing(type="int")
enum UserStateKindParcel {
    FAVORITE = 0,
    PLAYED = 1,
    HIDDEN_FROM_RESUME = 2
}
