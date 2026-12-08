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
    }

    private fun hostContext(hostPackage: String = "com.bereal.ft"): Context =
        object : ContextWrapper(app) {
            override fun getPackageName(): String = hostPackage
        }

    private fun installStandalonePackage(packageName: String, versionName: String, versionCode: Long, sourceDir: String) {
        val info = PackageInfo().apply {
            this.packageName = packageName
            this.versionName = versionName
            longVersionCode = versionCode
            applicationInfo = ApplicationInfo().apply {
                this.packageName = packageName
                this.sourceDir = sourceDir
            }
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
            assertTrue(currentIdentity.endsWith(":${BuildConfig.SYMBOL_REVISION}"))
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

    @Test fun sameVersionSymbolRevisionChangeInvalidatesStaleCachedSignatures() {
        val oldBuild = RuntimeSymbolCache.formatIdentity(
            hostPackage = "com.bereal.ft",
            hostVersionName = "3.103.0",
            hostVersionCode = 3607763L,
            modulePackage = BuildConfig.APPLICATION_ID,
            moduleVersionName = BuildConfig.VERSION_NAME,
            moduleVersionCode = BuildConfig.VERSION_CODE.toLong(),
            symbolRevision = "11111111",
        )
        val rebuiltWithFixedPreset = RuntimeSymbolCache.formatIdentity(
            hostPackage = "com.bereal.ft",
            hostVersionName = "3.103.0",
            hostVersionCode = 3607763L,
            modulePackage = BuildConfig.APPLICATION_ID,
            moduleVersionName = BuildConfig.VERSION_NAME,
            moduleVersionCode = BuildConfig.VERSION_CODE.toLong(),
            symbolRevision = "22222222",
        )
        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, oldBuild))
        settings.edit()
            .putString("symbol_json", "cached-null-grid-symbol")
            .putString("reader:feed-sync", "cached-feed-sync")
            .commit()

        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, rebuiltWithFixedPreset))
        assertFalse(settings.contains("symbol_json"))
        assertFalse(settings.contains("reader:feed-sync"))
        assertFalse(RuntimeSymbolCache.invalidateIfChanged(settings, rebuiltWithFixedPreset))
    }

    @Test fun moduleVersionUpdateInvalidatesCachedSymbolsEvenWithSameHostVersion() {
        val host = hostContext()
        val module = installed(BuildConfig.APPLICATION_ID, apk("module-update.apk", "module"))
        val v1 = RuntimeSymbolCache.resolveModuleIdentity(
            host = host,
            module = module,
            compiledVersionName = "0.9.3",
            compiledVersionCode = 18L,
            compiledSymbolRevision = "aaaa1111",
        )
        val v2 = RuntimeSymbolCache.resolveModuleIdentity(
            host = host,
            module = module,
            compiledVersionName = "0.9.4",
            compiledVersionCode = 19L,
            compiledSymbolRevision = "aaaa1111",
        )
        val id1 = RuntimeSymbolCache.formatIdentity("com.bereal.ft", "3.103.0", 3607763L, v1.packageName, v1.versionName, v1.versionCode, v1.symbolRevision)
        val id2 = RuntimeSymbolCache.formatIdentity("com.bereal.ft", "3.103.0", 3607763L, v2.packageName, v2.versionName, v2.versionCode, v2.symbolRevision)

        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, id1))
        settings.edit()
            .putString("symbol_json", "cached-null-grid-symbol")
            .putString("reader:feed-sync", "cached-feed-sync")
            .commit()

        assertTrue(RuntimeSymbolCache.invalidateIfChanged(settings, id2))
        assertFalse(settings.contains("symbol_json"))
        assertFalse(settings.contains("reader:feed-sync"))
        assertFalse(RuntimeSymbolCache.invalidateIfChanged(settings, id2))
    }

    @Test fun visibleStandaloneModuleDoesNotShadowEmbeddedModuleOrNullModuleBackgroundPath() {
        val host = hostContext()
        val standaloneApk = apk("standalone-v18.apk", "standalone")
        val embeddedApk = apk("embedded-v19.apk", "embedded")
        installStandalonePackage(BuildConfig.APPLICATION_ID, "0.9.3", 18L, standaloneApk.absolutePath)

        val embeddedModule = installed(BuildConfig.APPLICATION_ID, embeddedApk)
        val resolvedEmbedded = RuntimeSymbolCache.resolveModuleIdentity(
            host = host,
            module = embeddedModule,
            compiledVersionName = "0.9.4",
            compiledVersionCode = 19L,
            compiledSymbolRevision = "bbbb2222",
        )
        assertEquals("0.9.4", resolvedEmbedded.versionName)
        assertEquals(19L, resolvedEmbedded.versionCode)
        assertEquals("bbbb2222", resolvedEmbedded.symbolRevision)

        // Updating only the visible standalone APK must not alter the embedded module's identity.
        installStandalonePackage(BuildConfig.APPLICATION_ID, "0.9.5", 20L, standaloneApk.absolutePath)
        val afterStandaloneUpdate = RuntimeSymbolCache.resolveModuleIdentity(
            host = host,
            module = embeddedModule,
            compiledVersionName = "0.9.4",
            compiledVersionCode = 19L,
            compiledSymbolRevision = "bbbb2222",
        )
        assertEquals(resolvedEmbedded, afterStandaloneUpdate)

        // Background module=null path matches the executing module identically.
        val backgroundResolved = RuntimeSymbolCache.resolveModuleIdentity(
            host = host,
            module = null,
            compiledVersionName = "0.9.4",
            compiledVersionCode = 19L,
            compiledSymbolRevision = "bbbb2222",
        )
        assertEquals(resolvedEmbedded, backgroundResolved)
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

    @Test fun hiddenModulePackageAndNullModuleMatchCompiledIdentity() {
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
            symbolRevision = BuildConfig.SYMBOL_REVISION,
        )
        assertEquals(expected, identity(module = module))
        assertEquals(expected, identity(module = null))
    }
}
