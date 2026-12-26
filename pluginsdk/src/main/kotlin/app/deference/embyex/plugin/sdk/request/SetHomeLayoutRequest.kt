package app.deference.embyex.plugin.sdk.request

import app.deference.embyex.plugin.sdk.model.HomeLayout

/** Input of setHomeLayout: store EmbyEx's Home layout on the server. */
public data class SetHomeLayoutRequest(
    public val accountId: String,
    public val layout: HomeLayout,
)
