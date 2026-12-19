package dev.tqmane.befuck.symbols

import android.content.Context
import android.content.pm.ApplicationInfo
import dev.tqmane.befuck.runtime.RuntimeSymbolCache
import org.json.JSONArray
import org.json.JSONObject
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.query.FindClass
import org.luckypray.dexkit.query.FindMethod
import org.luckypray.dexkit.query.matchers.ClassMatcher
import org.luckypray.dexkit.query.matchers.MethodMatcher
import org.luckypray.dexkit.query.matchers.MethodsMatcher
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.function.Consumer

/**
 * Resolved Feed V2 host contracts for proactive feed refresh, full post hydration,
 * and Room-backed CorePost reads without requiring manual per-card scrolling.
 */
class FeedSyncSymbols(
    val stateHolderClass: Class<*>,
    val stateHolderUpdateMethod: Method?,
    val fetchHomeFeedField: Field?,
    val fetchHomeFeedMethod: Method?,
    val hardRefreshTrigger: Any?,
    val getHomeFeedContentField: Field,
    val getHomeFeedContentMethod: Method,
    val homeFeedContentClass: Class<*>,
    val itemsIdsField: Field,
    val feedItemClass: Class<*>,
    val itemIdField: Field,
    val itemTypeField: Field,
    val itemSponsoredField: Field,
    val fetchPostsUseCaseClass: Class<*>,
    val fetchPostsMethod: Method,
    val postIdConstructor: Constructor<*>,
    val fullHydrationSize: Any,
    val getCorePostByIdClass: Class<*>,
    val getCorePostByIdMethod: Method,
    val flowClass: Class<*>,
    val flowFirstMethod: Method,
    val continuationInterface: Class<*>,
    val coroutineBridgeClass: Class<*>,
    val coroutineBridgeStateField: Field,
    val resultSuccessClass: Class<*>? = null,
    val resultFailureClass: Class<*>? = null,
) {
    init {
        stateHolderUpdateMethod?.isAccessible = true
        fetchHomeFeedField?.isAccessible = true
        fetchHomeFeedMethod?.isAccessible = true
        getHomeFeedContentField.isAccessible = true
        getHomeFeedContentMethod.isAccessible = true
        itemsIdsField.isAccessible = true
        itemIdField.isAccessible = true
        itemTypeField.isAccessible = true
        itemSponsoredField.isAccessible = true
        fetchPostsMethod.isAccessible = true
        postIdConstructor.isAccessible = true
        getCorePostByIdMethod.isAccessible = true
        flowFirstMethod.isAccessible = true
        coroutineBridgeStateField.isAccessible = true
    }

    val canFetchRemoteHomeFeed: Boolean
        get() = fetchHomeFeedField != null && fetchHomeFeedMethod != null && hardRefreshTrigger != null

    /**
     * Extract ordered, distinct non-sponsored post IDs from a host HomeFeedContent instance.
     * Excludes ads/DirectDeals, sponsored slots, blank values, and unsent local draft IDs.
     */
    fun extractPostIds(homeFeed: Any?): List<String> {
        if (homeFeed == null || !homeFeedContentClass.isInstance(homeFeed)) return emptyList()
        val rawItems = runCatching { itemsIdsField.get(homeFeed) as? List<*> }.getOrNull() ?: return emptyList()
        val seen = LinkedHashSet<String>(rawItems.size)
        for (item in rawItems) {
            if (item == null || !feedItemClass.isInstance(item)) continue
            val isSponsored = runCatching { itemSponsoredField.getBoolean(item) }.getOrDefault(true)
            if (isSponsored) continue
            val typeName = runCatching {
                val value = itemTypeField.get(item)
                (value as? Enum<*>)?.name ?: value?.toString()
            }.getOrNull()
            if (!FeedSyncSymbolResolver.enumNameMatches(typeName, "Post")) continue
            val id = runCatching { itemIdField.get(item) as? String }.getOrNull()
                ?.takeIf { it.isNotBlank() && it.length <= 512 && !it.startsWith("berealLocal") }
                ?: continue
            seen += id
        }
        return seen.toList()
    }

    fun wrapPostIds(postIds: List<String>): List<Any> =
        postIds.map { id -> postIdConstructor.newInstance(id) }

    fun isFailureResult(result: Any?): Boolean {
        if (result == null) return false
        if (result is Throwable) return true
        if (resultSuccessClass != null && resultSuccessClass.isInstance(result)) return false
        if (resultFailureClass != null && resultFailureClass.isInstance(result)) return true
        return false
    }

    fun newCoroutineBridge(callback: Any, coroutineContext: Any): Any {
        val constructor = coroutineBridgeClass.declaredConstructors
            .firstOrNull { it.parameterCount in 3..4 }
            ?.apply { isAccessible = true }
            ?: error("FeedSync coroutine bridge constructor unavailable")
        val bridge = if (constructor.parameterCount == 4) {
            constructor.newInstance(callback, coroutineContext, null, callback)
        } else {
            constructor.newInstance(callback, coroutineContext, null)
        }
        coroutineBridgeStateField.setInt(bridge, 1)
        return bridge
    }
}

