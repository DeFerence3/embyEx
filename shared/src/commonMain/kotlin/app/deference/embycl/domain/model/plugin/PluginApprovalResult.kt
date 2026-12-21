package app.deference.embycl.domain.model.plugin

/** Outcome of approving a plugin. */
sealed interface PluginApprovalResult {
    /** The certificate the user was shown is now pinned. */
    data object Approved : PluginApprovalResult

    /** The installed plugin is signed with a different certificate than the one shown. Nothing was pinned. */
    data object CertificateChanged : PluginApprovalResult

    /** The plugin is no longer installed. Nothing was pinned. */
    data object NotInstalled : PluginApprovalResult
}
