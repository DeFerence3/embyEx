package app.deference.embycl.ui.screens.settings.about

import app.deference.embycl.domain.model.update.AppUpdate
import embyex.shared.generated.resources.Res
import embyex.shared.generated.resources.settings_update_check
import embyex.shared.generated.resources.settings_update_checking
import embyex.shared.generated.resources.settings_update_install
import embyex.shared.generated.resources.settings_update_view_available
import embyex.shared.generated.resources.settings_update_view_download
import org.jetbrains.compose.resources.StringResource

/** True from finding a newer version until it is installed, including a failed download of it. */
internal val AppUpdate.offersNewVersion: Boolean
    get() = when (this) {
        AppUpdate.Idle, AppUpdate.Checking, AppUpdate.NotAvailable -> false
        is AppUpdate.Failed -> release != null
        is AppUpdate.Available,
        is AppUpdate.Downloading,
        is AppUpdate.ReadyToInstall,
        is AppUpdate.AwaitingPermission,
        is AppUpdate.InstallerLaunched,
        -> true
    }

/** The update button's label: the next step from where the updater is. */
internal fun AppUpdate.buttonLabel(): StringResource = when (this) {
    AppUpdate.Checking -> Res.string.settings_update_checking
    is AppUpdate.Downloading -> Res.string.settings_update_view_download
    is AppUpdate.Available -> Res.string.settings_update_view_available
    is AppUpdate.ReadyToInstall,
    is AppUpdate.AwaitingPermission,
    is AppUpdate.InstallerLaunched,
    -> Res.string.settings_update_install
    AppUpdate.Idle, AppUpdate.NotAvailable, is AppUpdate.Failed -> Res.string.settings_update_check
}
