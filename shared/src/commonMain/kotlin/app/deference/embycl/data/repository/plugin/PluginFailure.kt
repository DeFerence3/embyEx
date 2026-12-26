package app.deference.embycl.data.repository.plugin

/** Why a call to a plugin failed. Plugins' own messages are untrusted and never shown. */
internal enum class PluginFailure {
    /** The plugin isn't approved, or its certificate changed since approval. */
    NOT_APPROVED,

    /** The plugin app isn't installed. */
    NOT_INSTALLED,

    /** The account must sign in again through the plugin. EmbyEx has already expired it. */
    SIGN_IN_REQUIRED,

    /** A server answered, but not the one this account belongs to. */
    WRONG_SERVER,

    /** The item doesn't exist, or the account can't see it. */
    NOT_FOUND,

    /** The plugin doesn't offer this feature. */
    UNSUPPORTED,

    /** The plugin or its server couldn't be reached, failed, or broke the contract. Trying again may work. */
    UNAVAILABLE,
}
