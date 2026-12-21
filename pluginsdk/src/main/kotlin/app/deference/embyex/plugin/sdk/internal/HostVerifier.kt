package app.deference.embyex.plugin.sdk.internal

import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import java.security.MessageDigest

/**
 * Decides whether the app behind a binder call is a trusted EmbyEx build: one
 * signed with a certificate in [certificates] or, when [trustSameSigner] is set,
 * with this plugin's own key.
 *
 * The bind permission alone is not enough: an app installed before EmbyEx can
 * declare the same permission name with a weaker protection level. EmbyEx is
 * visible to the plugin because it binds to the plugin's service, so these
 * lookups work under package visibility filtering.
 *
 * Throws [IllegalArgumentException] when an entry of [certificates] is not a SHA-256 digest.
 */
internal class HostVerifier(
    private val packageManager: PackageManager,
    certificates: Set<String>,
    private val trustSameSigner: Boolean,
) {
    private val digests: List<ByteArray> = certificates.map { sha256FromHex(value = it) }

    /**
     * True when the app with [uid] is signed with a trusted certificate. The
     * plugin's own UID is never trusted: outside a binder call `getCallingUid()`
     * returns it, and the check must fail closed there.
     */
    fun isTrusted(uid: Int): Boolean =
        uid != Process.myUid() &&
            (digests.any { isSignedWith(uid = uid, digest = it) } || isSameSigner(uid = uid))

    private fun isSameSigner(uid: Int): Boolean =
        trustSameSigner && packageManager.checkSignatures(Process.myUid(), uid) == PackageManager.SIGNATURE_MATCH

    /** Uses the signing history on API 28+, so a rotated EmbyEx key still matches its original digest. */
    private fun isSignedWith(
        uid: Int,
        digest: ByteArray,
    ): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageManager.hasSigningCertificate(uid, digest, PackageManager.CERT_INPUT_SHA256)
    } else {
        legacySignerDigests(uid = uid).any { it.contentEquals(digest) }
    }

    /** API 24–27, where `GET_SIGNATURES` is the only way to read signers. */
    @Suppress("DEPRECATION")
    private fun legacySignerDigests(uid: Int): List<ByteArray> {
        val sha256 = MessageDigest.getInstance("SHA-256")
        return packageManager.getPackagesForUid(uid).orEmpty().flatMap { packageName ->
            val info = try {
                packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
            info?.signatures.orEmpty().map { sha256.digest(it.toByteArray()) }
        }
    }
}

/** Parses a SHA-256 digest written as hex, with or without colons, in either case. */
private fun sha256FromHex(value: String): ByteArray {
    val hex = value.replace(
        oldValue = ":",
        newValue = "",
    ).lowercase()
    require(hex.length == SHA256_HEX_LENGTH && hex.all { it in '0'..'9' || it in 'a'..'f' }) {
        "Not a SHA-256 certificate digest: $value"
    }
    return ByteArray(size = SHA256_HEX_LENGTH / 2) { index ->
        hex.substring(
            startIndex = index * 2,
            endIndex = index * 2 + 2,
        ).toInt(radix = 16).toByte()
    }
}

private const val SHA256_HEX_LENGTH = 64
