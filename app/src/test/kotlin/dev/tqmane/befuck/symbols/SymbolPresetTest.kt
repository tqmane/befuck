package dev.tqmane.befuck.symbols

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SymbolPresetTest {
    @Test fun bundledPresetUsesCurrentSchemaAndIncludesEveryReaderSlot() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3600852.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        assertNotNull(KnownMappings.find(values.getString("versionName"), preset.getLong("version_code")))
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "remotePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset disables $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values,
                "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset missing $it", record.has(it)) }
        }
    }

    @Test fun preset31011MatchesCodecSchemaAndGridClickMappings() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3606462.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        assertEquals(3606462L, preset.getLong("version_code"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        val mapping = KnownMappings.find(values.getString("versionName"), preset.getLong("version_code"))
        assertNotNull(mapping)
        assertNull(mapping!!.gridCardClickReplacement)
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset missing $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values, "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset 3.101.1 missing $it", record.has(it)) }
        }
        for ((ver, code, expected) in listOf(
            Triple("3.97.0", 3597523L, 8 to 7),
            Triple("3.97.1", 3599414L, 8 to 7),
            Triple("3.98.0", 3600852L, null),
            Triple("3.99.1", 3603560L, null),
            Triple("3.100.0", 3604882L, null),
            Triple("3.101.1", 3606462L, null),
            Triple("3.102.0", 3606719L, null),
            Triple("3.103.0", 3607763L, null),
            Triple("3.104.0", 3609504L, null),
            Triple("3.105.1", 3611068L, null),
            Triple("3.106.0", 3611214L, null),
        )) {
            assertEquals("gridCardClickReplacement mismatch for $ver", expected, KnownMappings.find(ver, code)!!.gridCardClickReplacement)
        }
    }

    @Test fun mappings31011UseDomainBlurStateClassesAndRewriter() {
        val mapping = KnownMappings.find("3.101.1", 3606462L)!!
        assertEquals("a48", mapping.className(HostClass.BlurredPostState))
        assertEquals("b48", mapping.className(HostClass.RegularPostState))
        assertEquals("c48", mapping.className(HostClass.PostViewState))
        assertEquals("d48", mapping.className(HostClass.HomeFeedPost))
        val rewriterMethod = mapping.javaClass.getMethod("feedBlurModelRewriter", ClassLoader::class.java)
        assertEquals(HostMappings::class.java, rewriterMethod.declaringClass)
        val blurSwitchMethod = mapping.javaClass.getMethod("feedPostBlurSwitchInvoke", ClassLoader::class.java)
        assertEquals(KnownMappings31011::class.java, blurSwitchMethod.declaringClass)
    }

    @Test fun preset31020MatchesCodecSchemaAndGridClickMappings() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3606719.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        assertEquals(3606719L, preset.getLong("version_code"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        val mapping = KnownMappings.find(values.getString("versionName"), preset.getLong("version_code"))
        assertNotNull(mapping)
        assertNull(mapping!!.gridCardClickReplacement)
        assertEquals(4, mapping.mediaFlipBranch)
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset 3.102.0 missing $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values, "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset 3.102.0 missing $it", record.has(it)) }
        }
    }

    @Test fun mappings31020UseDomainBlurStateClassesAndRewriter() {
        val mapping = KnownMappings.find("3.102.0", 3606719L)!!
        assertEquals("qd8", mapping.className(HostClass.BlurredPostState))
        assertEquals("rd8", mapping.className(HostClass.RegularPostState))
        assertEquals("sd8", mapping.className(HostClass.PostViewState))
        assertEquals("td8", mapping.className(HostClass.HomeFeedPost))
        assertEquals(14, mapping.homeFeedPostFieldCount)
        val rewriterMethod = mapping.javaClass.getMethod("feedBlurModelRewriter", ClassLoader::class.java)
        assertEquals(HostMappings::class.java, rewriterMethod.declaringClass)
        val blurSwitchMethod = mapping.javaClass.getMethod("feedPostBlurSwitchInvoke", ClassLoader::class.java)
        assertEquals(KnownMappings31020::class.java, blurSwitchMethod.declaringClass)
    }

    @Test fun preset31030MatchesCodecSchemaAndGridClickMappings() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3607763.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        assertEquals(3607763L, preset.getLong("version_code"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        val mapping = KnownMappings.find(values.getString("versionName"), preset.getLong("version_code"))
        assertNotNull(mapping)
        assertNull(mapping!!.gridCardClickReplacement)
        assertEquals(4, mapping.mediaFlipBranch)
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset 3.103.0 missing $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values, "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset 3.103.0 missing $it", record.has(it)) }
        }
    }

    @Test fun mappings31030UseDomainBlurStateClassesAndRewriter() {
        val mapping = KnownMappings.find("3.103.0", 3607763L)!!
        assertEquals("ge8", mapping.className(HostClass.BlurredPostState))
        assertEquals("he8", mapping.className(HostClass.RegularPostState))
        assertEquals("ie8", mapping.className(HostClass.PostViewState))
        assertEquals("je8", mapping.className(HostClass.HomeFeedPost))
        assertEquals(13, mapping.homeFeedPostFieldCount)
        assertTrue(mapping.requiresRuntimeRecovery)
        val rewriterMethod = mapping.javaClass.getMethod("feedBlurModelRewriter", ClassLoader::class.java)
        assertEquals(HostMappings::class.java, rewriterMethod.declaringClass)
        val blurSwitchMethod = mapping.javaClass.getMethod("feedPostBlurSwitchInvoke", ClassLoader::class.java)
        assertEquals(KnownMappings31030::class.java, blurSwitchMethod.declaringClass)
        val feedSyncMethod = mapping.javaClass.getMethod("feedSyncSymbols", ClassLoader::class.java)
        assertEquals(KnownMappings31030::class.java, feedSyncMethod.declaringClass)
    }

    @Test fun preset31040MatchesCodecSchemaAndGridClickMappings() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3609504.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        assertEquals(3609504L, preset.getLong("version_code"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        val mapping = KnownMappings.find(values.getString("versionName"), preset.getLong("version_code"))
        assertNotNull(mapping)
        assertNull(mapping!!.gridCardClickReplacement)
        assertEquals(4, mapping.mediaFlipBranch)
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset 3.104.0 missing $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values, "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset 3.104.0 missing $it", record.has(it)) }
        }
    }

    @Test fun mappings31040UseDomainBlurStateClassesAndRewriter() {
        val mapping = KnownMappings.find("3.104.0", 3609504L)!!
        assertEquals("gg8", mapping.className(HostClass.BlurredPostState))
        assertEquals("hg8", mapping.className(HostClass.RegularPostState))
        assertEquals("ig8", mapping.className(HostClass.PostViewState))
        assertEquals("jg8", mapping.className(HostClass.HomeFeedPost))
        assertEquals(13, mapping.homeFeedPostFieldCount)
        assertTrue(mapping.requiresRuntimeRecovery)
        val rewriterMethod = mapping.javaClass.getMethod("feedBlurModelRewriter", ClassLoader::class.java)
        assertEquals(HostMappings::class.java, rewriterMethod.declaringClass)
        val blurSwitchMethod = mapping.javaClass.getMethod("feedPostBlurSwitchInvoke", ClassLoader::class.java)
        assertEquals(KnownMappings31040::class.java, blurSwitchMethod.declaringClass)
        val feedSyncMethod = mapping.javaClass.getMethod("feedSyncSymbols", ClassLoader::class.java)
        assertEquals(KnownMappings31040::class.java, feedSyncMethod.declaringClass)
    }

    @Test fun preset31051MatchesCodecSchemaAndGridClickMappings() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3611068.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        assertEquals(3611068L, preset.getLong("version_code"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        val mapping = KnownMappings.find(values.getString("versionName"), preset.getLong("version_code"))
        assertNotNull(mapping)
        assertNull(mapping!!.gridCardClickReplacement)
        assertEquals(4, mapping.mediaFlipBranch)
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset 3.105.1 missing $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values, "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset 3.105.1 missing $it", record.has(it)) }
        }
    }

    @Test fun mappings31051UseDomainBlurStateClassesAndRewriter() {
        val mapping = KnownMappings.find("3.105.1", 3611068L)!!
        assertEquals("bf8", mapping.className(HostClass.BlurredPostState))
        assertEquals("cf8", mapping.className(HostClass.RegularPostState))
        assertEquals("df8", mapping.className(HostClass.PostViewState))
        assertEquals("ef8", mapping.className(HostClass.HomeFeedPost))
        assertEquals(13, mapping.homeFeedPostFieldCount)
        assertTrue(mapping.requiresRuntimeRecovery)
        val rewriterMethod = mapping.javaClass.getMethod("feedBlurModelRewriter", ClassLoader::class.java)
        assertEquals(HostMappings::class.java, rewriterMethod.declaringClass)
        val blurSwitchMethod = mapping.javaClass.getMethod("feedPostBlurSwitchInvoke", ClassLoader::class.java)
        assertEquals(KnownMappings31051::class.java, blurSwitchMethod.declaringClass)
        val feedSyncMethod = mapping.javaClass.getMethod("feedSyncSymbols", ClassLoader::class.java)
        assertEquals(KnownMappings31051::class.java, feedSyncMethod.declaringClass)
    }

    @Test fun preset31060MatchesCodecSchemaAndGridClickMappings() {
        val preset = RuntimeEnvironment.getApplication().assets.open("befuck/symbols-3611214.json")
            .bufferedReader().use { JSONObject(it.readText()) }
        assertEquals(SymbolCacheCodec.SCHEMA, preset.getInt("schema"))
        assertEquals(3611214L, preset.getLong("version_code"))
        val values = preset.getJSONObject("symbols").getJSONObject("values")
        val mapping = KnownMappings.find(values.getString("versionName"), preset.getLong("version_code"))
        assertNotNull(mapping)
        assertNull(mapping!!.gridCardClickReplacement)
        assertEquals(8, mapping.mediaFlipBranch)
        val feed = values.getJSONObject("feedMediaSymbols").getJSONObject("values")
        for (reader in listOf("corePostLocationSymbols", "mapPlaceholderLocationSymbols", "friendGraphSymbols")) {
            assertFalse("Preset 3.106.0 missing $reader", feed.isNull(reader))
        }
        for ((key, record) in listOf("rootKeys" to values, "feedKeys" to feed)) {
            val field = SymbolCacheCodec::class.java.getDeclaredField(key).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val names = field.get(SymbolCacheCodec) as List<String>
            names.forEach { assertTrue("Preset 3.106.0 missing $it", record.has(it)) }
        }
    }

    @Test fun mappings31060UseDomainBlurStateClassesAndRewriter() {
        val mapping = KnownMappings.find("3.106.0", 3611214L)!!
        assertEquals("wj8", mapping.className(HostClass.BlurredPostState))
        assertEquals("xj8", mapping.className(HostClass.RegularPostState))
        assertEquals("yj8", mapping.className(HostClass.PostViewState))
        assertEquals("zj8", mapping.className(HostClass.HomeFeedPost))
        assertEquals(13, mapping.homeFeedPostFieldCount)
        assertTrue(mapping.requiresRuntimeRecovery)
        val rewriterMethod = mapping.javaClass.getMethod("feedBlurModelRewriter", ClassLoader::class.java)
        assertEquals(HostMappings::class.java, rewriterMethod.declaringClass)
        val blurSwitchMethod = mapping.javaClass.getMethod("feedPostBlurSwitchInvoke", ClassLoader::class.java)
        assertEquals(KnownMappings31060::class.java, blurSwitchMethod.declaringClass)
        val feedSyncMethod = mapping.javaClass.getMethod("feedSyncSymbols", ClassLoader::class.java)
        assertEquals(KnownMappings31060::class.java, feedSyncMethod.declaringClass)
    }

    @Test fun feedSyncEnumNameMatcherHandlesPascalAndUpperSnakeCase() {
        assertTrue(FeedSyncSymbolResolver.enumNameMatches("Post", "Post"))
        assertTrue(FeedSyncSymbolResolver.enumNameMatches("POST", "Post"))
        assertTrue(FeedSyncSymbolResolver.enumNameMatches("HardRefresh", "HardRefresh"))
        assertTrue(FeedSyncSymbolResolver.enumNameMatches("HARD_REFRESH", "HardRefresh"))
        assertTrue(FeedSyncSymbolResolver.enumNameMatches("FULL", "Full"))
        assertFalse(FeedSyncSymbolResolver.enumNameMatches("DIRECT_DEAL", "Post"))
        assertFalse(FeedSyncSymbolResolver.enumNameMatches(null, "Post"))
    }
}
