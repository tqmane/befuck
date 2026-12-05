package dev.tqmane.befuck.symbols

import dev.tqmane.befuck.download.PostLocation
import dev.tqmane.befuck.runtime.RuntimeKnowledge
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

data class FeedMediaSymbols(
    val postModelClass: Class<*>?,
    val postDeserializerMethod: Method?,
    val postIdField: Field?,
    val postTakenAtField: Field?,
    val postCaptionField: Field?,
    val postPrimaryField: Field?,
    val postPrimaryMediaField: Field?,
    val postSecondaryField: Field?,
    val postSecondaryMediaField: Field?,
    val postBtsMediaField: Field?,
    val mediaUrlField: Field?,
    val mediaWidthField: Field?,
    val mediaHeightField: Field?,
    val mediaTypeField: Field?,
    val postFeedCardComposableMethod: Method?,
    val postDataIdField: Field?,
    val postDataIsMineField: Field?,
    val viewStatePostDataField: Field?,
    val viewStateDualMediaField: Field?,
    val viewStateRealSponsoredPostUiStateField: Field?,
    val dualMediaPrimaryField: Field?,
    val dualMediaSecondaryField: Field?,
    val blurredMediaRenderMethod: Method?,
    val blurredOverlayComposableMethod: Method?,
    val corePostLocationSymbols: CorePostLocationSymbols? = null,
    val mapPlaceholderLocationSymbols: MapPlaceholderLocationSymbols? = null,
    val friendGraphSymbols: FriendGraphSymbols? = null,
    val remotePostLocationSymbols: RemotePostLocationSymbols? = null,
    val postDataOwnerUidField: Field? = null,
) {
    val canCaptureFeedMedia: Boolean
        get() = postModelClass != null && postDeserializerMethod != null && postIdField != null &&
            postPrimaryField != null && postSecondaryField != null && mediaUrlField != null

    val canCaptureVisibleFeedMedia: Boolean
        get() = postFeedCardComposableMethod != null && postDataIdField != null &&
            postDataIsMineField != null &&
            viewStatePostDataField != null && viewStateDualMediaField != null &&
            dualMediaPrimaryField != null && dualMediaSecondaryField != null

    val canUnblurLocally: Boolean
        get() = blurredMediaRenderMethod != null && blurredOverlayComposableMethod != null
}

/** Raw CorePost coordinates are read only after the post's author is safe to locate exactly. */
class CorePostLocationSymbols internal constructor(
    private val coreClass: Class<*>,
    private val owner: Field,
    private val ownerUid: Field,
    private val point: Field,
    private val latitude: Field,
    private val longitude: Field,
    private val postId: Field? = null,
    private val nativeFriendStatus: Field? = null,
) {
    fun isCorePost(value: Any?): Boolean = value != null && coreClass.isInstance(value)

    /** Host models are observed once constructed, not when a post map is opened. */
    val constructors: List<Constructor<*>> get() = coreClass.declaredConstructors
        .filter { !it.isSynthetic && it.parameterCount in 3..64 }
        .map { it.apply { isAccessible = true } }

    /** Author and post identity alone; reading this never touches location coordinates. */
    fun identity(model: Any?): Pair<String, String>? = runCatching {
        if (model == null || !coreClass.isInstance(model)) return@runCatching null
        val id = (postId?.get(model) as? String)?.takeIf { it.isNotBlank() && it.length <= 512 }
            ?: return@runCatching null
        val author = owner.get(model) ?: return@runCatching null
        val uid = (ownerUid.get(author) as? String)?.takeIf { it.isNotBlank() && it.length <= 512 }
            ?: return@runCatching null
        id to uid
    }.getOrNull()

    /** Native friend status alone does not expose coordinates. */
    fun nativeAccepted(model: Any): Boolean = runCatching {
        coreClass.isInstance(model) && (nativeFriendStatus?.get(owner.get(model)) as? Enum<*>)?.name == "Accepted"
    }.getOrDefault(false)

    /** Presence-only check; does not read or expose any coordinate value. */
    fun hasLocationFieldValue(model: Any?): Boolean = runCatching {
        model != null && coreClass.isInstance(model) && point.get(model) != null
    }.getOrDefault(false)

    /** Pre-graph prefetch may ask the host MapUseCase unless the host marks a non-friend state. */
    internal fun allowsHostMapPrefetch(model: Any): Boolean = runCatching {
        if (!coreClass.isInstance(model)) return@runCatching false
        val author = owner.get(model) ?: return@runCatching false
        val status = (nativeFriendStatus?.get(author) as? Enum<*>)?.name
        status == null || status !in DENIED_NATIVE_STATUSES
    }.getOrDefault(false)

    fun snapshot(model: Any, viewerUid: String?, friendUids: Set<String> = emptySet(),
        allowNativeAccepted: Boolean = false): PostLocation? = runCatching {
        if (viewerUid.isNullOrBlank() || !coreClass.isInstance(model)) return@runCatching null
        val author = owner.get(model) ?: return@runCatching null
        val uid = (ownerUid.get(author) as? String)?.takeIf(String::isNotBlank) ?: return@runCatching null
        // Host-native Accepted is permitted only before a complete Friends graph exists.
        if (uid != viewerUid && uid !in friendUids &&
            (!allowNativeAccepted || (nativeFriendStatus?.get(author) as? Enum<*>)?.name != "Accepted"))
            return@runCatching null
        val location = point.get(model) ?: return@runCatching null
        PostLocation.create(latitude.getDouble(location), longitude.getDouble(location), approximate = false)
    }.getOrNull()

    private companion object {
        val DENIED_NATIVE_STATUSES = setOf("Canceled", "Pending", "Rejected", "Sent", "Blacklisted")
    }
}

