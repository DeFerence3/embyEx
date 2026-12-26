package app.deference.embycl.ui.screens.plugins.components

import app.deference.embycl.domain.model.plugin.IncompatibleReason
import app.deference.embycl.domain.model.plugin.PluginStatus
import app.deference.embycl.ui.screens.plugins.PluginGroupKind
import app.deference.embycl.ui.screens.plugins.PluginsNoticeKind
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.plugins_group_not_installed
import embyex.shared.generated.resources.plugins_group_review
import embyex.shared.generated.resources.plugins_group_trusted
import embyex.shared.generated.resources.plugins_group_unusable
import embyex.shared.generated.resources.plugins_incompatible_api_too_new
import embyex.shared.generated.resources.plugins_incompatible_api_too_old
import embyex.shared.generated.resources.plugins_incompatible_no_setup_screen
import embyex.shared.generated.resources.plugins_incompatible_not_protected
import embyex.shared.generated.resources.plugins_incompatible_several_services
import embyex.shared.generated.resources.plugins_incompatible_several_signers
import embyex.shared.generated.resources.plugins_notice_not_installed
import embyex.shared.generated.resources.plugins_notice_not_trusted
import embyex.shared.generated.resources.plugins_notice_save_failed
import embyex.shared.generated.resources.plugins_notice_sign_in_failed
import embyex.shared.generated.resources.plugins_notice_sign_in_required
import embyex.shared.generated.resources.plugins_notice_sign_in_screen_unavailable
import embyex.shared.generated.resources.plugins_notice_signing_key_changed
import embyex.shared.generated.resources.plugins_notice_unavailable
import embyex.shared.generated.resources.plugins_notice_wrong_server
import embyex.shared.generated.resources.plugins_status_not_installed
import embyex.shared.generated.resources.plugins_status_signature_changed
import org.jetbrains.compose.resources.StringResource

internal fun PluginGroupKind.title(): StringResource = when (this) {
    PluginGroupKind.REVIEW -> Res.string.plugins_group_review
    PluginGroupKind.TRUSTED -> Res.string.plugins_group_trusted
    PluginGroupKind.NOT_INSTALLED -> Res.string.plugins_group_not_installed
    PluginGroupKind.UNUSABLE -> Res.string.plugins_group_unusable
}

/** A line explaining the status, or null when the section title says enough. */
internal fun PluginStatus.explanation(): StringResource? = when (this) {
    PluginStatus.NeedsApproval, PluginStatus.Approved -> null
    PluginStatus.SignatureChanged -> Res.string.plugins_status_signature_changed
    PluginStatus.NotInstalled -> Res.string.plugins_status_not_installed
    is PluginStatus.Incompatible -> reason.explanation()
}

private fun IncompatibleReason.explanation(): StringResource = when (this) {
    IncompatibleReason.API_TOO_OLD -> Res.string.plugins_incompatible_api_too_old
    IncompatibleReason.API_TOO_NEW -> Res.string.plugins_incompatible_api_too_new
    IncompatibleReason.NO_SETUP_SCREEN -> Res.string.plugins_incompatible_no_setup_screen
    IncompatibleReason.SEVERAL_SERVICES -> Res.string.plugins_incompatible_several_services
    IncompatibleReason.NOT_PROTECTED -> Res.string.plugins_incompatible_not_protected
    IncompatibleReason.SEVERAL_SIGNERS -> Res.string.plugins_incompatible_several_signers
}

/** A sentence taking the plugin's name as its only argument. */
internal fun PluginsNoticeKind.message(): StringResource = when (this) {
    PluginsNoticeKind.SIGNING_KEY_CHANGED -> Res.string.plugins_notice_signing_key_changed
    PluginsNoticeKind.NOT_INSTALLED -> Res.string.plugins_notice_not_installed
    PluginsNoticeKind.SIGN_IN_REQUIRED -> Res.string.plugins_notice_sign_in_required
    PluginsNoticeKind.WRONG_SERVER -> Res.string.plugins_notice_wrong_server
    PluginsNoticeKind.UNAVAILABLE -> Res.string.plugins_notice_unavailable
    PluginsNoticeKind.NOT_TRUSTED -> Res.string.plugins_notice_not_trusted
    PluginsNoticeKind.SIGN_IN_SCREEN_UNAVAILABLE -> Res.string.plugins_notice_sign_in_screen_unavailable
    PluginsNoticeKind.SAVE_FAILED -> Res.string.plugins_notice_save_failed
    PluginsNoticeKind.SIGN_IN_FAILED -> Res.string.plugins_notice_sign_in_failed
}
