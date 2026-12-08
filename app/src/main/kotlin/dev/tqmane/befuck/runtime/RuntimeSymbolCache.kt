package dev.tqmane.befuck.runtime

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import dev.tqmane.befuck.BuildConfig

/**
 * Semantic cache identity keyed by host and executing-module package/version metadata plus
 * a build-time CRC32 revision of symbol mappings and bundled presets.
 *
 * Avoids APK filesystem path, size, mtime, and SHA-256 hashing so moving or reinstalling an
 * identical APK keeps the cache intact, while host updates, module version updates, embedded
 * NPatch module updates, and same-version preset/resolver rebuilds all invalidate cleanly.
 */
internal object RuntimeSymbolCache {
    private const val IDENTITY_KEY = "symbol_cache_identity"
    private const val FORMAT_VERSION = "v2"

    internal data class ModuleIdentity(
        val packageName: String,
        val versionName: String?,
        val versionCode: Long,
        val symbolRevision: String,
    )

    fun hostIdentity(hostPackage: String?, hostVersionName: String?, hostVersionCode: Long): String =
        "$FORMAT_VERSION|host=${sanitize(hostPackage)}:${sanitize(hostVersionName)}:$hostVersionCode"

    fun identity(
        host: Context,
        module: ApplicationInfo?,
        hostVersionName: String?,
        hostVersionCode: Long,
    ): String {
        val resolvedModule = resolveModuleIdentity(host, module)
        return formatIdentity(
            hostPackage = host.packageName,
            hostVersionName = hostVersionName,
            hostVersionCode = hostVersionCode,
            modulePackage = resolvedModule.packageName,
            moduleVersionName = resolvedModule.versionName,
            moduleVersionCode = resolvedModule.versionCode,
            symbolRevision = resolvedModule.symbolRevision,
        )
    }

    internal fun formatIdentity(
        hostPackage: String?,
        hostVersionName: String?,
        hostVersionCode: Long,
        modulePackage: String?,
        moduleVersionName: String?,
        moduleVersionCode: Long,
        symbolRevision: String = BuildConfig.SYMBOL_REVISION,
    ): String {
        val revSuffix = sanitize(symbolRevision).takeIf { it.isNotEmpty() }?.let { ":$it" }.orEmpty()
        return "${hostIdentity(hostPackage, hostVersionName, hostVersionCode)}|" +
            "module=${sanitize(modulePackage)}:${sanitize(moduleVersionName)}:$moduleVersionCode$revSuffix"
    }

    private fun sanitize(value: String?): String =
        value.orEmpty().replace('|', '_').replace(':', '_')

    internal fun resolveModuleIdentity(
        host: Context,
        module: ApplicationInfo?,
        compiledPackage: String = BuildConfig.APPLICATION_ID,
        compiledVersionName: String = BuildConfig.VERSION_NAME,
        compiledVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
        compiledSymbolRevision: String = BuildConfig.SYMBOL_REVISION,
    ): ModuleIdentity {
        val modulePackage = module?.packageName?.takeIf { it.isNotBlank() } ?: compiledPackage
        // For the executing module itself (root Xposed, NPatch embedded copy, or background
        // module=null calls), compiled BuildConfig metadata always reflects the running DEX and
        // its bundled presets without being shadowed by a separate standalone installation.
        if (modulePackage == compiledPackage) {
            return ModuleIdentity(
                packageName = compiledPackage,
                versionName = compiledVersionName,
                versionCode = compiledVersionCode,
                symbolRevision = compiledSymbolRevision,
            )
        }

        // For any non-self module package, inspect the supplied APK archive first and only accept
        // PackageManager.getPackageInfo when it describes that exact APK.
        val pm = runCatching { host.packageManager }.getOrNull()
        val archivePath = module?.sourceDir?.takeIf { it.isNotBlank() }
        if (pm != null && archivePath != null) {
            val archive = runCatching { getPackageArchiveInfoCompat(pm, archivePath) }.getOrNull()
            val archivePackage: String? = archive?.packageName
            if (archive != null && (archivePackage.isNullOrEmpty() || archivePackage == modulePackage)) {
                return ModuleIdentity(
                    packageName = modulePackage,
                    versionName = archive.versionName,
                    versionCode = archive.longVersionCode,
                    symbolRevision = "",
                )
            }
        }
        if (pm != null) {
            val installed = runCatching { getPackageInfoCompat(pm, modulePackage) }.getOrNull()
            val installedDir = installed?.applicationInfo?.sourceDir
            if (installed != null && (archivePath == null || installedDir == archivePath)) {
                return ModuleIdentity(
                    packageName = modulePackage,
                    versionName = installed.versionName,
                    versionCode = installed.longVersionCode,
                    symbolRevision = "",
                )
            }
        }
        return ModuleIdentity(
            packageName = modulePackage,
            versionName = null,
            versionCode = -1L,
            symbolRevision = "",
        )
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