/** The original PostRemoteModel carries a LocationRemoteModel alongside its media URLs.
 *  The permission callback runs before either coordinate field is read.
 */
class RemotePostLocationSymbols internal constructor(
    private val remoteClass: Class<*>,
    private val postId: Field,
    private val location: Field,
    private val latitude: Field,
    private val longitude: Field,
) {
    /** Presence-only diagnostic; does not read or log any coordinate. */
    fun hasLocationFieldValue(model: Any): Boolean = runCatching {
        remoteClass.isInstance(model) && location.get(model) != null
    }.getOrDefault(false)

    fun snapshot(model: Any, canLocate: (String) -> Boolean): Pair<String, PostLocation>? = runCatching {
        if (!remoteClass.isInstance(model)) return@runCatching null
        val id = (postId.get(model) as? String)?.takeIf { it.isNotBlank() && it.length <= 512 } ?: return@runCatching null
        if (!canLocate(id)) return@runCatching null
        val value = location.get(model) ?: return@runCatching null
        val lat = (latitude.get(value) as? Number)?.toDouble() ?: return@runCatching null
        val lon = (longitude.get(value) as? Number)?.toDouble() ?: return@runCatching null
        id to (PostLocation.create(lat, lon, approximate = false)
            ?: return@runCatching null)
    }.getOrNull()
}

/** The host has already resolved the same friendship flag that its full map will use. */
class MapPlaceholderLocationSymbols internal constructor(
    val constructors: List<Constructor<*>>,
    private val postId: Field,
    private val isFriend: Field,
    private val latitude: Field,
    private val longitude: Field,
    /** Host use case `(postId, Continuation)` that fetches a post and builds the MapPlaceholder. */
    val fetchMethod: Method? = null,
    /** DI factory `invoke(scope, params)` whose first argument is the host's DI scope. */
    val factoryMethod: Method? = null,
    /** Kotlin coroutine bridge class (e.g. xha/lia) used to invoke ContinuationImpl-typed use cases. */
    val coroutineBridgeClass: Class<*>? = null,
) {
    fun isMapPlaceholder(model: Any?): Boolean = model != null && postId.declaringClass.isInstance(model)

    fun snapshot(model: Any, canLocatePost: (String) -> Boolean): Pair<String, PostLocation>? = runCatching {
        if (!postId.declaringClass.isInstance(model) || !isFriend.getBoolean(model)) return@runCatching null
        val id = (postId.get(model) as? String)?.takeIf(String::isNotBlank) ?: return@runCatching null
        if (!canLocatePost(id)) return@runCatching null
        val location = PostLocation.create(latitude.getDouble(model), longitude.getDouble(model), approximate = false)
            ?: return@runCatching null
        id to location
    }.getOrNull()
}

/** Resolves feed-media capture and local-only blur presentation hooks from semantic anchors. */
object FeedMediaSymbolResolver {
    private const val DECODER_TYPE = "kotlinx.serialization.encoding.Decoder"
    private const val COMPOSER_TYPE = "androidx.compose.runtime.Composer"
    private const val MODIFIER_TYPE = "androidx.compose.ui.Modifier"

    internal fun isBlurredMediaParameters(parameters: List<String>, dualMedia: String): Boolean =
        parameters.size in 18..19 && parameters[0] == MODIFIER_TYPE && parameters[1] == dualMedia &&
            parameters[2] == "boolean" && parameters[parameters.size - 2] == COMPOSER_TYPE && parameters.last() == "int" &&
            (parameters.size == 18 || parameters[16] == String::class.java.name)

