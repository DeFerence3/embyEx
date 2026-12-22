package app.deference.embycl.ui.screens.plugins

import app.deference.embycl.domain.model.plugin.PluginId

sealed interface PluginsAction {
    data object Retry : PluginsAction

    data class Review(
        val id: PluginId,
    ) : PluginsAction

    /** Trusts the plugin in the open approval dialog, with the fingerprint it shows. */
    data object Approve : PluginsAction

    data object DismissReview : PluginsAction

    data class RemoveTrust(
        val id: PluginId,
    ) : PluginsAction

    data object ConfirmRemoveTrust : PluginsAction

    data object DismissRemoveTrust : PluginsAction

    data class SignIn(
        val id: PluginId,
    ) : PluginsAction

    data object ConfirmAccountSwitch : PluginsAction

    data object DismissAccountSwitch : PluginsAction

    /** The route handed `PluginsState.signInScreen` to the platform. */
    data object SignInScreenOpened : PluginsAction

    data class SignInScreenClosed(
        val id: PluginId,
        val outcome: PluginSignInOutcome,
    ) : PluginsAction

    data object DismissNotice : PluginsAction
}
