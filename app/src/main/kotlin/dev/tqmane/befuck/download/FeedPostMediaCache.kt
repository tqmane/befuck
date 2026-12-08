package dev.tqmane.befuck.download

import dev.tqmane.befuck.symbols.KnownMappings
import dev.tqmane.befuck.symbols.HostClass
import dev.tqmane.befuck.archive.ArchiveRepository
import dev.tqmane.befuck.archive.ArchiveAccounts
import dev.tqmane.befuck.runtime.RuntimeKnowledge
import android.util.LruCache
import android.content.Context
import org.json.JSONObject
import dev.tqmane.befuck.symbols.FeedMediaSymbols
import dev.tqmane.befuck.symbols.CorePostLocationSymbols
import dev.tqmane.befuck.symbols.MapPlaceholderLocationSymbols
import dev.tqmane.befuck.symbols.RemotePostLocationSymbols
import java.lang.reflect.Modifier
import java.net.URI
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicBoolean

data class FeedMediaItem(
    val url: String,
    val mimeType: String?,
    val width: Int?,
    val height: Int?,
) {
    val isVideo: Boolean
        get() = mimeType?.contains("video", ignoreCase = true) == true ||
            runCatching { URI(url).path.orEmpty().lowercase().endsWith(".mp4") }.getOrDefault(false)
}

data class FeedPostMedia(
    val postId: String,
    val takenAt: String?,
    val caption: String?,
    val primary: FeedMediaItem?,
    val secondary: FeedMediaItem?,
    val isOwnPost: Boolean? = null,
    internal val capturedAtMillis: Long,
    val username: String? = null,
    val postedAt: String? = null,
    val bts: FeedMediaItem? = null,
    val ownerUid: String? = null,
    val momentId: String? = null,
    val isMain: Boolean? = null,
    val location: PostLocation? = null,
)

/** Bounded, process-local index of posts BeReal has already deserialized for the feed. */
object FeedPostMediaCache {
    private val cache = LruCache<String, FeedPostMedia>(200)
    private var cacheEpoch = -1L
    private val currentUsernames = java.util.concurrent.ConcurrentHashMap<String, String>()
    private var verifiedFriendUids: Set<String> = emptySet()
    private val friendQuerySequence = AtomicLong()
    private val loggedRemoteWithLocation = AtomicBoolean(false)
    private val loggedRemoteWithoutLocation = AtomicBoolean(false)
    private val loggedMissingViewer = AtomicBoolean(false)
    private val loggedSavedLocation = AtomicBoolean(false)
    private val loggedFriendGraph = AtomicBoolean(false)
    private val loggedCoreWithLocation = AtomicBoolean(false)
    private val TRANSIENT_NULL_RETRY_DELAYS_MILLIS = longArrayOf(400L, 1200L, 2500L)
    private data class PendingFriendSnapshot(
        val unresolvedGeneration: Long,
        val queryToken: Long,
        val friendUids: Set<String>,
    )
    private var appliedFriendQueryToken = -1L
    private val pendingFriendSnapshots = LruCache<String, PendingFriendSnapshot>(8)
    // Weak-only CorePosts were being collected before account resolution.
    // Retain at most 200 unmodified host models, not copied coordinates, until
    // the host author and viewer scope are verified. Account switches evict them.
    private data class CoreLocationSource(val model: Any, val symbols: CorePostLocationSymbols)
    private val coreLocationSources = LruCache<String, CoreLocationSource>(200)
    private data class MapLocationSource(val model: WeakReference<Any>, val reader: MapPlaceholderLocationSymbols)
    // Map placeholders may be instantiated before CorePost tells us who owns the post.
    // Retain only a weak host model, NOT an unverified coordinate or account association.
    private val pendingMapLocations = LruCache<String, MapLocationSource>(200)
    // Keep the original feed DTO until the host's account and friendship state are known.
    // It is capped to 200 entries and never read for GPS before authorization.
    private data class RemoteLocationSource(val model: Any, val reader: RemotePostLocationSymbols)
    private val remoteLocationSources = LruCache<String, RemoteLocationSource>(200)
    private data class VerifiedOwner(
        val uid: String,
        val acceptedByHost: Boolean,
        val prefetchAllowedByHost: Boolean = acceptedByHost,
    )
    private val verifiedOwners = LruCache<String, VerifiedOwner>(200)
    private var lastScope = ArchiveAccounts.snapshot()
    private val prefetchAttempted = LruCache<String, Boolean>(4000)
    private val transientNullAttempts = LruCache<String, Int>(4000)

    init {
        ArchiveAccounts.subscribe {
            synchronized(cache) {
                reconcileScopeLocked()
            }
        }
    }

    @JvmStatic
    fun captureCurrentUser(model: Any?) {
        // Compatibility hook name: updates author names only, never the active account.
        if (model == null) return
        runCatching {
            fun text(name: String) = model.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(model) as? String
            val uid = text("uid")?.takeIf { it.isNotBlank() } ?: return
            val username = text("userName")?.takeIf { it.isNotBlank() } ?: return
            currentUsernames[uid] = username
            withCache {
                cache.snapshot().values.filter { it.ownerUid == uid && it.username.isNullOrBlank() }
                    .forEach { storePost(FeedPostMedia(it.postId, null, null, null, null, capturedAtMillis = System.currentTimeMillis(), username = username, ownerUid = uid)) }
            }
        }
    }