/**
 * Resolves Feed V2 proactive sync contracts independently of SymbolCacheCodec.SCHEMA,
 * using version-verified mappings first and validated SharedPreferences / DexKit fallback.
 */
object FeedSyncSymbolResolver {
    private const val CACHE_KEY = "reader:feed-sync"
    private const val SCHEMA = 2

    @Volatile
    private var cachedSymbols: Pair<String, FeedSyncSymbols>? = null

    @Volatile
    private var cachedUnavailableIdentity: String? = null

    @Volatile
    private var lastModuleInfo: ApplicationInfo? = null

    @JvmStatic
    fun clearCache() {
        cachedSymbols = null
        cachedUnavailableIdentity = null
    }

    internal fun resetForTesting() {
        cachedSymbols = null
        cachedUnavailableIdentity = null
        lastModuleInfo = null
    }

    internal fun resolveIdentity(
        host: Context,
        module: ApplicationInfo?,
        versionName: String?,
        versionCode: Long,
    ): String {
        if (module != null) {
            lastModuleInfo = module
        }
        return RuntimeSymbolCache.identity(host, module ?: lastModuleInfo, versionName, versionCode)
    }

    @JvmStatic
    @Synchronized
    fun resolve(
        host: Context,
        loader: ClassLoader,
        module: ApplicationInfo?,
        versionName: String?,
        versionCode: Long,
        logger: Consumer<String>,
    ): FeedSyncSymbols? {
        val app = host.applicationContext ?: host
        val identity = resolveIdentity(app, module, versionName, versionCode)
        cachedSymbols?.takeIf { it.first == identity }?.let { return it.second }
        if (cachedUnavailableIdentity == identity) return null

        KnownMappings.find(versionName, versionCode)?.feedSyncSymbols(loader)?.let { known ->
            cachedUnavailableIdentity = null
            cachedSymbols = identity to known
            logger.accept("[FeedSync] Resolved version-verified Feed V2 proactive sync contracts")
            return known
        }

        val settings = app.getSharedPreferences("befuck_runtime", Context.MODE_PRIVATE)
        val stored = settings.getString(CACHE_KEY, null)
        if (stored != null) {
            val json = runCatching { JSONObject(stored) }.getOrNull()
            if (json != null &&
                json.optInt("schema", -1) == SCHEMA &&
                json.optString("identity", "") == identity
            ) {
                if (json.optBoolean("unavailable", false)) {
                    cachedUnavailableIdentity = identity
                    return null
                }
                val restored = runCatching {
                    Descriptor.read(json.getJSONObject("members"), loader).bind()
                }.getOrNull()
                if (restored != null) {
                    cachedUnavailableIdentity = null
                    cachedSymbols = identity to restored
                    logger.accept("[FeedSync] Restored validated Feed V2 sync signatures")
                    return restored
                }
            }
            settings.edit().remove(CACHE_KEY).apply()
        }

        return try {
            val descriptor = runCatching {
                System.loadLibrary("dexkit")
                DexKitBridge.create(loader, true).use { bridge ->
                    bridge.setThreadNum(2)
                    scan(bridge, loader)
                }
            }.getOrElse {
                BeRealSymbolResolver.openDexKit(app.applicationInfo.sourceDir).use { bridge ->
                    bridge.setThreadNum(2)
                    scan(bridge, loader)
                }
            }
            val symbols = descriptor.bind()
            cachedUnavailableIdentity = null
            cachedSymbols = identity to symbols
            settings.edit().putString(
                CACHE_KEY,
                JSONObject()
                    .put("schema", SCHEMA)
                    .put("identity", identity)
                    .put("members", descriptor.json())
                    .toString(),
            ).apply()
            logger.accept("[FeedSync] Resolved Feed V2 proactive sync contracts via DexKit")
            symbols
        } catch (failure: Throwable) {
            val validHostLoader = runCatching {
                Class.forName("bereal.app.BeRealApplication", false, loader)
            }.isSuccess
            if (validHostLoader) {
                cachedUnavailableIdentity = identity
                settings.edit().putString(
                    CACHE_KEY,
                    JSONObject()
                        .put("schema", SCHEMA)
                        .put("identity", identity)
                        .put("unavailable", true)
                        .toString(),
                ).apply()
            } else {
                settings.edit().remove(CACHE_KEY).apply()
            }
            logger.accept("[FeedSync] Proactive Feed V2 sync unavailable (${failure.javaClass.simpleName})")
            null
        }
    }

