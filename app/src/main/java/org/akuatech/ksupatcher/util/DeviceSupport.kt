package org.akuatech.ksupatcher.util

import android.os.Build
import android.system.Os
import java.io.File

/**
 * Device-specific quirks that ksud cannot infer reliably from the running
 * userspace alone.
 *
 * The KMI follows the kernel branch, not the Android userspace version. For
 * example, onyx runs an Android 16 system on the android15-6.6 GKI branch, so
 * using the SDK level to pick the LKM would select the wrong module.
 */
object DeviceSupport {

    data class Profile(
        val codename: String,
        val displayName: String,
        val kmi: String,
        val usesInitBoot: Boolean,
    )

    private val knownProfiles = listOf(
        Profile(
            codename = "onyx",
            displayName = "Xiaomi onyx (POCO F7 / Redmi Turbo 4 Pro)",
            kmi = "android15-6.6",
            usesInitBoot = true,
        ),
    )

    fun currentProfile(): Profile? {
        val direct = setOf(
            Build.DEVICE,
            Build.PRODUCT,
            Build.PRODUCT.substringBefore('_'),
        ).filter { it.isNotBlank() }
            .map { it.lowercase() }
            .toSet()

        knownProfiles.firstOrNull { it.codename.lowercase() in direct }?.let { return it }

        // Some ROMs expose a different Build.DEVICE; fall back to properties.
        val props = setOf(
            getProp("ro.product.device"),
            getProp("ro.product.name").substringBefore('_'),
        ).filter { it.isNotBlank() }
            .map { it.lowercase() }
            .toSet()

        return knownProfiles.firstOrNull { it.codename.lowercase() in props }
    }

    /**
     * KMI to use when the user has not selected one explicitly.
     *
     * A known device profile wins over the kernel heuristic because some
     * kernels have more than one valid KMI (5.10 exists in android12-5.10 and
     * android13-5.10, for instance).
     */
    fun defaultKmi(): String {
        currentProfile()?.kmi?.let { return it }
        val release = runCatching { Os.uname().release }.getOrNull().orEmpty()
        return kmiFromKernel(release, Build.VERSION.SDK_INT) ?: "android12-5.10"
    }

    /**
     * Map a kernel release (e.g. "6.6.144-4k-g1de7b5120ff3") to the matching
     * KernelSU KMI. Returns null when the kernel is too old / unrecognised.
     *
     * [sdk] disambiguates kernel branches that exist in more than one Android
     * release (5.10 and 5.15). It defaults to the running SDK level.
     */
    fun kmiFromKernel(release: String, sdk: Int = Build.VERSION.SDK_INT): String? {
        val version = release.substringBefore('-')
        val parts = version.split('.')
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: return null

        return when {
            major > 6 || (major == 6 && minor >= 18) -> "android17-6.18"
            major == 6 && minor >= 12 -> "android16-6.12"
            major == 6 && minor >= 6 -> "android15-6.6"
            major == 6 -> "android14-6.1"
            major == 5 && minor >= 15 -> if (sdk >= 34) "android14-5.15" else "android13-5.15"
            major == 5 && minor >= 10 -> if (sdk >= 33) "android13-5.10" else "android12-5.10"
            else -> null
        }
    }

    /**
     * Whether the device boots from a dedicated init_boot partition.
     *
     * Android 13+ GKI devices normally do. Known profiles override the
     * heuristic so a device with an unusual property setup still works.
     */
    fun usesInitBoot(): Boolean {
        currentProfile()?.let { return it.usesInitBoot }
        if (runCatching { File("/dev/block/by-name/init_boot").exists() }.getOrDefault(false)) {
            return true
        }
        val release = runCatching { Os.uname().release }.getOrNull().orEmpty()
        val gkiKernel = release.startsWith("5.10") ||
            release.startsWith("5.15") ||
            release.startsWith("6.")
        return gkiKernel && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    private fun getProp(key: String): String = runCatching {
        val process = ProcessBuilder("getprop", key).start()
        process.inputStream.bufferedReader().use { it.readText().trim() }
            .also { process.waitFor() }
    }.getOrDefault("")
}
