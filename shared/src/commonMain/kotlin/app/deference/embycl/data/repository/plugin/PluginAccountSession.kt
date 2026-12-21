package app.deference.embycl.data.repository.plugin

import app.deference.embycl.domain.model.plugin.PluginId

/** The app's single active account, as plugin code reads and writes it. */
internal interface PluginAccountSession {
    /** The plugin the active account belongs to, also while it must sign in again. Null for an Emby account or none. */
    fun activePlugin(): PluginId?

    /** Makes [account] the active account, stored under its [pluginServerId]. Replaces any other account. */
    fun signIn(
        pluginId: PluginId,
        account: PluginAccount,
    )

    /** Signs out like the Sign out button: the account and its offline entry are hidden. */
    fun signOut()
}