    @JvmStatic
    fun initialize(context: Context) { ArchiveRepository.initialize(context.applicationContext ?: context) }

    private fun evictAllLocked(epoch: Long) {
        cache.evictAll()
        coreLocationSources.evictAll()
        pendingMapLocations.evictAll()
        remoteLocationSources.evictAll()
        verifiedOwners.evictAll()
        verifiedFriendUids = emptySet()
        pendingFriendSnapshots.evictAll()
        prefetchAttempted.evictAll()
        transientNullAttempts.evictAll()
        appliedFriendQueryToken = -1L
        cacheEpoch = epoch
    }

    private fun reconcileScopeLocked() {
        val next = ArchiveAccounts.snapshot()
        if (cacheEpoch == next.generation && lastScope == next) return
        val previous = lastScope
        lastScope = next
        if (previous.uid == null && next.uid != null && next.generation == previous.generation + 1L) {
            cacheEpoch = next.generation
            val pendingFriends = pendingFriendSnapshots.remove(next.uid)
            pendingFriendSnapshots.evictAll()
            if (pendingFriends != null && pendingFriends.unresolvedGeneration == previous.generation) {
                captureFriendUids(next, pendingFriends.queryToken, pendingFriends.friendUids)
            }
            // First proven login of this process: carry media/host models already
            // decoded before the account became available into the right account.
            val pendingMedia = cache.snapshot().values.sortedByDescending { hasCoreLocationLocked(it.postId) }
            pendingMedia.forEach { storePost(it, next) }
            coreLocationSources.snapshot().entries
                .sortedByDescending { it.value.symbols.hasLocationFieldValue(it.value.model) }
                .forEach { (id, source) ->
                    if (cache.get(id) != null) return@forEach
                    val (_, ownerUid) = source.symbols.identity(source.model)?.takeIf { it.first == id } ?: return@forEach
                    val existing = runCatching { ArchiveRepository.get(next.uid, id) }.getOrNull() ?: return@forEach
                    if ((existing.primary != null || existing.secondary != null || existing.bts != null) &&
                        (existing.ownerUid == null || existing.ownerUid == ownerUid)) {
                        storePost(
                            FeedPostMedia(
                                id, null, null, null, null,
                                capturedAtMillis = System.currentTimeMillis(),
                                ownerUid = ownerUid,
                                location = source.symbols.snapshot(
                                    source.model,
                                    next.uid,
                                    verifiedFriendUids,
                                    allowNativeAccepted = appliedFriendQueryToken < 0L,
                                ),
                            ),
                            next,
                        )
                    }
                }
        } else {
            evictAllLocked(next.generation)
        }
    }

    private inline fun <T> withCache(action: () -> T): T = synchronized(cache) {
        reconcileScopeLocked()
        action()
    }

    private fun storePost(post: FeedPostMedia, scope: ArchiveAccounts.Scope = ArchiveAccounts.snapshot()) {
        if (ArchiveAccounts.snapshot() != scope) return
        val account = scope.uid.orEmpty()
        val previous = cache.get(post.postId) ?: runCatching { ArchiveRepository.get(account, post.postId) }.getOrNull()
        val verified = verifiedOwners.get(post.postId)
        val candidateOwner = post.ownerUid ?: previous?.ownerUid
        val consistent = verified != null && (candidateOwner == null || candidateOwner == verified.uid)
        val mayReadExact = consistent && !scope.uid.isNullOrBlank() && (
            verified!!.uid == scope.uid ||
                if (appliedFriendQueryToken >= 0L) verified.uid in verifiedFriendUids else verified.acceptedByHost
        )
        // PostRemoteModel includes location in the same deserialization as its media.
        // Do not even access the latitude/longitude fields until permission is established.
        val remoteLocation = remoteLocationSources.get(post.postId)?.let { original ->
            original.reader.snapshot(original.model) { id -> id == post.postId && mayReadExact }?.second
        }
        // Host CorePost may precede feed media: reconcile its proven author and only
        // currently authorized coordinate without navigating to the post's map.
        val source = coreLocationSources.get(post.postId)
        val linked = source?.model?.let { model ->
            source.symbols.identity(model)?.takeIf { (id, uid) ->
                id == post.postId && (post.ownerUid ?: previous?.ownerUid)?.let { it == uid } != false
            }?.let { (_, uid) -> uid to source.symbols.snapshot(model, scope.uid, verifiedFriendUids,
                    allowNativeAccepted = appliedFriendQueryToken < 0L) }
        }
        val observed = post.copy(ownerUid = post.ownerUid ?: linked?.first ?: verified?.uid,
            location = post.location ?: linked?.second ?: remoteLocation)
        // Runtime presentation can fill gaps, but storage gets only the raw observation (not inherited values).
        val merged = observed.copy(
            takenAt = post.takenAt ?: previous?.takenAt, postedAt = post.postedAt ?: previous?.postedAt,
            username = post.username ?: previous?.username, ownerUid = observed.ownerUid ?: previous?.ownerUid,
            caption = post.caption ?: previous?.caption, primary = post.primary ?: previous?.primary,
            secondary = post.secondary ?: previous?.secondary, bts = post.bts ?: previous?.bts,
            momentId = post.momentId ?: previous?.momentId, isMain = post.isMain ?: previous?.isMain,
            isOwnPost = post.isOwnPost ?: previous?.isOwnPost,
            location = observed.location?.takeIf { it.isMappable } ?: previous?.location?.takeIf { it.isMappable })
        cache.put(post.postId, merged)
        if (merged.location != null) transientNullAttempts.remove(post.postId)
        ArchiveRepository.capture(account, observed)
        if (account.isBlank() && loggedMissingViewer.compareAndSet(false, true)) {
            android.util.Log.w("BeFuck/Cache", "Feed was loaded before viewer identity; retaining loaded media and host models")
        }
        if (account.isNotBlank() && merged.location != null && previous?.location == null &&
            loggedSavedLocation.compareAndSet(false, true)) {
            android.util.Log.i("BeFuck/Cache", "Host-verified post location queued for persistent archive")
        }
        if (!merged.ownerUid.isNullOrBlank()) {
            // A verified post author may become available after the host map placeholder.
            // Re-read the original host object only while it is alive and only if its
            // own isFriend flag still authorizes the displayed coordinate.
            val pending = pendingMapLocations.get(post.postId)
            if (pending != null) {
                pendingMapLocations.remove(post.postId)
                val observed = pending.model.get()?.let { pending.reader.snapshot(it) { id -> id == post.postId } }
                if (observed != null) captureLocation(observed.first, observed.second, scope)
            }
        }
        maybePrefetchLocation(post.postId, scope)
    }

