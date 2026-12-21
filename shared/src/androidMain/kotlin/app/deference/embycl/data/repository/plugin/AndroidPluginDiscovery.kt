package app.deference.embycl.data.repository.plugin

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.content.ContextCompat
import app.deference.embycl.domain.model.plugin.IncompatibleReason
import app.deference.embycl.domain.model.plugin.PluginId
import app.deference.embyex.plugin.sdk.PluginContract
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.security.MessageDigest

/**
 * Finds plugin apps: apps with a service for [PluginContract.ACTION_MEDIA_SERVER].
 * They are visible on Android 11+ through the `<queries>` entry in the manifest.
 * Everything a plugin declares is untrusted and checked here.
 */
@Single
internal class AndroidPluginDiscovery(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    /** Installed plugin apps, sorted by name. Emits now, then after every app install, update, change or removal. */
    val installed: Flow<List<InstalledPlugin>> = packageChanges()
        .conflate()
        .map { query() }
        .flowOn(ioDispatcher)

    /** [id] as installed right now, or null when it isn't installed or declares no plugin service. */
    suspend fun find(id: PluginId): InstalledPlugin? = withContext(ioDispatcher) {
        query(packageName = id.packageName).singleOrNull()
    }

    /**
     * True when [id] is installed and signed with [certificateSha256]. On API 28+
     * this follows Android's signing history, so a plugin whose key was rotated
     * with proof still matches the certificate the user approved.
     */
    suspend fun isSignedWith(
        id: PluginId,
        certificateSha256: String,
    ): Boolean = withContext(ioDispatcher) {
        val digest = parseFingerprint(value = certificateSha256) ?: return@withContext false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                packageManager.hasSigningCertificate(id.packageName, digest, PackageManager.CERT_INPUT_SHA256)
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
        } else {
            packageInfo(packageName = id.packageName)
                ?.let(::signerFingerprints)
                ?.singleOrNull() == certificateSha256
        }
    }

    private fun packageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                trySend(element = Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        // Package broadcasts come from the system, which still reaches a not-exported receiver.
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(element = Unit)
        awaitClose { appContext.unregisterReceiver(receiver) }
    }

    /** All plugin apps, or only [packageName] when given. */
    private fun query(packageName: String? = null): List<InstalledPlugin> = queryServices(packageName = packageName)
        .mapNotNull { it.serviceInfo }
        .filter { it.exported }
        .groupBy { it.packageName }
        .mapNotNull { (packageName, services) ->
            describe(
                packageName = packageName,
                services = services,
            )
        }
        .sortedBy { it.name.lowercase() }

    @Suppress("DEPRECATION")
    private fun queryServices(packageName: String?): List<ResolveInfo> {
        val intent = Intent(PluginContract.ACTION_MEDIA_SERVER).setPackage(packageName)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentServices(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
            )
        } else {
            packageManager.queryIntentServices(intent, PackageManager.GET_META_DATA)
        }
    }

    /** Null when the app disappeared while being read. */
    private fun describe(
        packageName: String,
        services: List<ServiceInfo>,
    ): InstalledPlugin? {
        val info = packageInfo(packageName = packageName) ?: return null
        val service = services.first()
        val fingerprints = signerFingerprints(info = info)
        val setupActivity = setupActivity(service = service)
        val apiVersion = service.metaData?.getInt(PluginContract.META_API_VERSION, 0) ?: 0
        return InstalledPlugin(
            id = PluginId(packageName = packageName),
            name = displayText(value = info.applicationInfo?.loadLabel(packageManager)) ?: packageName,
            versionName = displayText(value = info.versionName),
            certificateSha256 = fingerprints.singleOrNull(),
            service = ComponentName(packageName, service.name),
            setupActivity = setupActivity,
            incompatibility = when {
                services.size > 1 -> IncompatibleReason.SEVERAL_SERVICES
                service.permission != PluginContract.PERMISSION_BIND -> IncompatibleReason.NOT_PROTECTED
                fingerprints.size != 1 -> IncompatibleReason.SEVERAL_SIGNERS
                apiVersion < MIN_API_VERSION -> IncompatibleReason.API_TOO_OLD
                apiVersion > PluginContract.API_VERSION -> IncompatibleReason.API_TOO_NEW
                setupActivity == null -> IncompatibleReason.NO_SETUP_SCREEN
                else -> null
            },
        )
    }

    /** The exported activity named by the service's meta-data, inside the plugin's own package. */
    private fun setupActivity(service: ServiceInfo): ComponentName? {
        val declared = service.metaData?.getString(PluginContract.META_SETUP_ACTIVITY)?.trim()
        if (declared.isNullOrEmpty()) return null
        val className = if (declared.startsWith('.') || '.' !in declared) {
            "${service.packageName}.${declared.removePrefix(".")}"
        } else {
            declared
        }
        val component = ComponentName(service.packageName, className)
        val activity = try {
            packageManager.getActivityInfo(component, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        return component.takeIf { activity.exported }
    }

    @Suppress("DEPRECATION")
    private fun packageInfo(packageName: String): PackageInfo? {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                packageManager.getPackageInfo(packageName, flags)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    /** Fingerprints of the certificates the app is signed with now. */
    @Suppress("DEPRECATION")
    private fun signerFingerprints(info: PackageInfo): List<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            info.signatures
        }
        val sha256 = MessageDigest.getInstance("SHA-256")
        return signatures.orEmpty().map { formatFingerprint(digest = sha256.digest(it.toByteArray())) }
    }

    private companion object {
        /** The oldest plugin API this EmbyEx can talk to. */
        const val MIN_API_VERSION = 1

        /** Plugin labels and versions are untrusted: one line, no control characters, bounded length. */
        const val MAX_DISPLAY_LENGTH = 80
        const val SHA256_BYTES = 32

        fun displayText(value: CharSequence?): String? = value
            ?.toString()
            ?.filterNot { it.isISOControl() }
            ?.trim()
            ?.take(n = MAX_DISPLAY_LENGTH)
            ?.takeIf { it.isNotEmpty() }

        fun formatFingerprint(digest: ByteArray): String =
            digest.joinToString(separator = ":") { byte -> "%02X".format(byte) }

        /** Parses [formatFingerprint]'s output. Null for anything else. */
        fun parseFingerprint(value: String): ByteArray? {
            val pairs = value.split(':')
            if (pairs.size != SHA256_BYTES) return null
            val bytes = pairs.mapNotNull { pair ->
                if (pair.length != 2) return@mapNotNull null
                val high = pair[0].digitToIntOrNull(radix = 16) ?: return@mapNotNull null
                val low = pair[1].digitToIntOrNull(radix = 16) ?: return@mapNotNull null
                (high * 16 + low).toByte()
            }
            return bytes.toByteArray().takeIf { it.size == SHA256_BYTES }
        }
    }
}