    fun resolve(
        bridge: DexKitBridge,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): FeedMediaSymbols {
        val postClassData = findUniqueSemanticClass(
            bridge,
            "PostRemoteModel",
            listOf("PostRemoteModel(id=", ", primary=", ", secondary=", ", btsMedia="),
            logger,
            diagnostics,
        ) ?: KnownMappings.find(RuntimeKnowledge.versionName, RuntimeKnowledge.versionCode)?.let {
            // 3.98.0 strips the DTO's toString; its serializer and member contracts still validate below.
            runCatching { bridge.getClassData(it.type(HostClass.FeedPostRemoteModel, classLoader)) }.getOrNull()
        }
        val postClass = loadClass(postClassData, classLoader, "PostRemoteModel", logger, diagnostics)
        val fields = postClass?.let { resolvePostFields(it, logger, diagnostics) }
        val mediaClass = fields?.primary?.type
        val mediaFields = mediaClass?.let { resolveMediaFields(bridge, it, classLoader, logger, diagnostics) }
        val remoteLocation = if (postClass != null && fields != null) resolveRemotePostLocation(bridge, postClass, fields.id, logger, diagnostics) else null
        val deserializer = if (postClass != null) {
            resolvePostDeserializer(bridge, postClass, classLoader, logger, diagnostics)
        } else {
            null
        }

        val blur = resolveBlurRenderMethods(bridge, classLoader, logger, diagnostics)
        val postDataData = findUniqueSemanticClass(
            bridge,
            "PostDataUiModel",
            listOf("PostDataUiModel(postId=", ", momentId=", ", ownerUid="),
            logger,
            diagnostics,
        )
        val postDataClass = loadClass(postDataData, classLoader, "PostDataUiModel", logger, diagnostics)
        val postDataIdField = if (postDataData != null && postDataClass != null) {
            resolveFirstReadStringField(postDataData, postDataClass, classLoader, logger, diagnostics)
        } else {
            null
        }
        val postDataOwnerUidField = if (postDataData != null && postDataClass != null) {
            resolveThirdReadStringField(postDataData, postDataClass, classLoader, diagnostics)
        } else null
        val postDataIsMineField = if (postDataData != null && postDataClass != null) {
            resolveThirdReadBooleanField(postDataData, postDataClass, classLoader, logger, diagnostics)
        } else {
            null
        }
        val viewStatePostDataField = blur.viewStateClass?.let { viewStateClass ->
            uniqueFieldOfType(viewStateClass, postDataClass, "PostFeedListViewState.postData", logger, diagnostics)
        }
        val viewStateDualMediaField = blur.viewStateClass?.let { viewStateClass ->
            uniqueFieldOfType(viewStateClass, blur.dualMediaClass, "PostFeedListViewState.dualMedia", logger, diagnostics)
        }
        val viewStateSponsoredStateField = blur.viewStateClass?.let { viewStateClass ->
            resolveRealSponsoredStateField(bridge, viewStateClass, classLoader, logger, diagnostics)
        }
        val dualMediaFields = if (blur.dualMediaClass != null) {
            resolveDualMediaFields(bridge, blur.dualMediaClass, classLoader, logger, diagnostics)
        } else {
            null to null
        }
        val hostMapLocation = resolveMapPlaceholderLocation(bridge, classLoader, logger, diagnostics)
        val result = FeedMediaSymbols(
            postModelClass = postClass,
            postDeserializerMethod = deserializer,
            postIdField = fields?.id,
            postTakenAtField = fields?.takenAt,
            postCaptionField = fields?.caption,
            postPrimaryField = fields?.primary,
            postPrimaryMediaField = fields?.primaryMedia,
            postSecondaryField = fields?.secondary,
            postSecondaryMediaField = fields?.secondaryMedia,
            postBtsMediaField = fields?.btsMedia,
            mediaUrlField = mediaFields?.url,
            mediaWidthField = mediaFields?.width,
            mediaHeightField = mediaFields?.height,
            mediaTypeField = mediaFields?.type,
            postFeedCardComposableMethod = blur.feedCardMethod,
            postDataIdField = postDataIdField,
            postDataIsMineField = postDataIsMineField,
            viewStatePostDataField = viewStatePostDataField,
            viewStateDualMediaField = viewStateDualMediaField,
            viewStateRealSponsoredPostUiStateField = viewStateSponsoredStateField,
            dualMediaPrimaryField = dualMediaFields.first,
            dualMediaSecondaryField = dualMediaFields.second,
            blurredMediaRenderMethod = blur.blurredMediaMethod,
            blurredOverlayComposableMethod = blur.blurredOverlayMethod,
            corePostLocationSymbols = resolveCorePostLocation(bridge, classLoader, logger, diagnostics),
            mapPlaceholderLocationSymbols = hostMapLocation,
            friendGraphSymbols = FriendGraphSymbols.resolve(bridge, classLoader),
            remotePostLocationSymbols = remoteLocation,
            postDataOwnerUidField = postDataOwnerUidField,
        )
        emit(
            logger,
            "[SymbolResolver] Feed media capture=${if (result.canCaptureFeedMedia) "ready" else "disabled"}; visible-model capture=${if (result.canCaptureVisibleFeedMedia) "ready" else "disabled"}; local unblur=${if (result.canUnblurLocally) "ready" else "disabled"}",
        )
        return result
    }

    private fun resolveRemotePostLocation(
        bridge: DexKitBridge,
        remote: Class<*>, id: Field, logger: Consumer<String>, diagnostics: MutableList<String>,
    ): RemotePostLocationSymbols? = try {
        val location = declaredField(remote, "location")
        require(!Modifier.isStatic(location.modifiers))
        val verified = bridge.getClassData(location.type)?.findMethod(FindMethod.create().matcher(
            MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
        ))?.any { method ->
            method.usingStrings.contains(", longitude=") && method.usingStrings.any {
                it == "LocationRemoteModel(latitude=" || it == "LocationMemoryV2ApiModel(latitude="
            }
        } == true
        require(verified) { "Unverified LocationRemoteModel" }
        val lat = declaredField(location.type, "latitude")
        val lon = declaredField(location.type, "longitude")
        require(lat.type in setOf(Double::class.javaPrimitiveType, Double::class.javaObjectType) && lat.type == lon.type)
        require(!Modifier.isStatic(lat.modifiers) && !Modifier.isStatic(lon.modifiers))
        emit(logger, "[SymbolResolver] PostRemoteModel.location available alongside image URLs")
        RemotePostLocationSymbols(remote, id, location, lat, lon)
    } catch (failure: Throwable) {
        diagnostics += "PostRemoteModel.location resolution failed: ${failure.javaClass.simpleName}"
        null
    }