    private fun hasCoreLocationLocked(postId: String): Boolean =
        coreLocationSources.get(postId)?.let { it.symbols.hasLocationFieldValue(it.model) } == true

    internal fun retryMissingLocations() = withCache {
        val scope = ArchiveAccounts.snapshot()
        cache.snapshot().keys.sortedByDescending(::hasCoreLocationLocked).forEach { maybePrefetchLocation(it, scope) }
    }

    internal fun locationPrefetchFailed(postId: String, scope: ArchiveAccounts.Scope) = withCache {
        if (ArchiveAccounts.snapshot() == scope) prefetchAttempted.remove(postId)
    }

    internal fun locationPrefetchReturnedNull(postId: String, scope: ArchiveAccounts.Scope): Long? = withCache {
        if (ArchiveAccounts.snapshot() != scope) return@withCache null
        if (cache.get(postId)?.location != null) return@withCache null
        if (!hasCoreLocationLocked(postId)) return@withCache null
        val attempt = transientNullAttempts.get(postId) ?: 0
        if (attempt >= TRANSIENT_NULL_RETRY_DELAYS_MILLIS.size) return@withCache null
        transientNullAttempts.put(postId, attempt + 1)
        prefetchAttempted.remove(postId)
        TRANSIENT_NULL_RETRY_DELAYS_MILLIS[attempt]
    }

    internal fun retryPrefetchIfStillMissing(postId: String, scope: ArchiveAccounts.Scope) = withCache {
        if (ArchiveAccounts.snapshot() == scope) maybePrefetchLocation(postId, scope)
    }

    internal fun shouldRunPrefetch(postId: String, scope: ArchiveAccounts.Scope): Boolean = withCache {
        if (ArchiveAccounts.snapshot() != scope || scope.uid.isNullOrBlank()) return@withCache false
        val post = cache.get(postId) ?: return@withCache false
        if (post.location != null) return@withCache false
        val verified = verifiedOwners.get(postId) ?: return@withCache false
        if (post.ownerUid != null && post.ownerUid != verified.uid) return@withCache false
        verified.uid == scope.uid ||
            if (appliedFriendQueryToken >= 0L) verified.uid in verifiedFriendUids else verified.prefetchAllowedByHost
    }

    /** Ask the host's own map use case for a missing location when host state allows friend discovery. */
    private fun maybePrefetchLocation(postId: String, scope: ArchiveAccounts.Scope) {
        if (scope.uid.isNullOrBlank()) return
        if (prefetchAttempted.get(postId) != null) return
        val post = cache.get(postId) ?: return
        if (post.location != null || (post.primary == null && post.secondary == null && post.bts == null)) return
        val verified = verifiedOwners.get(postId) ?: return
        if (post.ownerUid != null && post.ownerUid != verified.uid) return
        val own = verified.uid == scope.uid
        val allowed = own ||
            if (appliedFriendQueryToken >= 0L) verified.uid in verifiedFriendUids else verified.prefetchAllowedByHost
        if (!allowed) return
        val hasCoreLocation = hasCoreLocationLocked(postId)
        prefetchAttempted.put(postId, true)
        if (!MapLocationPrefetcher.request(postId, scope, prioritized = hasCoreLocation)) {
            prefetchAttempted.remove(postId)
        }
    }
    internal fun invalidateArchiveMemory() { synchronized(cache) {
        cache.evictAll(); coreLocationSources.evictAll(); pendingMapLocations.evictAll()
        remoteLocationSources.evictAll(); verifiedOwners.evictAll(); prefetchAttempted.evictAll()
        transientNullAttempts.evictAll()
    } }

