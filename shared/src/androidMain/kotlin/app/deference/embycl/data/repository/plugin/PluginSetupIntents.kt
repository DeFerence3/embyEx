package app.deference.embycl.data.repository.plugin

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import app.deference.embycl.domain.model.plugin.PluginSignInScreen
import app.deference.embyex.plugin.sdk.PluginContract

/**
 * Opens a plugin's sign-in screen and reads its result, so the Android sign-in
 * launcher in the UI layer never touches the plugin SDK.
 */
internal object PluginSetupIntents {
    /**
     * An explicit intent to the plugin's setup activity, or null when [screen]'s
     * address isn't a component inside the plugin's own app. The intent carries
     * no extras or URI grants.
     */
    fun intent(screen: PluginSignInScreen): Intent? {
        val component = ComponentName.unflattenFromString(screen.address) ?: return null
        if (component.packageName != screen.pluginId.packageName) return null
        return Intent(PluginContract.ACTION_SETUP_ACCOUNT).setComponent(component)
    }

    /**
     * The account id a successful sign-in returned, or null when the plugin
     * cancelled or sent no usable id. The result comes from another app, so a
     * malformed one is treated as no result.
     */
    fun accountId(
        resultCode: Int,
        data: Intent?,
    ): String? {
        if (resultCode != Activity.RESULT_OK || data == null) return null
        val accountId = try {
            data.getStringExtra(PluginContract.EXTRA_ACCOUNT_ID)
        } catch (_: RuntimeException) {
            // A crafted extras bundle can fail to unparcel (BadParcelableException and similar).
            null
        }
        return PluginTrustPolicy.idOrNull(value = accountId)
    }
}