    private fun resolveCorePostLocation(
        bridge: DexKitBridge,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): CorePostLocationSymbols? = try {
        fun semantic(label: String, vararg anchors: String): Class<*>? = loadClass(
            findUniqueSemanticClass(bridge, label, anchors.toList(), logger, diagnostics),
            classLoader, label, logger, diagnostics)
        val core = semantic("CorePost location", "CorePost(id=", ", owner=", ", location=")
        if (core == null) null else {
            val modelData = requireNotNull(bridge.getClassData(core))
            val rendered = modelData.findMethod(FindMethod.create().matcher(
                MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
            )).single { it.usingStrings.containsAll(listOf("CorePost(id=", ", owner=", ", location=")) }
            // Verify the first toString String-field read corresponds to CorePost(id=.
            // Do not depend on R8's obfuscated field name, or parse a data-bearing string.
            val id = requireNotNull(rendered.usingFields.firstOrNull { usage ->
                usage.usingType.isRead() && usage.field.declaredClassName == core.name &&
                    !Modifier.isStatic(usage.field.modifiers) && usage.field.typeName == String::class.java.name
            }?.field?.getFieldInstance(classLoader)) { "CorePost.id is unproven" }
                .apply { isAccessible = true }
            require(id.declaringClass == core && id.type == String::class.java)
            // Several unrelated host types stringify as Location(longitude=...). Resolve
            // through CorePost's actual field types, then validate each selected type's semantics.
            fun member(label: String, shapes: Map<String, Class<*>>, anchors: List<String>): Field {
                val candidates = core.declaredFields.filter { field ->
                    !Modifier.isStatic(field.modifiers) && shapes.all { (name, type) ->
                        declaredFieldOrNull(field.type, name)?.type == type
                    } && runCatching {
                        bridge.getClassData(field.type)?.findMethod(FindMethod.create().matcher(
                            MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
                        ))?.any { it.usingStrings.containsAll(anchors) } == true
                    }.getOrDefault(false)
                }
                require(candidates.size == 1) { "$label candidateCount=${candidates.size}" }
                return candidates.single().apply { isAccessible = true }
            }
            val ownerField = member("CorePost.owner", mapOf("uid" to String::class.java),
                listOf("BasicUser(uid=", ", userName=", ", status=", ", friendshipDate="))
            val pointField = member("CorePost.location", mapOf("latitude" to Double::class.javaPrimitiveType!!,
                "longitude" to Double::class.javaPrimitiveType!!), listOf("Location(longitude=", ", latitude="))
            val uid = declaredField(ownerField.type, "uid")
            val latitude = declaredField(pointField.type, "latitude")
            val longitude = declaredField(pointField.type, "longitude")
            require(uid.type == String::class.java)
            require(latitude.type == Double::class.javaPrimitiveType && longitude.type == Double::class.javaPrimitiveType)
            require(!Modifier.isStatic(uid.modifiers) && !Modifier.isStatic(latitude.modifiers) && !Modifier.isStatic(longitude.modifiers))
            // Only the audited BasicUser status enum can grant pre-query access.
            val nativeStatus = declaredFieldOrNull(ownerField.type, "status")?.takeIf { field ->
                !Modifier.isStatic(field.modifiers) && field.type.isEnum &&
                    field.type.enumConstants?.filterIsInstance<Enum<*>>()?.map { it.name }?.toSet() ==
                    setOf("Accepted", "Canceled", "Pending", "Rejected", "Sent", "Blacklisted", "Unknown")
            }
            CorePostLocationSymbols(core, ownerField, uid, pointField, latitude, longitude, id, nativeStatus)
        }
    } catch (failure: Throwable) {
        diagnostics += "CorePost location resolution failed: ${failure.javaClass.simpleName}"
        null
    }

    private fun resolveMapPlaceholderLocation(
        bridge: DexKitBridge,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): MapPlaceholderLocationSymbols? = try {
        val data = findUniqueSemanticClass(bridge, "MapPlaceholder location",
            listOf("MapPlaceholder(primaryUrl=", ", isFriend=", ", postId=", ", latitude=", ", longitude="), logger, diagnostics)
        val owner = loadClass(data, classLoader, "MapPlaceholder location", logger, diagnostics)
        if (owner == null) null else {
            val id = declaredField(owner, "postId")
            val friend = declaredField(owner, "isFriend")
            val latitude = declaredField(owner, "latitude")
            val longitude = declaredField(owner, "longitude")
            require(id.type == String::class.java && friend.type == Boolean::class.javaPrimitiveType)
            require(latitude.type == Double::class.javaPrimitiveType && longitude.type == Double::class.javaPrimitiveType)
            require(listOf(id, friend, latitude, longitude).none { Modifier.isStatic(it.modifiers) })
            val constructors = owner.declaredConstructors.map { it.apply { isAccessible = true } }
            require(constructors.isNotEmpty())
            val fetch = runCatching { resolveMapFetch(bridge, data!!, owner, classLoader, logger) }
                .onFailure { diagnostics += "MapPlaceholder fetch resolution failed: ${it.javaClass.simpleName}" }
                .getOrNull()
            emit(logger, "[SymbolResolver] MapPlaceholder prefetch use case " +
                if (fetch?.first != null) "resolved (factory=${fetch.second != null})" else "unavailable")
            MapPlaceholderLocationSymbols(constructors, id, friend, latitude, longitude,
                fetch?.first, fetch?.second, fetch?.third)
        }
    } catch (failure: Throwable) {
        diagnostics += "MapPlaceholder location resolution failed: ${failure.javaClass.simpleName}"
        null
    }

