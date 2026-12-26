package app.deference.embycl.domain.model.plugin

import kotlin.jvm.JvmInline

/**
 * Identifies a plugin by its app's package name. It is stored with plugin
 * accounts and downloads, so it must never change for an installed plugin.
 */
@JvmInline
value class PluginId(val packageName: String) {
    init {
        require(packageName.isNotBlank()) { "A plugin package name is required." }
    }
}
