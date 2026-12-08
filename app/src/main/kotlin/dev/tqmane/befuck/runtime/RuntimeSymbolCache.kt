package dev.tqmane.befuck.runtime

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import dev.tqmane.befuck.BuildConfig

/**
 * Semantic cache identity keyed by host and module package/version metadata.
 * Avoids APK filesystem path, size, mtime, and SHA-256 hashing so reinstalling or
 * moving the same host/module version does not spuriously invalidate resolved signatures.
 */
internal object RuntimeSymbolCache {
    private const val IDENTITY_KEY = "symbol_cache_identity"
    private const val FORMAT_VERSION = "v2"

    fun hostIdentity(hostPackage: String?, hostVersionName: String?, hostVersionCode: Long): String =
        "$FORMAT_VERSION|host=${sanitize(hostPackage)}:${sanitize(hostVersionName)}:$hostVersionCode"

    fun identity(
        host: Context,
        module: ApplicationInfo?,
        hostVersionName: String?,
        hostVersionCode: Long,
    ): String {
        val modulePackage = module?.packageName?.takeIf { it.isNotBlank() } ?: BuildConfig.APPLICATION_ID
        val (moduleVersionName, moduleVersionCode) = resolveModuleVersion(host, module, modulePackage)
        return formatIdentity(
            hostPackage = host.packageName,
            hostVersionName = hostVersionName,
            hostVersionCode = hostVersionCode,
            modulePackage = modulePackage,
            moduleVersionName = moduleVersionName,
            moduleVersionCode = moduleVersionCode,
        )
    }

    internal fun formatIdentity(
        hostPackage: String?,
        hostVersionName: String?,
        hostVersionCode: Long,
        modulePackage: String?,
        moduleVersionName: String?,
        moduleVersionCode: Long,
    ): String = "${hostIdentity(hostPackage, hostVersionName, hostVersionCode)}|" +
        "module=${sanitize(modulePackage)}:${sanitize(moduleVersionName)}:$moduleVersionCode"

    private fun sanitize(value: String?): String =
        value.orEmpty().replace('|', '_').replace(':', '_')

    private fun resolveModuleVersion(
        host: Context,
        module: ApplicationInfo?,
        modulePackage: String,
    ): Pair<String?, Long> {
        val pm = runCatching { host.packageManager }.getOrNull()
        if (pm != null) {
            val installed = runCatching { getPackageInfoCompat(pm, modulePackage) }.getOrNull()
            if (installed != null) {
                return installed.versionName to installed.longVersionCode
            }
            val archivePath = module?.sourceDir?.takeIf { it.isNotBlank() }
            if (archivePath != null) {
                val archive = runCatching { getPackageArchiveInfoCompat(pm, archivePath) }.getOrNull()
                if (archive != null) {
                    return archive.versionName to archive.longVersionCode
                }
            }
        }
        if (modulePackage == BuildConfig.APPLICATION_ID) {
            return BuildConfig.VERSION_NAME to BuildConfig.VERSION_CODE.toLong()
        }
        return null to -1L
    }

    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }

    private fun getPackageArchiveInfoCompat(pm: PackageManager, archivePath: String): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(archivePath, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(archivePath, 0)
        }

    fun invalidateIfChanged(settings: SharedPreferences, identity: String): Boolean {
        if (settings.getString(IDENTITY_KEY, null) == identity) return false
        val edit = settings.edit().remove("symbol_json").remove("force_scan")
        settings.all.keys.filter { it.startsWith("reader:") }.forEach(edit::remove)
        edit.putString(IDENTITY_KEY, identity).commit()
        return true
    }
}
