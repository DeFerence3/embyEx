package app.deference.embyex.plugin.sdk

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager

/** Helpers for the plugin's sign-in activity. */
public object PluginSetup {
    /** The account EmbyEx asks to sign in again, or null for a new sign-in. */
    public fun requestedAccountId(intent: Intent): String? =
        intent.getStringExtra(PluginContract.EXTRA_ACCOUNT_ID)?.takeIf { it.isNotBlank() }

    /** The result to pass to setResult(Activity.RESULT_OK, …) after a successful sign-in. */
    public fun resultIntent(accountId: String): Intent =
        Intent().putExtra(
            PluginContract.EXTRA_ACCOUNT_ID,
            accountId,
        )

    /**
     * Whether EmbyEx started this activity for a result. Credentials should be
     * entered only then; callingPackage is null for any other start.
     */
    public fun isStartedByHost(activity: Activity): Boolean {
        val caller = activity.callingPackage ?: return false
        return activity.packageManager.checkPermission(
            PluginContract.PERMISSION_BIND,
            caller,
        ) == PackageManager.PERMISSION_GRANTED
    }
}
