package app.deference.embyex.plugin.sdk.internal

import app.deference.embyex.plugin.model.PluginInfoParcel
import app.deference.embyex.plugin.request.InfoRequestParcel
import app.deference.embyex.plugin.sdk.model.PluginInfo

internal fun infoRequestParcel(requestId: Long): InfoRequestParcel = InfoRequestParcel().also { parcel ->
    parcel.requestId = requestId
}

internal fun PluginInfo.toParcel(): PluginInfoParcel = PluginInfoParcel().also { parcel ->
    parcel.apiVersion = apiVersion
    parcel.displayName = displayName
    parcel.versionName = versionName
    parcel.capabilities = capabilities.map { it.toParcel() }.toIntArray()
}

internal fun PluginInfoParcel.toModel(): PluginInfo = PluginInfo(
    apiVersion = apiVersion.takeIf { it > 0 } ?: throw malformedResponse(),
    displayName = displayName.singleLineOrNull() ?: throw malformedResponse(),
    versionName = versionName.singleLineOrNull(),
    capabilities = capabilities?.asList()?.mapNotNull { it.toPluginCapability() }?.toSet().orEmpty(),
)
