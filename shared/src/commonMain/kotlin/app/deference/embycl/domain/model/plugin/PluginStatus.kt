package app.deference.embycl.domain.model.plugin

/** Whether EmbyEx may use a plugin. Only [Approved] plugins are ever bound. */
sealed interface PluginStatus {
    /**
     * Whether the user should look at the plugin: it waits for its first approval,
     * or its signing key changed since it was approved.
     */
    val needsReview: Boolean
        get() = when (this) {
            NeedsApproval, SignatureChanged -> true
            Approved, NotInstalled, is Incompatible -> false
        }

    /** Installed and compatible, but the user has not approved it yet. */
    data object NeedsApproval : PluginStatus

    /** Approved, and still signed with the certificate the user approved. */
    data object Approved : PluginStatus

    /** Installed, but EmbyEx can't use it. */
    data class Incompatible(
        val reason: IncompatibleReason,
    ) : PluginStatus

    /** Approved before, but now signed with another certificate. Disabled until approved again. */
    data object SignatureChanged : PluginStatus

    /** Approved before, then uninstalled. Its accounts and saved downloads are kept. */
    data object NotInstalled : PluginStatus
}
