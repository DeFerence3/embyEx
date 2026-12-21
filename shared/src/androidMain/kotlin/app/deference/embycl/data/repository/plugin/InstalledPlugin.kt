package app.deference.embycl.data.repository.plugin

import android.content.ComponentName
import app.deference.embycl.domain.model.plugin.IncompatibleReason
import app.deference.embycl.domain.model.plugin.PluginId

/** A plugin app as PackageManager describes it right now. Never persisted. */
internal data class InstalledPlugin(
    val id: PluginId,
    /** The app's label, cleaned up for display. */
    val name: String,
    val versionName: String?,
    /** See [app.deference.embycl.domain.model.plugin.Plugin.certificateSha256]. */
    val certificateSha256: String?,
    /** The plugin service EmbyEx binds. */
    val service: ComponentName,
    /** The sign-in activity, or null when the plugin declares no usable one. */
    val setupActivity: ComponentName?,
    /** Why EmbyEx can't use it, or null when it can. */
    val incompatibility: IncompatibleReason?,
)
