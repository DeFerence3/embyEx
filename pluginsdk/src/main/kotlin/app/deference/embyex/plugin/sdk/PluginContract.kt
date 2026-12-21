package app.deference.embyex.plugin.sdk

/**
 * Names shared by EmbyEx and plugins. They are permanent: changing one breaks
 * every plugin already installed.
 */
public object PluginContract {
    /** The contract version this SDK implements. */
    public const val API_VERSION: Int = 1

    /** Intent action of the plugin's media server service. */
    public const val ACTION_MEDIA_SERVER: String = "app.deference.embyex.plugin.action.MEDIA_SERVER"

    /** Intent action of the plugin's sign-in activity. */
    public const val ACTION_SETUP_ACCOUNT: String = "app.deference.embyex.plugin.action.SETUP_ACCOUNT"

    /** Signature permission defined by EmbyEx. The plugin service requires it, so only EmbyEx can bind. */
    public const val PERMISSION_BIND: String = "app.deference.embyex.permission.BIND_MEDIA_PLUGIN"

    /**
     * SHA-256 digests, as lowercase hex, of the certificates that sign published
     * EmbyEx builds. By default [MediaPluginService] answers only apps signed with one of them.
     */
    public val EMBYEX_CERTIFICATES_SHA256: Set<String> = setOf(
        "ca3e72daf693863e93809b4061d100752f4486efef7c87f15da08ec2aef2a36b",
    )

    /** Service meta-data: the contract version as an integer. */
    public const val META_API_VERSION: String = "app.deference.embyex.plugin.API_VERSION"

    /** Service meta-data: the class name of the sign-in activity. */
    public const val META_SETUP_ACTIVITY: String = "app.deference.embyex.plugin.SETUP_ACTIVITY"

    /** Intent extra holding an account id, in both directions of the sign-in activity. */
    public const val EXTRA_ACCOUNT_ID: String = "app.deference.embyex.plugin.extra.ACCOUNT_ID"

    /** Page size EmbyEx asks for when it has no reason to choose another. */
    public const val DEFAULT_PAGE_SIZE: Int = 50
}
