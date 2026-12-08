package dev.tqmane.befuck.runtime

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import dev.tqmane.befuck.BuildConfig
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [33])
class RuntimeSymbolCacheTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val settings get() = app.getSharedPreferences("symbol-cache-test", Context.MODE_PRIVATE)

    @Before fun reset() {
        settings.edit().clear().commit()
        installModulePackage(BuildConfig.APPLICATION_ID, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong())
    }

    private fun hostContext(hostPackage: String = "com.bereal.ft"): Context =
        object : ContextWrapper(app) {
            override fun getPackageName(): String = hostPackage
        }

    private fun installModulePackage(packageName: String, versionName: String, versionCode: Long) {
        val info = PackageInfo().apply {
            this.packageName = packageName
            this.versionName = versionName
            longVersionCode = versionCode
            applicationInfo = ApplicationInfo().apply { this.packageName = packageName }
        }
        shadowOf(app.packageManager).installPackage(info)
    }

    private fun installed(name: String, apk: File) = ApplicationInfo().apply {
        packageName = name
        sourceDir = apk.absolutePath
    }

    private fun apk(name: String, contents: String) = File(app.cacheDir, name).apply { writeText(contents) }

    private fun identity(
        host: Context = hostContext(),
        module: ApplicationInfo?,
        version: String = "3.103.0",
        code: Long = 3607763L,
    ) = RuntimeSymbolCache.identity(host, module, version, code)

    @Test fun unknownHostStillInitializesRecoverySettings() {
        val host = app.applicationInfo
        val module = ApplicationInfo(host).apply { packageName = BuildConfig.APPLICATION_ID }
        RuntimeKnowledge.initialize(app, javaClass.classLoader!!, "99.0.0", 9900000L, module)
        assertEquals("99.0.0", RuntimeKnowledge.versionName)
        assertEquals(9900000L, RuntimeKnowledge.versionCode)
        assertTrue(RuntimeKnowledge.enabled("auto_repair"))
        assertNotNull(RuntimeKnowledge.logFile())
        RuntimeKnowledge.setEnabled("diagnostics", false)
        assertFalse(RuntimeKnowledge.enabled("diagnostics"))
    }

    @Test fun legacySha256CacheIsMigratedWithoutRemovingSettingsRepairsOrSavedPosts() {
        settings.edit()
            .putString("symbol_cache_identity", "a".repeat(64))
            .putString("symbol_json", "old-null-signatures")
            .putString("reader:old#method", "old-fields")
            .putString("reader:feed-sync", "{\"schema\":1}")
            .putString("reader:post-map", "{\"schema\":1}")
            .putBoolean("force_scan", true)
            .putBoolean("prefer_preset", false)
            .putBoolean("auto_repair", false)
            .putString("repair:field", "manual-value")
            .putBoolean("manual:field", true)
            .putString("repair_info:field", "manual-provenance")
            .putString("archive_account", "owner")
            .commit()
        val module = installed(BuildConfig.APPLICATION_ID, apk("legacy-module.apk", "module"))
        app.openOrCreateDatabase("symbol-update-posts-test.db", Context.MODE_PRIVATE, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS saved_posts (id TEXT PRIMARY KEY)")
            db.execSQL("INSERT OR REPLACE INTO saved_posts VALUES ('saved-post')")
            val currentIdentity = identity(module = module)
            assertTrue(currentIdentity.startsWith("v2|host=com.bereal.ft:3.103.0:3607763|module="))
            assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, currentIdentity))
            assertFalse(settings.contains("symbol_json"))
            assertFalse(settings.contains("reader:old#method"))
            assertFalse(settings.contains("reader:feed-sync"))
            assertFalse(settings.contains("reader:post-map"))
            assertFalse(settings.contains("force_scan"))
            assertFalse(settings.getBoolean("prefer_preset", true))
            assertFalse(settings.getBoolean("auto_repair", true))
            assertEquals("manual-value", settings.getString("repair:field", null))
            assertTrue(settings.getBoolean("manual:field", false))
            assertEquals("manual-provenance", settings.getString("repair_info:field", null))
            assertEquals("owner", settings.getString("archive_account", null))
            db.rawQuery("SELECT id FROM saved_posts", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("saved-post", cursor.getString(0))
            }
        }
    }

    @Test fun sameVersionsRemainStableWhenApkPathSizeOrMtimeChange() {
        val moduleFileA = apk("module-a.apk", "module-v1")
        val moduleFileB = apk("module-b.apk", "module-v1-reinstalled-different-size-and-path")
        moduleFileB.setLastModified(moduleFileA.lastModified() + 60_000L)
        val moduleA = installed(BuildConfig.APPLICATION_ID, moduleFileA)
        val moduleB = installed(BuildConfig.APPLICATION_ID, moduleFileB)

        val firstIdentity = identity(module = moduleA)
        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, firstIdentity))
        settings.edit()
            .putString("symbol_json", "resolved-signatures")
            .putString("reader:feed-sync", "cached-feed-sync")
            .putBoolean("force_scan", true)
            .commit()

        val movedIdentity = identity(module = moduleB)
        assertEquals(firstIdentity, movedIdentity)
        assertFalse(RuntimeSymbolCache.invalidateIfChanged(settings, movedIdentity))
        assertEquals("resolved-signatures", settings.getString("symbol_json", null))
        assertEquals("cached-feed-sync", settings.getString("reader:feed-sync", null))
        assertTrue(settings.getBoolean("force_scan", false))
    }

    @Test fun moduleVersionUpdateInvalidatesCachedSymbolsEvenWithSameHostVersion() {
        val module = installed(BuildConfig.APPLICATION_ID, apk("module-update.apk", "module"))
        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, identity(module = module)))
        settings.edit()
            .putString("symbol_json", "cached-null-grid-symbol")
            .putString("reader:feed-sync", "cached-feed-sync")
            .commit()

        installModulePackage(
            BuildConfig.APPLICATION_ID,
            "${BuildConfig.VERSION_NAME}-next",
            BuildConfig.VERSION_CODE.toLong() + 1L,
        )
        val updatedIdentity = identity(module = module)
        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, updatedIdentity))
        assertFalse(settings.contains("symbol_json"))
        assertFalse(settings.contains("reader:feed-sync"))
        assertFalse(RuntimeSymbolCache.invalidateIfChanged(settings, updatedIdentity))
    }

    @Test fun hostVersionUpdateInvalidatesCachedSignatures() {
        val module = installed(BuildConfig.APPLICATION_ID, apk("host-update-module.apk", "module"))
        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, identity(module = module, version = "3.103.0", code = 3607763L)))
        settings.edit()
            .putString("symbol_json", "cached-signatures")
            .putString("reader:feed-sync", "cached-feed-sync")
            .putString("reader:post-map", "cached-post-map")
            .commit()

        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, identity(module = module, version = "3.104.0", code = 3608000L)))
        assertFalse(settings.contains("symbol_json"))
        assertFalse(settings.contains("reader:feed-sync"))
        assertFalse(settings.contains("reader:post-map"))
        assertFalse(RuntimeSymbolCache.invalidateIfChanged(settings, identity(module = module, version = "3.104.0", code = 3608000L)))
    }

    @Test fun hiddenModulePackageFallsBackToBuildConfigAndMatchesNullModule() {
        shadowOf(app.packageManager).removePackage(BuildConfig.APPLICATION_ID)
        val module = ApplicationInfo().apply {
            packageName = BuildConfig.APPLICATION_ID
            sourceDir = File(app.cacheDir, "nonexistent-module.apk").absolutePath
        }
        val expected = RuntimeSymbolCache.formatIdentity(
            hostPackage = "com.bereal.ft",
            hostVersionName = "3.103.0",
            hostVersionCode = 3607763L,
            modulePackage = BuildConfig.APPLICATION_ID,
            moduleVersionName = BuildConfig.VERSION_NAME,
            moduleVersionCode = BuildConfig.VERSION_CODE.toLong(),
        )
        assertEquals(expected, identity(module = module))
        assertEquals(expected, identity(module = null))
    }
}