    /**
     * Resolves the host's map use case (the caller of the MapPlaceholder constructor)
     * and its coroutine bridge so the module can invoke it in the background.
     */
    private fun resolveMapFetch(
        bridge: DexKitBridge,
        data: org.luckypray.dexkit.result.ClassData,
        placeholder: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
    ): Triple<Method, Method?, Class<*>?>? {
        fun callersOf(classData: org.luckypray.dexkit.result.ClassData) = classData.methods
            .filter { it.isConstructor }.flatMap { it.callers }.distinctBy { it.descriptor }
        val useCases = callersOf(data).filter { !it.isConstructor && !it.isStaticInitializer }.mapNotNull { caller ->
            val method = runCatching { caller.getMethodInstance(classLoader) }.getOrNull() ?: return@mapNotNull null
            val parameters = method.parameterTypes
            if (Modifier.isStatic(method.modifiers) || method.returnType != Any::class.java || parameters.size != 2 ||
                parameters[0] != String::class.java || method.declaringClass == placeholder) null else caller to method
        }
        emit(logger, "[SymbolResolver] MapPlaceholder use-case candidates=${useCases.size}")
        val (useCaseData, useCase) = useCases.singleOrNull() ?: return null
        useCase.isAccessible = true
        // Factory: unique caller of the use-case constructor with the standard (scope, params) shape.
        val factory = runCatching {
            callersOf(requireNotNull(bridge.getClassData(useCase.declaringClass)))
                .mapNotNull { runCatching { it.getMethodInstance(classLoader) }.getOrNull() }
                .filter { method ->
                    !Modifier.isStatic(method.modifiers) && method.returnType == Any::class.java &&
                        method.parameterTypes.contentEquals(arrayOf(Any::class.java, Any::class.java))
                }.distinctBy { it.declaringClass }.also { emit(logger, "[SymbolResolver] MapPlaceholder DI factory candidates=${it.size}") }
                .singleOrNull()?.apply { isAccessible = true }
        }.getOrNull()
        val continuationParam = useCase.parameterTypes[1]
        val bridgeClass = if (continuationParam.isInterface) null else runCatching {
            bridge.findClass(FindClass.create().matcher(
                ClassMatcher.create().superClass(continuationParam.name)
                    .usingStrings("This coroutine had already completed")
            )).mapNotNull { runCatching { it.getInstance(classLoader) }.getOrNull() }
                .firstOrNull { cls ->
                    cls.declaredConstructors.any { it.parameterCount in 3..4 } &&
                        cls.declaredFields.any { !Modifier.isStatic(it.modifiers) && it.type == Integer.TYPE }
                }
        }.getOrNull()
        emit(logger, "[SymbolResolver] MapPlaceholder coroutine bridge=${bridgeClass?.name ?: "none"}")
        return Triple(useCase, factory, bridgeClass)
    }

    private data class PostFields(
        val id: Field,
        val takenAt: Field?,
        val caption: Field?,
        val primary: Field,
        val primaryMedia: Field?,
        val secondary: Field,
        val secondaryMedia: Field?,
        val btsMedia: Field?,
    )

    private data class MediaFields(val url: Field, val width: Field?, val height: Field?, val type: Field?)

    private data class BlurResolution(
        val viewStateClass: Class<*>?,
        val dualMediaClass: Class<*>?,
        val feedCardMethod: Method?,
        val blurredMediaMethod: Method?,
        val blurredOverlayMethod: Method?,
    )

    private fun resolvePostFields(
        postClass: Class<*>,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): PostFields? {
        return try {
            val id = declaredField(postClass, "id")
            val takenAt = declaredFieldOrNull(postClass, "takenAt")
            val caption = declaredFieldOrNull(postClass, "caption")
            val primary = declaredField(postClass, "primary")
            val primaryMedia = declaredFieldOrNull(postClass, "primaryMedia")
            val secondary = declaredField(postClass, "secondary")
            val secondaryMedia = declaredFieldOrNull(postClass, "secondaryMedia")
            val btsMedia = declaredFieldOrNull(postClass, "btsMedia")
            require(id.type == String::class.java) { "PostRemoteModel.id is not a String" }
            require(primary.type == secondary.type) { "PostRemoteModel primary/secondary media types differ" }
            listOfNotNull(primaryMedia, secondaryMedia, btsMedia).forEach { field ->
                require(field.type == primary.type) { "PostRemoteModel.${field.name} media type mismatch" }
            }
            emit(logger, "[SymbolResolver] PostRemoteModel semantic fields resolved: id/takenAt/caption/primary/secondary/btsMedia")
            PostFields(id, takenAt, caption, primary, primaryMedia, secondary, secondaryMedia, btsMedia)
        } catch (failure: Throwable) {
            diagnostics += "PostRemoteModel field resolution failed: ${failure.javaClass.simpleName}"
            emit(logger, "[SymbolResolver] Failed to resolve PostRemoteModel media fields: ${failure.javaClass.simpleName}")
            null
        }
    }