    internal data class KnownFeedSyncConfig(
        val stateHolder: String,
        val fetchHomeFeedField: String,
        val fetchHomeFeedMethod: String,
        val getHomeFeedContentField: String,
        val getHomeFeedContentMethod: String,
        val homeFeedContent: String,
        val itemsIdsField: String,
        val feedItem: String,
        val itemIdField: String,
        val itemTypeField: String,
        val itemSponsoredField: String,
        val fetchPostsUseCase: String,
        val fetchPostsMethod: String,
        val postId: String,
        val getCorePostById: String,
        val getCorePostByIdMethod: String,
        val flow: String,
        val flowOperators: String,
        val flowFirstMethod: String,
        val continuation: String,
        val coroutineBridge: String,
        val coroutineBridgeStateField: String,
        val resultSuccess: String? = null,
        val resultFailure: String? = null,
    )

    internal fun resolveKnown(loader: ClassLoader, config: KnownFeedSyncConfig): FeedSyncSymbols? = runCatching {
        val stateHolderClass = type(config.stateHolder, loader)
        val homeFeedContentClass = type(config.homeFeedContent, loader)
        val feedItemClass = type(config.feedItem, loader)
        val fetchPostsClass = type(config.fetchPostsUseCase, loader)
        val postIdClass = type(config.postId, loader)
        val getCorePostClass = type(config.getCorePostById, loader)
        val flowClass = type(config.flow, loader)
        val continuationInterface = type(config.continuation, loader)
        val coroutineBridgeClass = type(config.coroutineBridge, loader)
        val resultSuccessClass = config.resultSuccess?.let { type(it, loader) }
        val resultFailureClass = config.resultFailure?.let { type(it, loader) }

        val fetchHomeFeedField = stateHolderClass.getDeclaredField(config.fetchHomeFeedField).accessible()
        val fetchHomeFeedMethod = fetchHomeFeedField.type.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.name == config.fetchHomeFeedMethod &&
                m.parameterCount == 2 &&
                m.returnType == Any::class.java &&
                findEnumConstant(m.parameterTypes[0], "HardRefresh") != null
        }.accessible()
        val hardRefreshTrigger = requireNotNull(findEnumConstant(fetchHomeFeedMethod.parameterTypes[0], "HardRefresh"))

