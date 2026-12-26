package app.deference.embycl.ui.screens.plugins

import app.deference.embycl.domain.model.plugin.Plugin
import app.deference.embycl.domain.model.plugin.PluginStatus

/** Sorts plugins into the page's sections, keeping their order within each one. */
internal fun List<Plugin>.toGroups(): List<PluginGroup> =
    groupBy { it.status.groupKind() }
        .map { (kind, plugins) ->
            PluginGroup(
                kind = kind,
                plugins = plugins,
            )
        }
        .sortedBy { it.kind.ordinal }

private fun PluginStatus.groupKind(): PluginGroupKind = when (this) {
    PluginStatus.NeedsApproval, PluginStatus.SignatureChanged -> PluginGroupKind.REVIEW
    PluginStatus.Approved -> PluginGroupKind.TRUSTED
    PluginStatus.NotInstalled -> PluginGroupKind.NOT_INSTALLED
    is PluginStatus.Incompatible -> PluginGroupKind.UNUSABLE
}