    private fun resolveMediaFields(
        bridge: DexKitBridge,
        mediaClass: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): MediaFields? {
        val classData = try {
            bridge.getClassData(mediaClass)
        } catch (_: Throwable) {
            null
        }
        if (classData == null) return null
        val validToString = try {
            classData.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
                ),
            ).any { method ->
                method.usingStrings.containsAll(listOf("MediaRemoteModel(url=", ", width=", ", height="))
            }
        } catch (_: Throwable) {
            false
        }
        val knownMedia = runCatching {
            KnownMappings.find(RuntimeKnowledge.versionName, RuntimeKnowledge.versionCode)
                ?.type(HostClass.FeedPostRemoteModel, classLoader)
                ?.getDeclaredField("primary")?.type == mediaClass
        }.getOrDefault(false)
        // Some host DTOs retain their serialized fields but strip toString entirely.
        if (!validToString && !knownMedia) {
            emit(logger, "[SymbolResolver] Failed to validate PostRemoteModel media type: ${mediaClass.name}")
            return null
        }
        return try {
            val fields = MediaFields(
                url = declaredField(mediaClass, "url"),
                width = declaredFieldOrNull(mediaClass, "width"),
                height = declaredFieldOrNull(mediaClass, "height"),
                type = declaredFieldOrNull(mediaClass, "mediaType"),
            )
            require(fields.url.type == String::class.java) { "MediaRemoteModel.url is not a String" }
            emit(logger, "[SymbolResolver] MediaRemoteModel fields resolved for ${mediaClass.name}")
            fields
        } catch (failure: Throwable) {
            diagnostics += "MediaRemoteModel field resolution failed: ${failure.javaClass.simpleName}"
            emit(logger, "[SymbolResolver] Failed to resolve MediaRemoteModel fields: ${failure.javaClass.simpleName}")
            null
        }
    }

    private fun resolvePostDeserializer(
        bridge: DexKitBridge,
        postClass: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Method? {
        val candidates = try {
            bridge.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create()
                        .name("deserialize")
                        .returnType(Any::class.java)
                        .paramCount(1),
                ),
            ).filter { method ->
                method.paramTypeNames.singleOrNull() == DECODER_TYPE &&
                    method.invokes.any { invoke -> invoke.isConstructor && invoke.declaredClassName == postClass.name }
            }.distinctBy { it.descriptor }
        } catch (failure: Throwable) {
            diagnostics += "PostRemoteModel deserializer query failed: ${failure.javaClass.simpleName}"
            emptyList()
        }
        if (candidates.size != 1) {
            val detail = "PostRemoteModel deserializer candidateCount=${candidates.size} candidates=${candidates.map { it.descriptor }}"
            diagnostics += detail
            emit(logger, "[SymbolResolver] $detail")
            return null
        }
        return try {
            candidates.single().getMethodInstance(classLoader).apply {
                isAccessible = true
                emit(logger, "[SymbolResolver] PostRemoteModel deserializer resolved: ${declaringClass.name}.$name confidence=high strategy=DexKit(Decoder + constructs semantic PostRemoteModel)")
            }
        } catch (failure: Throwable) {
            diagnostics += "PostRemoteModel deserializer load failed: ${failure.javaClass.simpleName}"
            null
        }
    }

    private fun resolveBlurRenderMethods(
        bridge: DexKitBridge,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): BlurResolution {
        val viewStateData = findUniqueSemanticClass(
            bridge,
            "PostFeedListViewState",
            listOf("PostFeedListViewState(postData=", ", state=", ", sponsoredUiModel="),
            logger,
            diagnostics,
        )
        val viewStateClass = loadClass(viewStateData, classLoader, "PostFeedListViewState", logger, diagnostics)
            ?: return BlurResolution(null, null, null, null, null)
        val dualMediaData = findUniqueSemanticClass(
            bridge,
            "DualViewData",
            listOf("DualViewData(primary=", ", secondary=", ", type="),
            logger,
            diagnostics,
        )
        val dualMediaClass = loadClass(dualMediaData, classLoader, "DualViewData", logger, diagnostics)
            ?: return BlurResolution(viewStateClass, null, null, null, null)
        val blurViewData = findUniqueSemanticClass(
            bridge,
            "BlurViewState",
            listOf("BlurViewState(title=", ", message=", ", actionButtonText="),
            logger,
            diagnostics,
        )
        val blurViewClass = loadClass(blurViewData, classLoader, "BlurViewState", logger, diagnostics)
            ?: return BlurResolution(viewStateClass, dualMediaClass, null, null, null)

        val renderers = try {
            bridge.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create().returnType("void").paramCount(14),
                ),
            ).filter { method ->
                val params = method.paramTypeNames
                params[0] == MODIFIER_TYPE && params[1] == viewStateClass.name &&
                    params[11] == COMPOSER_TYPE && params[12] == "int" && params[13] == "int" &&
                    method.invokes.any { invoke ->
                        val childParams = invoke.paramTypeNames
                        !invoke.isConstructor && invoke.returnTypeName == "void" &&
                            isBlurredMediaParameters(childParams, dualMediaClass.name)
                    } && method.invokes.any { invoke ->
                        val childParams = invoke.paramTypeNames
                        !invoke.isConstructor && invoke.returnTypeName == "void" && childParams.size == 5 &&
                            childParams[0] == MODIFIER_TYPE && childParams[1] == blurViewClass.name &&
                            childParams[3] == COMPOSER_TYPE && childParams[4] == "int"
                    }
            }.distinctBy { it.descriptor }
        } catch (failure: Throwable) {
            diagnostics += "blurred feed renderer query failed: ${failure.javaClass.simpleName}"
            emptyList()
        }
        if (renderers.size != 1) {
            val detail = "blurred feed renderer candidateCount=${renderers.size} candidates=${renderers.map { it.descriptor }}"
            diagnostics += detail
            emit(logger, "[SymbolResolver] $detail")
            return BlurResolution(viewStateClass, dualMediaClass, null, null, null)
        }

        val renderer = renderers.single()
        val invokedMethods = renderer.invokes.filter { !it.isConstructor }
        val mediaCandidates = invokedMethods.filter { invoke ->
            val params = invoke.paramTypeNames
            invoke.returnTypeName == "void" && isBlurredMediaParameters(params, dualMediaClass.name)
        }.distinctBy { it.descriptor }
        val overlayCandidates = invokedMethods.filter { invoke ->
            val params = invoke.paramTypeNames
            invoke.returnTypeName == "void" && params.size == 5 &&
                params[0] == MODIFIER_TYPE && params[1] == blurViewClass.name &&
                params[3] == COMPOSER_TYPE && params[4] == "int"
        }.distinctBy { it.descriptor }
        if (mediaCandidates.size != 1 || overlayCandidates.size != 1) {
            emit(logger, "[SymbolResolver] Failed to resolve local unblur methods: media=${mediaCandidates.size}, overlay=${overlayCandidates.size}")
            diagnostics += "local unblur methods ambiguous: media=${mediaCandidates.size}, overlay=${overlayCandidates.size}"
            return BlurResolution(viewStateClass, dualMediaClass, null, null, null)
        }
        return try {
            val feedCardMethod = renderer.getMethodInstance(classLoader).apply { isAccessible = true }
            val mediaMethod = mediaCandidates.single().getMethodInstance(classLoader).apply { isAccessible = true }
            val overlayMethod = overlayCandidates.single().getMethodInstance(classLoader).apply { isAccessible = true }
            emit(logger, "[SymbolResolver] Feed post card and local unblur methods resolved through PostFeedListViewState composition: card=${feedCardMethod.declaringClass.name}.${feedCardMethod.name}, media=${mediaMethod.declaringClass.name}.${mediaMethod.name}, overlay=${overlayMethod.declaringClass.name}.${overlayMethod.name}")
            BlurResolution(viewStateClass, dualMediaClass, feedCardMethod, mediaMethod, overlayMethod)
        } catch (failure: Throwable) {
            diagnostics += "local unblur method load failed: ${failure.javaClass.simpleName}"
            emit(logger, "[SymbolResolver] Failed to load local unblur methods: ${failure.javaClass.simpleName}")
            BlurResolution(viewStateClass, dualMediaClass, null, null, null)
        }
    }

    private fun findUniqueSemanticClass(
        bridge: DexKitBridge,
        symbol: String,
        anchors: List<String>,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): org.luckypray.dexkit.result.ClassData? {
        val candidates = try {
            val matcher = MethodMatcher.create()
                .name("toString")
                .returnType(String::class.java)
                .paramCount(0)
                .usingStrings(*anchors.toTypedArray())
            bridge.findClass(
                FindClass.create().matcher(
                    ClassMatcher.create().methods(MethodsMatcher.create().add(matcher)),
                ),
            ).filter { data ->
                data.findMethod(FindMethod.create().matcher(matcher)).any { method ->
                    method.usingStrings.containsAll(anchors)
                }
            }.distinctBy { it.descriptor }
        } catch (failure: Throwable) {
            diagnostics += "$symbol query failed: ${failure.javaClass.simpleName}"
            emptyList()
        }
        if (candidates.size != 1) {
            val detail = "$symbol candidateCount=${candidates.size} candidates=${candidates.map { it.name }}"
            diagnostics += detail
            emit(logger, "[SymbolResolver] $detail")
            return null
        }
        emit(logger, "[SymbolResolver] $symbol resolved by semantic toString anchors: ${candidates.single().name}")
        return candidates.single()
    }

    private fun loadClass(
        classData: org.luckypray.dexkit.result.ClassData?,
        classLoader: ClassLoader,
        symbol: String,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Class<*>? = try {
        classData?.getInstance(classLoader)
    } catch (failure: Throwable) {
        diagnostics += "$symbol class load failed: ${failure.javaClass.simpleName}"
        emit(logger, "[SymbolResolver] Failed to load $symbol: ${failure.javaClass.simpleName}")
        null
    }

    private fun resolveFirstReadStringField(
        classData: org.luckypray.dexkit.result.ClassData,
        owner: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Field? {
        val toStringData = try {
            classData.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
                ),
            ).singleOrNull()
        } catch (_: Throwable) {
            null
        } ?: return null
        val firstStringField = toStringData.usingFields.firstOrNull { usage ->
            usage.usingType.isRead() && usage.field.declaredClassName == owner.name &&
                !Modifier.isStatic(usage.field.modifiers) && usage.field.typeName == String::class.java.name
        }?.field ?: return null
        return try {
            firstStringField.getFieldInstance(classLoader).apply {
                isAccessible = true
                emit(logger, "[SymbolResolver] PostDataUiModel.postId resolved from the first toString field read")
            }
        } catch (failure: Throwable) {
            diagnostics += "PostDataUiModel.postId field load failed: ${failure.javaClass.simpleName}"
            null
        }
    }

    private fun resolveThirdReadStringField(
        classData: org.luckypray.dexkit.result.ClassData,
        owner: Class<*>, loader: ClassLoader, diagnostics: MutableList<String>,
    ): Field? = try {
        val reader = classData.findMethod(FindMethod.create().matcher(
            MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
        )).single()
        val fields = reader.usingFields.filter { it.usingType.isRead() &&
            it.field.declaredClassName == owner.name && !Modifier.isStatic(it.field.modifiers) &&
            it.field.typeName == String::class.java.name }
        require(fields.size >= 3)
        fields[2].field.getFieldInstance(loader).apply { require(type == String::class.java); isAccessible = true }
    } catch (failure: Throwable) {
        diagnostics += "PostDataUiModel.ownerUid resolution failed: ${failure.javaClass.simpleName}"
        null
    }

    private fun resolveThirdReadBooleanField(
        classData: org.luckypray.dexkit.result.ClassData,
        owner: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Field? {
        val toStringData = try {
            classData.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
                ),
            ).singleOrNull()
        } catch (_: Throwable) {
            null
        } ?: return null
        val booleanFields = toStringData.usingFields.filter { usage ->
            usage.usingType.isRead() && usage.field.declaredClassName == owner.name &&
                !Modifier.isStatic(usage.field.modifiers) && usage.field.typeName == "boolean"
        }
        val fieldData = booleanFields.getOrNull(2)?.field ?: run {
            diagnostics += "PostDataUiModel isMyPost field unresolved: booleanToStringReads=${booleanFields.size}"
            emit(logger, "[SymbolResolver] PostDataUiModel isMyPost field unresolved: booleanToStringReads=${booleanFields.size}")
            return null
        }
        return try {
            fieldData.getFieldInstance(classLoader).apply {
                isAccessible = true
                emit(logger, "[SymbolResolver] PostDataUiModel.isMyPost resolved from ordered boolean toString reads")
            }
        } catch (failure: Throwable) {
            diagnostics += "PostDataUiModel isMyPost field load failed: ${failure.javaClass.simpleName}"
            null
        }
    }

    private fun resolveRealSponsoredStateField(
        bridge: DexKitBridge,
        owner: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Field? {
        return try {
            val classData = bridge.getClassData(owner) ?: return null
            val toStringData = classData.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create()
                        .name("toString")
                        .returnType(String::class.java)
                        .paramCount(0),
                ),
            ).singleOrNull { method ->
                method.usingStrings.any { it.contains("realSponsoredPostUiState=") }
            } ?: return null
            val fields = toStringData.usingFields.filter { usage ->
                usage.usingType.isRead() && usage.field.declaredClassName == owner.name &&
                    !Modifier.isStatic(usage.field.modifiers) && !usage.field.typeName.let { name ->
                        name == "boolean" || name == "int" || name == "long" || name == "float" || name == "double"
                    }
            }
            val fieldData = fields.lastOrNull()?.field ?: return null
            fieldData.getFieldInstance(classLoader).apply {
                isAccessible = true
                emit(logger, "[SymbolResolver] PostFeedListViewState.realSponsoredPostUiState resolved from its ordered toString fields")
            }
        } catch (failure: Throwable) {
            diagnostics += "realSponsoredPostUiState field resolution failed: ${failure.javaClass.simpleName}"
            emit(logger, "[SymbolResolver] realSponsoredPostUiState field resolution failed: ${failure.javaClass.simpleName}")
            null
        }
    }

    private fun uniqueFieldOfType(
        owner: Class<*>,
        fieldType: Class<*>?,
        symbol: String,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Field? {
        if (fieldType == null) return null
        val fields = owner.declaredFields.filter { field ->
            !Modifier.isStatic(field.modifiers) && field.type == fieldType
        }
        if (fields.size != 1) {
            val detail = "$symbol field candidateCount=${fields.size} owner=${owner.name} type=${fieldType.name}"
            diagnostics += detail
            emit(logger, "[SymbolResolver] $detail")
            return null
        }
        return fields.single().apply {
            isAccessible = true
            emit(logger, "[SymbolResolver] $symbol field resolved: ${owner.name}.$name confidence=high strategy=unique semantic model field type")
        }
    }

    private fun resolveDualMediaFields(
        bridge: DexKitBridge,
        dualMediaClass: Class<*>,
        classLoader: ClassLoader,
        logger: Consumer<String>,
        diagnostics: MutableList<String>,
    ): Pair<Field?, Field?> {
        val classData = try {
            bridge.getClassData(dualMediaClass)
        } catch (_: Throwable) {
            null
        } ?: return null to null
        val toStringData = try {
            classData.findMethod(
                FindMethod.create().matcher(
                    MethodMatcher.create().name("toString").returnType(String::class.java).paramCount(0),
                ),
            ).singleOrNull()
        } catch (_: Throwable) {
            null
        } ?: return null to null
        val orderedMediaFields = toStringData.usingFields
            .filter { usage ->
                usage.usingType.isRead() && usage.field.declaredClassName == dualMediaClass.name &&
                    !Modifier.isStatic(usage.field.modifiers)
            }
            .map { usage -> usage.field }
            .distinctBy { it.descriptor }
            .take(2)
        if (orderedMediaFields.size != 2) {
            val detail = "DualViewData primary/secondary fields candidateCount=${orderedMediaFields.size}"
            diagnostics += detail
            emit(logger, "[SymbolResolver] $detail")
            return null to null
        }
        return try {
            val primary = orderedMediaFields[0].getFieldInstance(classLoader).apply { isAccessible = true }
            val secondary = orderedMediaFields[1].getFieldInstance(classLoader).apply { isAccessible = true }
            if (primary.type != secondary.type) error("DualViewData media field types differ")
            emit(logger, "[SymbolResolver] DualViewData primary/secondary fields resolved from toString read order")
            primary to secondary
        } catch (failure: Throwable) {
            diagnostics += "DualViewData media fields load failed: ${failure.javaClass.simpleName}"
            emit(logger, "[SymbolResolver] Failed to resolve DualViewData media fields: ${failure.javaClass.simpleName}")
            null to null
        }
    }

    private fun declaredField(owner: Class<*>, name: String): Field =
        owner.getDeclaredField(name).apply { isAccessible = true }

    private fun declaredFieldOrNull(owner: Class<*>, name: String): Field? =
        runCatching { declaredField(owner, name) }.getOrNull()

    private fun emit(logger: Consumer<String>, message: String) {
        runCatching { logger.accept(message) }
    }
}