        val getHomeFeedContentField = stateHolderClass.getDeclaredField(config.getHomeFeedContentField).accessible()
        val getHomeFeedContentMethod = getHomeFeedContentField.type.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.name == config.getHomeFeedContentMethod &&
                m.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType)) &&
                flowClass.isAssignableFrom(m.returnType)
        }.accessible()

        val stateHolderUpdateMethod = stateHolderClass.declaredMethods.singleOrNull { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Void.TYPE &&
                m.parameterCount == 5 &&
                m.parameterTypes[0] == homeFeedContentClass &&
                m.parameterTypes[1] == Boolean::class.javaPrimitiveType
        }?.accessible()

        val itemsIdsField = homeFeedContentClass.getDeclaredField(config.itemsIdsField).accessible().also {
            require(List::class.java.isAssignableFrom(it.type) && !Modifier.isStatic(it.modifiers))
        }
        val itemIdField = feedItemClass.getDeclaredField(config.itemIdField).accessible().also {
            require(it.type == String::class.java && !Modifier.isStatic(it.modifiers))
        }
        val itemTypeField = feedItemClass.getDeclaredField(config.itemTypeField).accessible().also {
            require(findEnumConstant(it.type, "Post") != null && !Modifier.isStatic(it.modifiers))
        }
        val itemSponsoredField = feedItemClass.getDeclaredField(config.itemSponsoredField).accessible().also {
            require(it.type == Boolean::class.javaPrimitiveType && !Modifier.isStatic(it.modifiers))
        }

        val fetchPostsMethod = fetchPostsClass.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.name == config.fetchPostsMethod &&
                m.parameterCount == 3 &&
                m.returnType == Any::class.java &&
                List::class.java.isAssignableFrom(m.parameterTypes[0]) &&
                findEnumConstant(m.parameterTypes[1], "Full") != null
        }.accessible()
        val fullHydrationSize = requireNotNull(findEnumConstant(fetchPostsMethod.parameterTypes[1], "Full"))
        val postIdConstructor = postIdClass.getDeclaredConstructor(String::class.java).apply { isAccessible = true }

        val getCorePostByIdMethod = getCorePostClass.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.name == config.getCorePostByIdMethod &&
                m.parameterCount == 3 &&
                m.returnType == Any::class.java &&
                m.parameterTypes[0] == String::class.java &&
                m.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                HostMappings.isContinuationContract(m.parameterTypes[2])
        }.accessible()

        val flowFirstMethod = type(config.flowOperators, loader)
            .getDeclaredMethod(config.flowFirstMethod, flowClass, continuationInterface)
            .accessible()
        val coroutineBridgeStateField = coroutineBridgeClass.getDeclaredField(config.coroutineBridgeStateField)
            .accessible().also { require(it.type == Int::class.javaPrimitiveType && !Modifier.isStatic(it.modifiers)) }

        FeedSyncSymbols(
            stateHolderClass = stateHolderClass,
            stateHolderUpdateMethod = stateHolderUpdateMethod,
            fetchHomeFeedField = fetchHomeFeedField,
            fetchHomeFeedMethod = fetchHomeFeedMethod,
            hardRefreshTrigger = hardRefreshTrigger,
            getHomeFeedContentField = getHomeFeedContentField,
            getHomeFeedContentMethod = getHomeFeedContentMethod,
            homeFeedContentClass = homeFeedContentClass,
            itemsIdsField = itemsIdsField,
            feedItemClass = feedItemClass,
            itemIdField = itemIdField,
            itemTypeField = itemTypeField,
            itemSponsoredField = itemSponsoredField,
            fetchPostsUseCaseClass = fetchPostsClass,
            fetchPostsMethod = fetchPostsMethod,
            postIdConstructor = postIdConstructor,
            fullHydrationSize = fullHydrationSize,
            getCorePostByIdClass = getCorePostClass,
            getCorePostByIdMethod = getCorePostByIdMethod,
            flowClass = flowClass,
            flowFirstMethod = flowFirstMethod,
            continuationInterface = continuationInterface,
            coroutineBridgeClass = coroutineBridgeClass,
            coroutineBridgeStateField = coroutineBridgeStateField,
            resultSuccessClass = resultSuccessClass,
            resultFailureClass = resultFailureClass,
        )
    }.getOrNull()

    internal fun resolveResultPair(
        successes: List<Class<*>>,
        failures: List<Class<*>>,
    ): Pair<Class<*>?, Class<*>?> {
        val sharedSuperPairs = failures.flatMap { failure ->
            val base = failure.superclass?.takeIf { it != Any::class.java } ?: return@flatMap emptyList()
            successes.filter { success -> success != failure && success.superclass == base }
                .map { success -> success to failure }
        }.distinct()
        sharedSuperPairs.singleOrNull()?.let { return it }
        return successes.singleOrNull() to failures.singleOrNull()
    }

    private fun scan(bridge: DexKitBridge, loader: ClassLoader): Descriptor {
        fun toStringClasses(vararg anchors: String): List<Class<*>> = bridge.findClass(
            FindClass.create().matcher(
                ClassMatcher.create().methods(
                    MethodsMatcher.create().add(
                        MethodMatcher.create()
                            .name("toString")
                            .returnType(String::class.java)
                            .paramCount(0)
                            .usingStrings(*anchors),
                    ),
                ),
            ),
        ).filter { data ->
            data.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
                ),
            ).any { it.usingStrings.containsAll(anchors.toList()) }
        }.distinctBy { it.descriptor }
            .mapNotNull { runCatching { it.getInstance(loader) }.getOrNull() }

        fun uniqueToStringClass(vararg anchors: String): Class<*> = toStringClasses(*anchors).single()

        val homeFeedContentClass = uniqueToStringClass("HomeFeedContent(itemsIds=", ", trackingItems=")
        val itemsIdsField = instanceFields(homeFeedContentClass)
            .single { List::class.java.isAssignableFrom(it.type) }

        val feedItemClass = uniqueToStringClass(
            "FeedItemIdDomainModel(id=",
            ", type=",
            ", isSponsored=",
            ", orderIndex=",
        )
        val feedItemFields = instanceFields(feedItemClass)
        val itemIdField = feedItemFields.single { it.type == String::class.java }
        val itemSponsoredField = feedItemFields.single { it.type == Boolean::class.javaPrimitiveType }
        val itemTypeField = feedItemFields.single { findEnumConstant(it.type, "Post") != null }

        val postIdClass = bridge.findClass(
            FindClass.create().matcher(ClassMatcher.create().usingStrings("PostId(postId=")),
        ).mapNotNull { data ->
            runCatching { data.getInstance(loader) }.getOrNull()?.takeIf { cls ->
                val fields = instanceFields(cls)
                fields.size == 1 && fields[0].type == String::class.java &&
                    runCatching { cls.getDeclaredConstructor(String::class.java) }.isSuccess
            }
        }.distinctBy { it.name }.single()

        val postUseCaseBundle = uniqueToStringClass(", fetchPostsUseCase=", ", getCorePostByIdUseCase=")
        val bundleFields = instanceFields(postUseCaseBundle)
        val fetchPostsField = bundleFields.single { field ->
            field.type.declaredMethods.count { m ->
                !Modifier.isStatic(m.modifiers) &&
                    m.returnType == Any::class.java &&
                    m.parameterCount == 3 &&
                    List::class.java.isAssignableFrom(m.parameterTypes[0]) &&
                    findEnumConstant(m.parameterTypes[1], "Full") != null &&
                    findEnumConstant(m.parameterTypes[1], "Small") != null &&
                    HostMappings.isContinuationContract(m.parameterTypes[2])
            } == 1
        }
        val fetchPostsClass = fetchPostsField.type
        val fetchPostsMethod = fetchPostsClass.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Any::class.java &&
                m.parameterCount == 3 &&
                List::class.java.isAssignableFrom(m.parameterTypes[0]) &&
                findEnumConstant(m.parameterTypes[1], "Full") != null &&
                HostMappings.isContinuationContract(m.parameterTypes[2])
        }.accessible()

        val getCorePostField = bundleFields.single { field ->
            field.type.declaredMethods.count { m ->
                !Modifier.isStatic(m.modifiers) &&
                    m.returnType == Any::class.java &&
                    m.parameterCount == 3 &&
                    m.parameterTypes[0] == String::class.java &&
                    m.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                    HostMappings.isContinuationContract(m.parameterTypes[2])
            } == 1
        }
        val getCorePostClass = getCorePostField.type
        val getCorePostByIdMethod = getCorePostClass.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Any::class.java &&
                m.parameterCount == 3 &&
                m.parameterTypes[0] == String::class.java &&
                m.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                HostMappings.isContinuationContract(m.parameterTypes[2])
        }.accessible()

        val flowFirstMethod = bridge.findMethod(
            FindMethod.create().matcher(
                MethodMatcher.create()
                    .modifiers(Modifier.STATIC)
                    .paramCount(2)
                    .returnType(Any::class.java)
                    .usingStrings("Expected at least one element"),
            ),
        ).filter { data ->
            data.usingStrings.contains("Expected at least one element") &&
                !data.usingStrings.contains("Expected at least one element matching the predicate")
        }.mapNotNull { runCatching { it.getMethodInstance(loader) }.getOrNull() }
            .filter { m ->
                m.parameterTypes[0].isInterface && HostMappings.isContinuationContract(m.parameterTypes[1])
            }.distinctBy { "${it.declaringClass.name}#${it.name}" }.single().accessible()
        val flowClass = flowFirstMethod.parameterTypes[0]
        val continuationInterface = flowFirstMethod.parameterTypes[1]

        val stateHolderClass = bridge.findClass(
            FindClass.create().matcher(ClassMatcher.create().usingStrings("RefreshFeedStateHolderV2")),
        ).mapNotNull { runCatching { it.getInstance(loader) }.getOrNull() }
            .filter { cls ->
                instanceFields(cls).any { field ->
                    field.type.declaredMethods.any { m ->
                        !Modifier.isStatic(m.modifiers) &&
                            m.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType)) &&
                            flowClass.isAssignableFrom(m.returnType)
                    }
                }
            }.distinctBy { it.name }.single()

        val stateHolderFields = instanceFields(stateHolderClass)
        val getHomeFeedContentField = stateHolderFields.single { field ->
            field.type.declaredMethods.count { m ->
                !Modifier.isStatic(m.modifiers) &&
                    m.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType)) &&
                    flowClass.isAssignableFrom(m.returnType)
            } == 1
        }
        val getHomeFeedContentMethod = getHomeFeedContentField.type.declaredMethods.single { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType)) &&
                flowClass.isAssignableFrom(m.returnType)
        }.accessible()

        val fetchHomeFeedField = stateHolderFields.singleOrNull { field ->
            field.type.declaredMethods.count { m ->
                !Modifier.isStatic(m.modifiers) &&
                    m.returnType == Any::class.java &&
                    m.parameterCount == 2 &&
                    findEnumConstant(m.parameterTypes[0], "HardRefresh") != null &&
                    findEnumConstant(m.parameterTypes[0], "FirstCall") != null &&
                    HostMappings.isContinuationContract(m.parameterTypes[1])
            } == 1
        }
        val fetchHomeFeedMethod = fetchHomeFeedField?.type?.declaredMethods?.singleOrNull { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Any::class.java &&
                m.parameterCount == 2 &&
                findEnumConstant(m.parameterTypes[0], "HardRefresh") != null &&
                HostMappings.isContinuationContract(m.parameterTypes[1])
        }?.accessible()

        val stateHolderUpdateMethod = stateHolderClass.declaredMethods.singleOrNull { m ->
            !Modifier.isStatic(m.modifiers) &&
                m.returnType == Void.TYPE &&
                m.parameterCount == 5 &&
                m.parameterTypes[0] == homeFeedContentClass &&
                m.parameterTypes[1] == Boolean::class.javaPrimitiveType
        }?.accessible()

        val continuationImplClass = listOfNotNull(
            fetchPostsMethod.parameterTypes.lastOrNull(),
            fetchHomeFeedMethod?.parameterTypes?.lastOrNull(),
            getCorePostByIdMethod.parameterTypes.lastOrNull(),
        ).firstOrNull { !it.isInterface }
            ?: error("Concrete coroutine ContinuationImpl parameter unavailable")
        val coroutineContextType = continuationInterface.declaredMethods
            .single { it.parameterCount == 0 }.returnType
        val coroutineBridgeClass = bridge.findClass(
            FindClass.create().matcher(
                ClassMatcher.create()
                    .superClass(continuationImplClass.name)
                    .usingStrings("This coroutine had already completed"),
            ),
        ).mapNotNull { runCatching { it.getInstance(loader) }.getOrNull() }
            .first { cls ->
                cls.declaredConstructors.any { ctor ->
                    ctor.parameterCount in 3..4 &&
                        ctor.parameterTypes[0].isAssignableFrom(continuationInterface) &&
                        ctor.parameterTypes[1].isAssignableFrom(coroutineContextType)
                } && instanceFields(cls).any { it.type == Int::class.javaPrimitiveType }
            }
        val coroutineBridgeStateField = instanceFields(coroutineBridgeClass)
            .first { it.type == Int::class.javaPrimitiveType }

        val (resultSuccessClass, resultFailureClass) = runCatching {
            val failures = toStringClasses("Failure(value=")
            val successes = toStringClasses("Success(value=")
            resolveResultPair(successes, failures)
        }.getOrDefault(null to null)

        return Descriptor(
            stateHolderClass = stateHolderClass,
            stateHolderUpdateMethod = stateHolderUpdateMethod,
            fetchHomeFeedField = fetchHomeFeedField,
            fetchHomeFeedMethod = fetchHomeFeedMethod,
            getHomeFeedContentField = getHomeFeedContentField,
            getHomeFeedContentMethod = getHomeFeedContentMethod,
            homeFeedContentClass = homeFeedContentClass,
            itemsIdsField = itemsIdsField,
            feedItemClass = feedItemClass,
            itemIdField = itemIdField,
            itemTypeField = itemTypeField,
            itemSponsoredField = itemSponsoredField,
            fetchPostsUseCaseClass = fetchPostsClass,
            fetchPostsMethod = fetchPostsMethod,
            postIdClass = postIdClass,
            getCorePostByIdClass = getCorePostClass,
            getCorePostByIdMethod = getCorePostByIdMethod,
            flowClass = flowClass,
            flowFirstMethod = flowFirstMethod,
            continuationInterface = continuationInterface,
            coroutineBridgeClass = coroutineBridgeClass,
            coroutineBridgeStateField = coroutineBridgeStateField,
            resultSuccessClass = resultSuccessClass,
            resultFailureClass = resultFailureClass,
        )
    }

    internal fun enumNameMatches(actual: String?, expected: String): Boolean {
        if (actual == null) return false
        return actual.replace("_", "").equals(expected.replace("_", ""), ignoreCase = true)
    }

    private fun findEnumConstant(type: Class<*>, name: String): Any? {
        type.enumConstants?.firstOrNull { enumNameMatches((it as? Enum<*>)?.name, name) }?.let { return it }
        return runCatching {
            val values = type.getDeclaredMethod("values").apply { isAccessible = true }.invoke(null) as? Array<*>
            values?.firstOrNull {
                enumNameMatches((it as? Enum<*>)?.name, name) || enumNameMatches(it?.toString(), name)
            }
        }.getOrNull()
    }

    private fun instanceFields(owner: Class<*>): List<Field> =
        owner.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.map { it.accessible() }

    private fun Field.accessible(): Field = apply { isAccessible = true }
    private fun Method.accessible(): Method = apply { isAccessible = true }

    private fun type(name: String, loader: ClassLoader): Class<*> = when (name) {
        "void" -> Void.TYPE
        "boolean" -> Boolean::class.javaPrimitiveType!!
        "int" -> Int::class.javaPrimitiveType!!
        "long" -> Long::class.javaPrimitiveType!!
        else -> Class.forName(name, false, loader)
    }

    private data class Descriptor(
        val stateHolderClass: Class<*>,
        val stateHolderUpdateMethod: Method?,
        val fetchHomeFeedField: Field?,
        val fetchHomeFeedMethod: Method?,
        val getHomeFeedContentField: Field,
        val getHomeFeedContentMethod: Method,
        val homeFeedContentClass: Class<*>,
        val itemsIdsField: Field,
        val feedItemClass: Class<*>,
        val itemIdField: Field,
        val itemTypeField: Field,
        val itemSponsoredField: Field,
        val fetchPostsUseCaseClass: Class<*>,
        val fetchPostsMethod: Method,
        val postIdClass: Class<*>,
        val getCorePostByIdClass: Class<*>,
        val getCorePostByIdMethod: Method,
        val flowClass: Class<*>,
        val flowFirstMethod: Method,
        val continuationInterface: Class<*>,
        val coroutineBridgeClass: Class<*>,
        val coroutineBridgeStateField: Field,
        val resultSuccessClass: Class<*>?,
        val resultFailureClass: Class<*>?,
    ) {
        fun bind(): FeedSyncSymbols {
            val hardRefresh = fetchHomeFeedMethod?.let { requireNotNull(findEnumConstant(it.parameterTypes[0], "HardRefresh")) }
            val fullHydration = requireNotNull(findEnumConstant(fetchPostsMethod.parameterTypes[1], "Full"))
            val postIdCtor = postIdClass.getDeclaredConstructor(String::class.java).apply { isAccessible = true }
            return FeedSyncSymbols(
                stateHolderClass = stateHolderClass,
                stateHolderUpdateMethod = stateHolderUpdateMethod,
                fetchHomeFeedField = fetchHomeFeedField,
                fetchHomeFeedMethod = fetchHomeFeedMethod,
                hardRefreshTrigger = hardRefresh,
                getHomeFeedContentField = getHomeFeedContentField,
                getHomeFeedContentMethod = getHomeFeedContentMethod,
                homeFeedContentClass = homeFeedContentClass,
                itemsIdsField = itemsIdsField,
                feedItemClass = feedItemClass,
                itemIdField = itemIdField,
                itemTypeField = itemTypeField,
                itemSponsoredField = itemSponsoredField,
                fetchPostsUseCaseClass = fetchPostsUseCaseClass,
                fetchPostsMethod = fetchPostsMethod,
                postIdConstructor = postIdCtor,
                fullHydrationSize = fullHydration,
                getCorePostByIdClass = getCorePostByIdClass,
                getCorePostByIdMethod = getCorePostByIdMethod,
                flowClass = flowClass,
                flowFirstMethod = flowFirstMethod,
                continuationInterface = continuationInterface,
                coroutineBridgeClass = coroutineBridgeClass,
                coroutineBridgeStateField = coroutineBridgeStateField,
                resultSuccessClass = resultSuccessClass,
                resultFailureClass = resultFailureClass,
            )
        }

        fun json(): JSONObject = JSONObject()
            .put("stateHolderClass", stateHolderClass.name)
            .put("stateHolderUpdateMethod", stateHolderUpdateMethod?.let(::methodJson) ?: JSONObject.NULL)
            .put("fetchHomeFeedField", fetchHomeFeedField?.let(::fieldJson) ?: JSONObject.NULL)
            .put("fetchHomeFeedMethod", fetchHomeFeedMethod?.let(::methodJson) ?: JSONObject.NULL)
            .put("getHomeFeedContentField", fieldJson(getHomeFeedContentField))
            .put("getHomeFeedContentMethod", methodJson(getHomeFeedContentMethod))
            .put("homeFeedContentClass", homeFeedContentClass.name)
            .put("itemsIdsField", fieldJson(itemsIdsField))
            .put("feedItemClass", feedItemClass.name)
            .put("itemIdField", fieldJson(itemIdField))
            .put("itemTypeField", fieldJson(itemTypeField))
            .put("itemSponsoredField", fieldJson(itemSponsoredField))
            .put("fetchPostsUseCaseClass", fetchPostsUseCaseClass.name)
            .put("fetchPostsMethod", methodJson(fetchPostsMethod))
            .put("postIdClass", postIdClass.name)
            .put("getCorePostByIdClass", getCorePostByIdClass.name)
            .put("getCorePostByIdMethod", methodJson(getCorePostByIdMethod))
            .put("flowClass", flowClass.name)
            .put("flowFirstMethod", methodJson(flowFirstMethod))
            .put("continuationInterface", continuationInterface.name)
            .put("coroutineBridgeClass", coroutineBridgeClass.name)
            .put("coroutineBridgeStateField", fieldJson(coroutineBridgeStateField))
            .put("resultSuccessClass", resultSuccessClass?.name ?: JSONObject.NULL)
            .put("resultFailureClass", resultFailureClass?.name ?: JSONObject.NULL)

        companion object {
            private fun fieldJson(field: Field): JSONObject = JSONObject()
                .put("owner", field.declaringClass.name)
                .put("name", field.name)
                .put("type", field.type.name)

            private fun methodJson(method: Method): JSONObject = JSONObject()
                .put("owner", method.declaringClass.name)
                .put("name", method.name)
                .put("parameters", JSONArray(method.parameterTypes.map { it.name }))
                .put("returns", method.returnType.name)
                .put("static", Modifier.isStatic(method.modifiers))

            fun read(json: JSONObject, loader: ClassLoader): Descriptor {
                fun readField(key: String): Field {
                    val data = json.getJSONObject(key)
                    return type(data.getString("owner"), loader)
                        .getDeclaredField(data.getString("name"))
                        .accessible()
                        .also { require(it.type.name == data.getString("type")) }
                }
                fun readOptionalField(key: String): Field? =
                    if (json.isNull(key)) null else readField(key)
                fun readMethod(key: String): Method {
                    val data = json.getJSONObject(key)
                    val params = data.getJSONArray("parameters")
                    require(params.length() <= 16)
                    return type(data.getString("owner"), loader)
                        .getDeclaredMethod(data.getString("name"), *Array(params.length()) { type(params.getString(it), loader) })
                        .accessible()
                        .also {
                            require(it.returnType.name == data.getString("returns"))
                            require(Modifier.isStatic(it.modifiers) == data.getBoolean("static"))
                        }
                }
                fun readOptionalMethod(key: String): Method? =
                    if (json.isNull(key)) null else readMethod(key)
                fun readOptionalClass(key: String): Class<*>? =
                    if (json.isNull(key)) null else type(json.getString(key), loader)

                return Descriptor(
                    stateHolderClass = type(json.getString("stateHolderClass"), loader),
                    stateHolderUpdateMethod = readOptionalMethod("stateHolderUpdateMethod"),
                    fetchHomeFeedField = readOptionalField("fetchHomeFeedField"),
                    fetchHomeFeedMethod = readOptionalMethod("fetchHomeFeedMethod"),
                    getHomeFeedContentField = readField("getHomeFeedContentField"),
                    getHomeFeedContentMethod = readMethod("getHomeFeedContentMethod"),
                    homeFeedContentClass = type(json.getString("homeFeedContentClass"), loader),
                    itemsIdsField = readField("itemsIdsField"),
                    feedItemClass = type(json.getString("feedItemClass"), loader),
                    itemIdField = readField("itemIdField"),
                    itemTypeField = readField("itemTypeField"),
                    itemSponsoredField = readField("itemSponsoredField"),
                    fetchPostsUseCaseClass = type(json.getString("fetchPostsUseCaseClass"), loader),
                    fetchPostsMethod = readMethod("fetchPostsMethod"),
                    postIdClass = type(json.getString("postIdClass"), loader),
                    getCorePostByIdClass = type(json.getString("getCorePostByIdClass"), loader),
                    getCorePostByIdMethod = readMethod("getCorePostByIdMethod"),
                    flowClass = type(json.getString("flowClass"), loader),
                    flowFirstMethod = readMethod("flowFirstMethod"),
                    continuationInterface = type(json.getString("continuationInterface"), loader),
                    coroutineBridgeClass = type(json.getString("coroutineBridgeClass"), loader),
                    coroutineBridgeStateField = readField("coroutineBridgeStateField"),
                    resultSuccessClass = readOptionalClass("resultSuccessClass"),
                    resultFailureClass = readOptionalClass("resultFailureClass"),
                )
            }
        }
    }
}