    private fun recordCoreLocationSourceLocked(id: String, model: Any, reader: CorePostLocationSymbols) {
        val hadCoreLocation = hasCoreLocationLocked(id)
        val hasCoreLocation = reader.hasLocationFieldValue(model)
        coreLocationSources.put(id, CoreLocationSource(model, reader))
        if (hasCoreLocation && loggedCoreWithLocation.compareAndSet(false, true)) {
            android.util.Log.i("BeFuck/Cache", "Observed CorePost with host location field")
        }
        if (!hadCoreLocation && hasCoreLocation) {
            prefetchAttempted.remove(id)
            transientNullAttempts.remove(id)
        }
    }

    /** Observe a constructed host CorePost even when no media was decoded yet.
     * Keep only a weak model reference until friendship is established;
     * do not turn unseen media-less CorePost models into empty archive entries.
     */
    @JvmStatic
    fun captureCorePostModel(model: Any?, reader: CorePostLocationSymbols?) {
        if (model == null || reader == null) return
        val scope = ArchiveAccounts.snapshot()
        val (id, ownerUid) = reader.identity(model) ?: return
        withCache {
            if (ArchiveAccounts.snapshot() != scope) return@withCache
            val previous = verifiedOwners.get(id)
            if (previous != null && previous.uid != ownerUid) {
                // Conflicting host author identity cannot authorize exact GPS.
                verifiedOwners.remove(id)
                coreLocationSources.remove(id)
                return@withCache
            }
            // Recording identity/status requires no coordinate read or account inference.
            verifiedOwners.put(
                id,
                VerifiedOwner(
                    uid = ownerUid,
                    acceptedByHost = reader.nativeAccepted(model),
                    prefetchAllowedByHost = reader.allowsHostMapPrefetch(model),
                ),
            )
            recordCoreLocationSourceLocked(id, model, reader)
            if (scope.uid.isNullOrBlank()) return@withCache
            val existing = cache.get(id) ?: runCatching { ArchiveRepository.get(scope.uid!!, id) }.getOrNull()
            if (existing != null && (existing.primary != null || existing.secondary != null || existing.bts != null) &&
                (existing.ownerUid == null || existing.ownerUid == ownerUid)) {
                storePost(FeedPostMedia(id, null, null, null, null,
                    capturedAtMillis = System.currentTimeMillis(), ownerUid = ownerUid,
                    location = reader.snapshot(model, scope.uid, verifiedFriendUids,
                        allowNativeAccepted = appliedFriendQueryToken < 0L)), scope)
            }
        }
    }

    /** Use only host-verified PostDataUiModel identity; a random User is never the viewer. */
    @JvmStatic
    fun capturePostDataIdentity(model: Any?, symbols: FeedMediaSymbols?) {
        if (model == null || symbols == null) return
        runCatching {
            val idField = symbols.postDataIdField ?: return
            val ownerField = symbols.postDataOwnerUidField ?: return
            val myPostField = symbols.postDataIsMineField ?: return
            if (!idField.declaringClass.isInstance(model) || ownerField.declaringClass != idField.declaringClass)
                return
            val id = (idField.get(model) as? String)?.takeIf { it.isNotBlank() && it.length <= 512 } ?: return
            val owner = (ownerField.get(model) as? String)?.takeIf { it.isNotBlank() && it.length <= 512 } ?: return
            if (myPostField.getBoolean(model)) ArchiveAccounts.observeVerifiedOwnPost(owner)
            val scope = ArchiveAccounts.snapshot()
            withCache {
                if (ArchiveAccounts.snapshot() != scope) return@withCache
                val old = verifiedOwners.get(id)
                if (old != null && old.uid != owner) {
                    verifiedOwners.remove(id)
                    return@withCache
                }
                verifiedOwners.put(
                    id,
                    VerifiedOwner(
                        uid = owner,
                        acceptedByHost = old?.acceptedByHost == true,
                        prefetchAllowedByHost = old?.prefetchAllowedByHost ?: true,
                    ),
                )
                val media = cache.get(id)
                if (media != null && (media.primary != null || media.secondary != null || media.bts != null) &&
                    (media.ownerUid == null || media.ownerUid == owner)) {
                    storePost(FeedPostMedia(id, null, null, null, null,
                        capturedAtMillis = System.currentTimeMillis(), ownerUid = owner), scope)
                }
            }
        }.onFailure { android.util.Log.w("BeFuck/Cache", "Host post owner observation rejected", it) }
    }

    /** Allocate before running the host query so overlapping completions cannot undo newer results. */
    @JvmStatic
    fun beginFriendSnapshot(): Long = friendQuerySequence.incrementAndGet()

