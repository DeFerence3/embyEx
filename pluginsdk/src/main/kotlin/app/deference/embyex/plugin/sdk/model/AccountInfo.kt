package app.deference.embyex.plugin.sdk.model

/**
 * A signed-in account. Ids are opaque to EmbyEx.
 * [toString] hides [userImageUrl], because plugin URLs may carry tokens.
 */
public data class AccountInfo(
    public val accountId: String,
    public val serverId: String,
    public val userId: String,
    public val serverName: String,
    public val userName: String,
    /** Absolute http(s) URL. */
    public val userImageUrl: String? = null,
    /** Headers EmbyEx sends with artwork requests to [imageOrigins]. */
    public val imageHeaders: List<Header> = emptyList(),
    /** Origins, as scheme://host:port, that receive [imageHeaders]. */
    public val imageOrigins: List<String> = emptyList(),
) {
    override fun toString(): String =
        "AccountInfo(accountId=$accountId, serverId=$serverId, userId=$userId, " +
            "serverName=$serverName, userName=$userName, userImageUrl=<redacted>, " +
            "imageHeaders=$imageHeaders, imageOrigins=$imageOrigins)"
}