    @JvmStatic
    fun captureObservedFriendUids(observedViewerUid: String?, viewerUid: String?, generation: Long, queryToken: Long, friendUids: Set<String>) {
        if (queryToken <= 0L) return
        if (viewerUid != null) {
            captureFriendUids(ArchiveAccounts.Scope(viewerUid, generation), queryToken, friendUids)
            return
        }
        val uid = observedViewerUid?.takeIf(String::isNotBlank) ?: return
        withCache {
            val current = ArchiveAccounts.snapshot()
            when {
                current.uid == null && current.generation == generation -> {
                    val existing = pendingFriendSnapshots.get(uid)
                    if (existing == null || existing.unresolvedGeneration != generation || queryToken > existing.queryToken) {
                        pendingFriendSnapshots.put(uid, PendingFriendSnapshot(generation, queryToken, friendUids.toSet()))
                    }
                }
                current.uid == uid && current.generation == generation + 1L -> {
                    captureFriendUids(current, queryToken, friendUids)
                }
            }
        }
    }

    internal fun captureObservedFriendUids(observedViewerUid: String?, scope: ArchiveAccounts.Scope, queryToken: Long, friendUids: Set<String>) {
        captureObservedFriendUids(observedViewerUid, scope.uid, scope.generation, queryToken, friendUids)
    }

    /** Only the validated, complete host Friends graph query may supply this account-scoped set. */
    @JvmStatic
    fun captureFriendUids(viewerUid: String, capturedGeneration: Long, queryToken: Long, friendUids: Set<String>) {
        captureFriendUids(ArchiveAccounts.Scope(viewerUid, capturedGeneration), queryToken, friendUids)
    }

    internal fun captureFriendUids(scope: ArchiveAccounts.Scope, queryToken: Long, friendUids: Set<String>) {
        if (scope.uid.isNullOrBlank() || queryToken <= 0) return
        withCache {
            if (ArchiveAccounts.snapshot() != scope || queryToken <= appliedFriendQueryToken) return@withCache
            appliedFriendQueryToken = queryToken
            // Replacement, including an empty result, revokes permission for subsequent observations.
            val completeUids = friendUids.toSet()
            if (completeUids == verifiedFriendUids) return@withCache
            verifiedFriendUids = completeUids
            if (loggedFriendGraph.compareAndSet(false, true)) {
                android.util.Log.i("BeFuck/Cache", "Observed complete host Friends graph (count=${completeUids.size})")
            }
            coreLocationSources.snapshot().forEach { (id, source) ->
                val model = source.model
                run {
                    val existing = cache.get(id) ?: runCatching { ArchiveRepository.get(scope.uid!!, id) }.getOrNull()
                    // Don't create a saved-post entry for an offscreen host model.
                    if (existing != null && (existing.primary != null || existing.secondary != null || existing.bts != null))
                        captureLocation(id, source.symbols.snapshot(model, scope.uid, verifiedFriendUids), scope)
                }
            }
            remoteLocationSources.snapshot().keys.forEach { id ->
                val saved = cache.get(id) ?: runCatching { ArchiveRepository.get(scope.uid!!, id) }.getOrNull()
                if (saved != null && (saved.primary != null || saved.secondary != null || saved.bts != null)) {
                    storePost(FeedPostMedia(id, null, null, null, null,
                        capturedAtMillis = System.currentTimeMillis()), scope)
                }
            }
            cache.snapshot().keys.sortedByDescending(::hasCoreLocationLocked).forEach { maybePrefetchLocation(it, scope) }
        }
    }

    /** The caller must resolve this post ID from the same host state as the displayed coordinate. */
    @JvmStatic
    fun captureLocation(postId: String?, location: PostLocation?) {
        captureLocation(postId, location, ArchiveAccounts.snapshot())
    }

    internal fun captureLocation(postId: String?, location: PostLocation?, scope: ArchiveAccounts.Scope) {
        if (postId.isNullOrBlank() || location == null) return
        withCache {
            if (ArchiveAccounts.snapshot() != scope) return@withCache
            if (cache.get(postId)?.location == location) return@withCache
            storePost(FeedPostMedia(postId, null, null, null, null,
                capturedAtMillis = System.currentTimeMillis(), location = location), scope)
        }
    }

    /** A reused map screen cannot carry another viewer's exact-coordinate permission into this account. */
    internal fun captureDisplayedLocation(postId: String?, location: PostLocation?, scope: ArchiveAccounts.Scope) {
        if (postId.isNullOrBlank() || location == null || scope.uid == null) return
        withCache {
            if (ArchiveAccounts.snapshot() != scope) return@withCache
            val owner = knownPostOwner(postId, scope) ?: return@withCache
            // This is already the host's privacy-filtered, actually displayed map state.
            // Do not require the optional Friends SQL observation to run first.
            captureLocation(postId, location, scope)
        }
    }

    private fun knownPostOwner(postId: String, scope: ArchiveAccounts.Scope): String? =
        (cache.get(postId)?.ownerUid ?: runCatching { ArchiveRepository.get(scope.uid.orEmpty(), postId)?.ownerUid }.getOrNull())
            ?.takeIf(String::isNotBlank)

    @JvmStatic
    fun captureMapPlaceholder(model: Any?, symbols: FeedMediaSymbols?) {
        captureMapPlaceholder(model, symbols?.mapPlaceholderLocationSymbols)
    }

    @JvmStatic
    fun captureMapPlaceholder(model: Any?, reader: MapPlaceholderLocationSymbols?) {
        capturePrefetchedMapPlaceholder(model, reader)
    }

    internal fun capturePrefetchedMapPlaceholder(model: Any?, reader: MapPlaceholderLocationSymbols?): Boolean {
        if (model == null || reader == null) return false
        val scope = ArchiveAccounts.snapshot()
        if (scope.uid == null) return false
        return withCache {
            if (ArchiveAccounts.snapshot() != scope) return@withCache false
            // The host's isFriend flag is checked before the identity callback.
            // If the author is not known yet, keep only a weak host object and
            // return false BEFORE snapshot reads latitude or longitude.
            val located = reader.snapshot(model) { postId ->
                if (knownPostOwner(postId, scope) != null) true else {
                    pendingMapLocations.put(postId, MapLocationSource(WeakReference(model), reader))
                    false
                }
            } ?: return@withCache false
            captureLocation(located.first, located.second, scope)
            true
        }
    }

    internal fun fromJson(json: JSONObject): FeedPostMedia {
        fun text(key: String) = (json.opt(key) as? String)?.takeIf { it.isNotBlank() }
        fun media(key: String): FeedMediaItem? = json.optJSONObject(key)?.let {
            FeedMediaItem(it.getString("url"), it.optString("mime").takeIf(String::isNotBlank),
                it.optInt("width").takeIf { n -> n > 0 }, it.optInt("height").takeIf { n -> n > 0 })
        }
        return FeedPostMedia(json.getString("id"), text("takenAt"), json.opt("caption") as? String, media("primary"), media("secondary"),
            json.opt("own") as? Boolean, json.getLong("captured"), text("username"), text("postedAt"), media("bts"), text("ownerUid"), text("momentId"), json.opt("main") as? Boolean)
    }

    @JvmStatic
    fun get(postId: String): FeedPostMedia? = withCache { cache.get(postId) }
        ?: runCatching { ArchiveRepository.get(ArchiveAccounts.snapshot().uid.orEmpty(), postId) }.getOrNull()

    /** Field mapping checked against the host CorePost constructor, including database-loaded posts. */
    @JvmStatic
    @JvmOverloads
    fun captureCorePost(model: Any?, symbols: FeedMediaSymbols? = null) {
        if (model == null) return
        val scope = ArchiveAccounts.snapshot()
        runCatching {
            fun field(value: Any, name: String): Any? = value.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(value)
            fun media(value: Any?, bts: Boolean = false): FeedMediaItem? {
                if (value == null) return null
                val content = field(value, if (bts) "b" else "a") ?: return null
                val url = field(content, "uri") as? String ?: return null
                if (!url.startsWith("https://")) return null
                val video = field(content, "mediaType").toString() == "VIDEO"
                return FeedMediaItem(url, if (video) "video/mp4" else null,
                    field(content, "width").toDimension(), field(content, "height").toDimension())
            }
            val id = field(model, "a") as? String ?: return
            val owner = field(model, "b") ?: return
            val ownerUid = field(owner, "uid") as? String
            val moment = field(model, "c")
            val primaryModel = field(model, "d")
            val secondaryModel = field(model, "e")
            val btsClassName = KnownMappings.find(RuntimeKnowledge.versionName, RuntimeKnowledge.versionCode)
                ?.className(HostClass.BtsMedia)
            fun isBtsModel(value: Any?): Boolean {
                if (value == null) return false
                if (btsClassName != null) return value.javaClass.simpleName == btsClassName
                val instanceFieldCount = value.javaClass.declaredFields.count { !Modifier.isStatic(it.modifiers) }
                return instanceFieldCount == 3 &&
                    media(value, bts = true)?.isVideo == true &&
                    media(value, bts = false)?.isVideo == false
            }
            val btsMedia = when {
                isBtsModel(primaryModel) -> media(primaryModel, bts = true)
                isBtsModel(secondaryModel) -> media(secondaryModel, bts = true)
                else -> null
            }
            val captured = FeedPostMedia(id, field(model, "t")?.toString(), field(model, "k") as? String,
                media(primaryModel), media(secondaryModel), null, System.currentTimeMillis(),
                (field(owner, "userName") as? String)?.takeIf { it.isNotBlank() } ?: ownerUid?.let(currentUsernames::get),
                field(model, "u")?.toString(),
                btsMedia, ownerUid,
                moment?.let { field(it, "a") as? String }, field(model, "o") as? Boolean)
            if (captured.primary == null && captured.secondary == null && captured.bts == null) return
            withCache {
                if (ArchiveAccounts.snapshot() != scope) return@withCache
                val location = symbols?.corePostLocationSymbols?.let { reader ->
                    recordCoreLocationSourceLocked(id, model, reader)
                    reader.snapshot(model, scope.uid, verifiedFriendUids,
                        allowNativeAccepted = appliedFriendQueryToken < 0L)
                }
                storePost(captured.copy(isOwnPost = ownerUid?.let { owner -> scope.uid?.let { it == owner } }, location = location), scope)
            }
        }.onFailure { android.util.Log.w("BeFuck/Cache", "CorePost media capture failed", it) }
    }

    @JvmStatic
    fun capture(model: Any?, symbols: FeedMediaSymbols?): Boolean {
        if (model == null || symbols == null || !symbols.canCaptureFeedMedia) return false
        return try {
            require(symbols.postModelClass!!.isInstance(model))
            val id = symbols.postIdField!!.get(model) as? String ?: return false
            if (id.isBlank()) return false
            val primary = readMedia(symbols.postPrimaryMediaField?.get(model), symbols)
                ?: readMedia(symbols.postPrimaryField!!.get(model), symbols)
            val secondary = readMedia(symbols.postSecondaryMediaField?.get(model), symbols)
                ?: readMedia(symbols.postSecondaryField!!.get(model), symbols)
            if (primary == null && secondary == null) return false
            val post = FeedPostMedia(
                postId = id,
                takenAt = symbols.postTakenAtField?.get(model) as? String,
                caption = symbols.postCaptionField?.get(model) as? String,
                primary = primary,
                secondary = secondary,
                isOwnPost = null,
                capturedAtMillis = System.currentTimeMillis(),
                postedAt = runCatching { model.javaClass.getDeclaredField("postedAt").apply { isAccessible = true }.get(model) as? String }.getOrNull(),
                bts = readMedia(symbols.postBtsMediaField?.get(model), symbols),
            )
            withCache {
                symbols.remotePostLocationSymbols?.let { reader ->
                    remoteLocationSources.put(id, RemoteLocationSource(model, reader))
                    val available = reader.hasLocationFieldValue(model)
                    if (available && loggedRemoteWithLocation.compareAndSet(false, true))
                        android.util.Log.i("BeFuck/Cache", "Feed PostRemoteModel contains a shared location field")
                    if (!available && loggedRemoteWithoutLocation.compareAndSet(false, true))
                        android.util.Log.i("BeFuck/Cache", "Feed PostRemoteModel location is null; cannot archive it from this feed response")
                }
                storePost(post)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun captureVisibleFeedState(viewState: Any?, symbols: FeedMediaSymbols?): Boolean {
        if (viewState == null || symbols == null || !symbols.canCaptureVisibleFeedMedia) return false
        return try {
            val postData = symbols.viewStatePostDataField!!.get(viewState) ?: return false
            capturePostDataIdentity(postData, symbols)
            val postId = symbols.postDataIdField!!.get(postData) as? String ?: return false
            if (postId.isBlank()) return false
            val isOwnPost = symbols.postDataIsMineField!!.getBoolean(postData)
            val dualMedia = symbols.viewStateDualMediaField!!.get(viewState) ?: return false
            val primaryValue = symbols.dualMediaPrimaryField!!.get(dualMedia)
            val secondaryValue = symbols.dualMediaSecondaryField!!.get(dualMedia)
            val primaryResolved = readUiMedia(primaryValue)
            val secondaryResolved = readUiMedia(secondaryValue)
            withCache {
                val observed = FeedPostMedia(postId, null, null, primaryResolved, secondaryResolved, isOwnPost,
                    System.currentTimeMillis(),
                    username = Regex(", ownerUsername=([^,)]*)").find(postData.toString())?.groupValues?.get(1)?.takeIf(String::isNotBlank))
                if (observed.primary == null && observed.secondary == null) return false
                storePost(observed)
            }
            FeedPostCompositionState.recordVisibleDualMedia(dualMedia, postId)
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun beginVisiblePostComposition(viewState: Any?, symbols: FeedMediaSymbols?): FeedPostMedia? {
        FeedPostCompositionState.clearVisiblePostComposition()
        if (viewState == null || symbols == null || !symbols.canCaptureVisibleFeedMedia) return null
        val postId = runCatching {
            val postData = symbols.viewStatePostDataField!!.get(viewState) ?: return null
            symbols.postDataIdField!!.get(postData) as? String
        }.getOrNull()?.takeIf(String::isNotBlank) ?: return null
        if (!captureVisibleFeedState(viewState, symbols)) return null
        FeedPostCompositionState.setVisiblePostComposition(postId)
        return get(postId)
    }

    @JvmStatic
    fun composingPost(): FeedPostMedia? {
        val postId = FeedPostCompositionState.currentComposingPostId() ?: return null
        return withCache { cache.get(postId) }
    }

    @JvmStatic
    fun postForDualMedia(dualMedia: Any?): FeedPostMedia? {
        if (dualMedia == null) return null
        val postId = FeedPostCompositionState.postIdForDualMedia(dualMedia, ::cachedPostsSnapshot) ?: return null
        return withCache { cache.get(postId) }
    }

    @JvmStatic
    fun beginDualMediaComposition(dualMedia: Any?): String? =
        FeedPostCompositionState.beginDualMediaComposition(dualMedia, ::cachedPostsSnapshot)

    @JvmStatic
    fun endDualMediaComposition() = FeedPostCompositionState.endDualMediaComposition()

    @JvmStatic
    fun noteGridPostSelected(postId: String?) = FeedPostCompositionState.noteGridPostSelected(postId)

    @JvmStatic
    fun beginGridDetailComposition(postId: String?): String? =
        FeedPostCompositionState.beginGridDetailComposition(postId)

    @JvmStatic
    fun composingGridDetailPost(): FeedPostMedia? {
        val postId = FeedPostCompositionState.composingGridDetailPostId() ?: return null
        return withCache { cache.get(postId) }
    }

    @JvmStatic
    fun endGridDetailComposition() = FeedPostCompositionState.endGridDetailComposition()

    @JvmStatic
    fun endGridDetail(postId: String) = FeedPostCompositionState.endGridDetail(postId)

    @JvmStatic
    fun hasPendingGridPostForDetail(): Boolean = FeedPostCompositionState.hasPendingGridPostForDetail()

    @JvmStatic
    fun clearPendingGridPostForDetailIfMatches(candidate: Any?) {
        val postId = (candidate as? FeedPostMedia)?.postId ?: return
        FeedPostCompositionState.clearPendingIfMatches(postId)
    }

    @JvmStatic
    fun consumePendingGridPostForDetail(dualMedia: Any?): FeedPostMedia? {
        val postId = FeedPostCompositionState.consumePendingGridPostIdForDetail(dualMedia, ::cachedPostsSnapshot) ?: return null
        return withCache { cache.get(postId) }
    }

    @JvmStatic
    fun consumeSelectedGridPostForDetail(dualMedia: Any?): FeedPostMedia? {
        val postId = FeedPostCompositionState.consumeSelectedGridPostIdForDetail(dualMedia) ?: return null
        return withCache { cache.get(postId) }
    }

    @JvmStatic
    fun setComposingPrimaryDisplayed(isPrimaryDisplayed: Boolean) =
        FeedPostCompositionState.setComposingPrimaryDisplayed(isPrimaryDisplayed)

    @JvmStatic
    fun composingPostId(): String? = FeedPostCompositionState.currentComposingPostId()

    @JvmStatic
    fun isPrimaryDisplayed(postId: String): Boolean = FeedPostCompositionState.isPrimaryDisplayed(postId)

    @JvmStatic
    fun associateFlipStateWithComposingPost(state: Any?) =
        FeedPostCompositionState.associateFlipStateWithComposingPost(state)

    @JvmStatic
    fun updatePrimaryDisplayedFromFlipState(state: Any?, isSecondaryDisplayedAsPrimary: Boolean) =
        FeedPostCompositionState.updatePrimaryDisplayedFromFlipState(state, isSecondaryDisplayedAsPrimary)

    @JvmStatic
    fun endVisiblePostComposition() = FeedPostCompositionState.endVisiblePostComposition()

    private fun cachedPostsSnapshot(): Collection<FeedPostMedia> = withCache { cache.snapshot().values }

    @JvmStatic
    fun recent(): List<FeedPostMedia> = ArchiveRepository.recent(ArchiveAccounts.snapshot().uid.orEmpty())

    @JvmStatic
    fun activeTimelinePost(): FeedPostMedia? = withCache {
        val activeId = FeedPostCompositionState.activeTimelinePostId
        activeId?.let(cache::get)
            ?: cache.snapshot().values.maxByOrNull { it.capturedAtMillis }
    }

    @JvmStatic
    fun size(): Int = withCache { cache.size() }

    fun hasOwnMainPost(momentId: String): Boolean = recent().any {
        it.momentId == momentId && it.isMain == true &&
            (it.isOwnPost == true || it.ownerUid == ArchiveAccounts.snapshot().uid && it.ownerUid != null)
    }

    private fun readMedia(value: Any?, symbols: FeedMediaSymbols): FeedMediaItem? {
        if (value == null || symbols.mediaUrlField == null) return null
        val url = symbols.mediaUrlField.get(value) as? String ?: return null
        if (url.isBlank() || !url.startsWith("https://", ignoreCase = true)) return null
        val width = symbols.mediaWidthField?.get(value).toDimension()
        val height = symbols.mediaHeightField?.get(value).toDimension()
        val mediaType = symbols.mediaTypeField?.get(value) as? String
        return FeedMediaItem(url, mediaType, width, height)
    }

    private fun readUiMedia(value: Any?): FeedMediaItem? {
        if (value == null) return null
        val description = runCatching { value.toString() }.getOrDefault("")
        val isVideo = description.startsWith("Video(")
        val urls = mutableListOf<String>()
        val seen = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
        FeedPostCompositionState.collectHttpsStrings(value, urls, seen, 0)
        val typedUrl = Regex("MediaRemoteModel\\(url=(https://[^,\\s)]+)")
            .find(description)
            ?.groupValues
            ?.getOrNull(1)
        val url = typedUrl ?: urls.firstOrNull() ?: return null
        val pathExtension = runCatching { URI(url).path.orEmpty().substringAfterLast('.', "").lowercase() }
            .getOrDefault("")
        val imageMimeType = when (pathExtension) {
            "webp" -> "image/webp"
            "png" -> "image/png"
            "gif" -> "image/gif"
            else -> "image/jpeg"
        }
        return FeedMediaItem(
            url = url,
            mimeType = if (isVideo) "video/mp4" else imageMimeType,
            width = null,
            height = null,
        )
    }

    private fun Any?.toDimension(): Int? = when (this) {
        is Number -> toDouble().takeIf { it > 0.0 && it.isFinite() }?.toInt()
        else -> null
    }
}
