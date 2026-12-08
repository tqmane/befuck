package dev.tqmane.befuck.download

import android.content.Context
import android.os.SystemClock
import android.util.Log
import dev.tqmane.befuck.archive.ArchiveAccounts
import dev.tqmane.befuck.posting.GalleryPostController
import dev.tqmane.befuck.runtime.RuntimeKnowledge
import dev.tqmane.befuck.symbols.FeedMediaSymbols
import dev.tqmane.befuck.symbols.FeedSyncSymbolResolver
import dev.tqmane.befuck.symbols.FeedSyncSymbols
import dev.tqmane.befuck.symbols.KnownMappings
import dev.tqmane.befuck.symbols.ResolvedSymbols
import java.lang.reflect.InvocationHandler
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Consumer

/**
 * Shared proactive Feed V2 synchronization pipeline for both foreground app open and
 * periodic/background DailySync runs.
 *
 * BeReal's Feed V2 home-feed response only hydrates the top few cards and leaves all
 * remaining friends' posts as unhydrated IDs until scrolled into view. This coordinator
 * uses the host's own Koin use cases to:
 *  1. Refresh the home feed from the server when requested (background sync).
 *  2. Extract all non-sponsored post IDs from HomeFeedContent.
 *  3. Hydrate unhydrated posts in full via FetchPostsUseCase (which chunks and persists
 *     to Room without marking posts as seen).
 *  4. Read hydrated posts from Room via GetCorePostByIdUseCase (light=true) so each
 *     CorePost carries real author usernames, media URLs, metadata, native friend status,
 *     and location data into FeedPostMediaCache and MapLocationPrefetcher.
 */
object ProactiveFeedSync {
    private const val TAG = "BeFuck/FeedSync"
    private const val MAX_POSTS_PER_SYNC = 200
    private const val FOREGROUND_HYDRATION_COOLDOWN_MS = 5L * 60_000L
    private const val FOREGROUND_RESUME_COOLDOWN_MS = 30_000L
    private const val REMOTE_FEED_TIMEOUT_SECONDS = 30L
    private const val FEED_FLOW_TIMEOUT_SECONDS = 15L
    private const val HYDRATE_POSTS_TIMEOUT_SECONDS = 45L
    private const val ROOM_READ_TIMEOUT_SECONDS = 8L
    private const val ROOM_READ_BUDGET_MS = 30_000L
    private const val ROOM_READ_SPACING_MS = 15L

    internal data class SyncOutcome(
        val success: Boolean,
        val feedPostCount: Int = 0,
        val hydratedCount: Int = 0,
        val roomReadCount: Int = 0,
        val missingCount: Int = 0,
        val reason: String? = null,
    )

    internal interface Gateway {
        fun fetchRemoteHomeFeed(): Boolean
        fun readHomeFeed(): Any?
        fun extractPostIds(homeFeed: Any?): List<String>
        fun hydratePosts(postIds: List<String>): Boolean
        fun readCorePostFromRoom(postId: String): Any?
        fun observeCorePostIfNeeded(postId: String, corePost: Any?)
        fun isPostReadyInCache(postId: String): Boolean
        fun needsLocationCheck(postId: String): Boolean = false
    }

    internal class Coordinator(
        private val clock: () -> Long = SystemClock::elapsedRealtime,
        private val scopeProvider: () -> ArchiveAccounts.Scope = ArchiveAccounts::snapshot,
        private val sleepBetweenReads: () -> Unit = { Thread.sleep(ROOM_READ_SPACING_MS) },
    ) {
        private val stateLock = Any()
        private var trackedGeneration: Long = -1L
        private var trackedUid: String? = null
        private val hydratedAt = LinkedHashMap<String, Long>()
        private val locationChecked = LinkedHashSet<String>()
        private var lastForegroundResumeAt = 0L
        private var preAccountPostIds: List<String> = emptyList()

        fun resetForTesting() = synchronized(stateLock) {
            trackedGeneration = -1L
            trackedUid = null
            hydratedAt.clear()
            locationChecked.clear()
            lastForegroundResumeAt = 0L
            preAccountPostIds = emptyList()
        }

        fun consumePreAccountPostIds(currentScope: ArchiveAccounts.Scope): List<String> = synchronized(stateLock) {
            reconcileAccountLocked(currentScope)
            if (currentScope.uid.isNullOrBlank() || preAccountPostIds.isEmpty()) return emptyList()
            val pending = preAccountPostIds
            preAccountPostIds = emptyList()
            pending
        }

        fun shouldRunForegroundResume(): Boolean = synchronized(stateLock) {
            val now = clock()
            if (lastForegroundResumeAt > 0L && now - lastForegroundResumeAt < FOREGROUND_RESUME_COOLDOWN_MS) {
                false
            } else {
                lastForegroundResumeAt = now
                true
            }
        }

        fun execute(
            gateway: Gateway,
            trigger: String,
            fetchRemoteFeed: Boolean,
            forceHydrate: Boolean,
            preloadedFeed: Any? = null,
            explicitPostIds: List<String>? = null,
            requiredScope: ArchiveAccounts.Scope? = null,
        ): SyncOutcome {
            val startScope = requiredScope ?: scopeProvider()
            if (requiredScope != null && (requiredScope.uid.isNullOrBlank() || scopeProvider() != requiredScope)) {
                return SyncOutcome(success = false, reason = "account_changed")
            }
            synchronized(stateLock) { reconcileAccountLocked(startScope) }

            fun scopeStillValid(): Boolean {
                val now = scopeProvider()
                if (requiredScope != null) return now == requiredScope
                // In foreground mode, tolerate the first proven null -> uid (gen+1) transition
                // because FeedPostMediaCache carries those models forward into the resolved account.
                return now == startScope ||
                    (startScope.uid == null && now.uid != null && now.generation == startScope.generation + 1L)
            }

            if (fetchRemoteFeed) {
                if (!scopeStillValid()) return SyncOutcome(success = false, reason = "account_changed")
                if (!gateway.fetchRemoteHomeFeed()) {
                    return SyncOutcome(success = false, reason = "remote_feed_failed")
                }
            }

            if (!scopeStillValid()) return SyncOutcome(success = false, reason = "account_changed")
            val postIds = if (explicitPostIds != null) {
                explicitPostIds.asSequence()
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(MAX_POSTS_PER_SYNC)
                    .toList()
            } else {
                val feed = preloadedFeed ?: gateway.readHomeFeed()
                if (feed == null) {
                    return SyncOutcome(success = false, reason = "feed_unavailable")
                }
                gateway.extractPostIds(feed).take(MAX_POSTS_PER_SYNC)
            }

            if (postIds.isEmpty()) {
                return SyncOutcome(success = true, feedPostCount = 0)
            }

            synchronized(stateLock) {
                val currentScope = scopeProvider()
                reconcileAccountLocked(currentScope)
                if (currentScope.uid.isNullOrBlank()) {
                    preAccountPostIds = (preAccountPostIds + postIds).distinct().take(MAX_POSTS_PER_SYNC)
                }
            }

            var hydratedCount = 0
            var hydrationFailed = false
            var roomReadCount = 0
            var budgetExhausted = false
            val pendingArchive = postIds.filterNotTo(LinkedHashSet()) { id -> gateway.isPostReadyInCache(id) }

            fun stampHydrated(ids: List<String>) {
                val stamped = clock()
                synchronized(stateLock) {
                    if (scopeStillValid()) {
                        reconcileAccountLocked(scopeProvider())
                        ids.forEach {
                            hydratedAt.remove(it)
                            hydratedAt[it] = stamped
                        }
                        while (hydratedAt.size > MAX_POSTS_PER_SYNC * 2) {
                            val oldest = hydratedAt.keys.firstOrNull() ?: break
                            hydratedAt.remove(oldest)
                        }
                    }
                }
            }

            fun readRoomIds(ids: List<String>, deadline: Long, updatePending: Boolean): SyncOutcome? {
                for ((index, postId) in ids.withIndex()) {
                    if (!scopeStillValid()) {
                        return SyncOutcome(
                            success = false,
                            feedPostCount = postIds.size,
                            hydratedCount = hydratedCount,
                            roomReadCount = roomReadCount,
                            missingCount = pendingArchive.size,
                            reason = "account_changed",
                        )
                    }
                    if (clock() > deadline) {
                        budgetExhausted = true
                        break
                    }
                    val corePost = gateway.readCorePostFromRoom(postId)
                    if (corePost != null) {
                        gateway.observeCorePostIfNeeded(postId, corePost)
                        roomReadCount++
                    }
                    if (updatePending && gateway.isPostReadyInCache(postId)) {
                        pendingArchive.remove(postId)
                    }
                    if (index < ids.lastIndex) {
                        try {
                            sleepBetweenReads()
                        } catch (_: InterruptedException) {
                            Thread.currentThread().interrupt()
                            return SyncOutcome(
                                success = false,
                                feedPostCount = postIds.size,
                                hydratedCount = hydratedCount,
                                roomReadCount = roomReadCount,
                                missingCount = pendingArchive.size,
                                reason = "interrupted",
                            )
                        }
                    }
                }
                return null
            }

            if (forceHydrate) {
                if (!scopeStillValid()) return SyncOutcome(success = false, reason = "account_changed")
                val hydrated = gateway.hydratePosts(postIds)
                if (hydrated) {
                    hydratedCount = postIds.size
                    stampHydrated(postIds)
                } else {
                    hydrationFailed = true
                }
                val idsToRead = pendingArchive.toList() + postIds.filter { it !in pendingArchive }
                val readDeadline = clock() + ROOM_READ_BUDGET_MS
                readRoomIds(idsToRead, readDeadline, updatePending = true)?.let { return it }
            } else {
                val readDeadline = clock() + ROOM_READ_BUDGET_MS
                if (pendingArchive.isNotEmpty()) {
                    // Check local Room first so posts already hydrated by BeReal or a prior session
                    // do not trigger redundant network FetchPostsUseCase RPCs.
                    readRoomIds(pendingArchive.toList(), readDeadline, updatePending = true)?.let { return it }
                }

                val idsToHydrate = if (budgetExhausted || pendingArchive.isEmpty()) {
                    emptyList()
                } else {
                    val now = clock()
                    synchronized(stateLock) {
                        reconcileAccountLocked(scopeProvider())
                        pendingArchive.filter { id ->
                            val last = hydratedAt[id]
                            last == null || now - last >= FOREGROUND_HYDRATION_COOLDOWN_MS
                        }
                    }
                }

                if (idsToHydrate.isNotEmpty()) {
                    if (!scopeStillValid()) return SyncOutcome(success = false, reason = "account_changed")
                    val hydrated = gateway.hydratePosts(idsToHydrate)
                    if (hydrated) {
                        hydratedCount = idsToHydrate.size
                        stampHydrated(idsToHydrate)
                    } else {
                        hydrationFailed = true
                    }
                }

                if (hydratedCount > 0 && !budgetExhausted) {
                    val newlyHydratedPending = idsToHydrate.filter { it in pendingArchive }
                    if (newlyHydratedPending.isNotEmpty()) {
                        readRoomIds(newlyHydratedPending, readDeadline, updatePending = true)?.let { return it }
                    }
                }

                if (!budgetExhausted && scopeStillValid()) {
                    val locationCheckIds = synchronized(stateLock) {
                        reconcileAccountLocked(scopeProvider())
                        postIds.filter { id ->
                            id !in pendingArchive && id !in locationChecked && gateway.needsLocationCheck(id)
                        }
                    }
                    for ((index, postId) in locationCheckIds.withIndex()) {
                        if (!scopeStillValid()) {
                            return SyncOutcome(
                                success = false,
                                feedPostCount = postIds.size,
                                hydratedCount = hydratedCount,
                                roomReadCount = roomReadCount,
                                missingCount = pendingArchive.size,
                                reason = "account_changed",
                            )
                        }
                        if (clock() > readDeadline) {
                            break
                        }
                        synchronized(stateLock) {
                            locationChecked.remove(postId)
                            locationChecked.add(postId)
                            while (locationChecked.size > MAX_POSTS_PER_SYNC * 2) {
                                val oldest = locationChecked.firstOrNull() ?: break
                                locationChecked.remove(oldest)
                            }
                        }
                        val corePost = gateway.readCorePostFromRoom(postId)
                        if (corePost != null) {
                            gateway.observeCorePostIfNeeded(postId, corePost)
                            roomReadCount++
                        }
                        if (index < locationCheckIds.lastIndex) {
                            try {
                                sleepBetweenReads()
                            } catch (_: InterruptedException) {
                                Thread.currentThread().interrupt()
                                return SyncOutcome(
                                    success = false,
                                    feedPostCount = postIds.size,
                                    hydratedCount = hydratedCount,
                                    roomReadCount = roomReadCount,
                                    missingCount = pendingArchive.size,
                                    reason = "interrupted",
                                )
                            }
                        }
                    }
                }
            }
            // Re-check any remaining IDs in case another capture hook observed them during the pass.
            pendingArchive.removeAll { id -> gateway.isPostReadyInCache(id) }

            if (!scopeStillValid()) {
                return SyncOutcome(
                    success = false,
                    feedPostCount = postIds.size,
                    hydratedCount = hydratedCount,
                    roomReadCount = roomReadCount,
                    missingCount = pendingArchive.size,
                    reason = "account_changed",
                )
            }

            if (pendingArchive.isNotEmpty()) {
                synchronized(stateLock) {
                    pendingArchive.forEach(hydratedAt::remove)
                }
            }

            if (hydrationFailed && fetchRemoteFeed) {
                return SyncOutcome(
                    success = false,
                    feedPostCount = postIds.size,
                    hydratedCount = hydratedCount,
                    roomReadCount = roomReadCount,
                    missingCount = pendingArchive.size,
                    reason = "hydrate_failed",
                )
            }

            if (pendingArchive.isNotEmpty()) {
                val reason = when {
                    hydrationFailed -> "hydrate_failed"
                    budgetExhausted -> "room_read_budget_exhausted"
                    else -> "posts_missing_from_archive"
                }
                return SyncOutcome(
                    success = false,
                    feedPostCount = postIds.size,
                    hydratedCount = hydratedCount,
                    roomReadCount = roomReadCount,
                    missingCount = pendingArchive.size,
                    reason = reason,
                )
            }

            return SyncOutcome(
                success = true,
                feedPostCount = postIds.size,
                hydratedCount = hydratedCount,
                roomReadCount = roomReadCount,
                missingCount = 0,
            )
        }

        private fun reconcileAccountLocked(scope: ArchiveAccounts.Scope) {
            if (trackedGeneration == scope.generation && trackedUid == scope.uid) return
            val initialResolution = trackedUid == null && scope.uid != null &&
                (trackedGeneration < 0L || scope.generation == trackedGeneration + 1L)
            trackedGeneration = scope.generation
            trackedUid = scope.uid
            if (!initialResolution) {
                hydratedAt.clear()
                locationChecked.clear()
                preAccountPostIds = emptyList()
                lastForegroundResumeAt = 0L
            }
        }
    }

    internal data class PendingForegroundRequest<T>(
        val payload: T,
        val preloadedFeed: Any?,
        val trigger: String,
    )

    internal class ForegroundRequestQueue<T> {
        private val lock = Any()
        private var inFlight = false
        private var pending: PendingForegroundRequest<T>? = null

        /**
         * Coalesce a foreground sync request while preserving an already-queued non-null
         * HomeFeedContent snapshot against a subsequent null-feed resume request.
         * Returns true when the caller must dispatch a drain worker.
         */
        fun enqueue(payload: T, preloadedFeed: Any?, trigger: String): Boolean = synchronized(lock) {
            val current = pending
            pending = if (preloadedFeed != null || current?.preloadedFeed == null) {
                PendingForegroundRequest(payload, preloadedFeed, trigger)
            } else {
                current.copy(payload = payload)
            }
            if (inFlight) {
                false
            } else {
                inFlight = true
                true
            }
        }

        /**
         * Atomically claim the next pending request or transition to idle if none remain.
         * Holding the lock across the empty check and `inFlight = false` prevents lost wakeups.
         */
        fun pollNextOrFinish(): PendingForegroundRequest<T>? = synchronized(lock) {
            val next = pending
            if (next != null) {
                pending = null
                next
            } else {
                inFlight = false
                null
            }
        }

        /**
         * Called if a drain task exits abnormally. Returns true if another request is pending
         * and the caller should resubmit a drain task.
         */
        fun resetAfterAbnormalExit(): Boolean = synchronized(lock) {
            if (pending != null) {
                true
            } else {
                inFlight = false
                false
            }
        }

        /** Called if submitting a drain task itself throws before execution starts. */
        fun releaseOnSubmitFailure() = synchronized(lock) {
            inFlight = false
        }
    }

    private data class ForegroundPayload(
        val app: Context,
        val classLoader: ClassLoader,
        val symbols: FeedSyncSymbols,
    )

    internal fun isPostArchiveReady(post: FeedPostMedia?): Boolean =
        post != null &&
            !post.username.isNullOrBlank() &&
            (post.primary != null || post.secondary != null || post.bts != null)

    private val coordinator = Coordinator()
    private val executor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "BeFuck-FeedSync").apply { isDaemon = true }
    }
    private val foregroundQueue = ForegroundRequestQueue<ForegroundPayload>()

    @Volatile private var syncSymbols: FeedSyncSymbols? = null
    @Volatile private var feedMediaSymbols: FeedMediaSymbols? = null
    @Volatile private var hostContext: Context? = null
    @Volatile private var hostLoader: ClassLoader? = null

    init {
        ArchiveAccounts.subscribe {
            val scope = ArchiveAccounts.snapshot()
            val pending = coordinator.consumePreAccountPostIds(scope)
            val context = hostContext
            val loader = hostLoader
            val symbols = syncSymbols
            if (pending.isNotEmpty() && context != null && loader != null && symbols != null) {
                executor.execute {
                    runRoomCatchupAfterAccountResolution(context, loader, symbols, pending, scope)
                }
            }
        }
    }

    @JvmStatic
    fun configure(
        context: Context,
        classLoader: ClassLoader,
        feedSync: FeedSyncSymbols?,
        mediaSymbols: FeedMediaSymbols?,
    ) {
        hostContext = context.applicationContext ?: context
        hostLoader = classLoader
        syncSymbols = feedSync
        feedMediaSymbols = mediaSymbols
    }

    /** Called when BeReal updates its displayed HomeFeedContent on open or refresh. */
    @JvmStatic
    fun onHomeFeedObserved(context: Context, classLoader: ClassLoader, homeFeed: Any?) {
        val symbols = syncSymbols ?: return
        if (homeFeed == null || !symbols.homeFeedContentClass.isInstance(homeFeed)) return
        val app = context.applicationContext ?: context
        hostContext = app
        hostLoader = classLoader
        FeedPostMediaCache.initialize(app)
        scheduleForegroundSync(app, classLoader, symbols, preloadedFeed = homeFeed, trigger = "feed_observed")
    }

    /** Called when MainActivity resumes so warm opens also proactively hydrate any uncached feed posts. */
    @JvmStatic
    fun onForegroundResume(context: Context, classLoader: ClassLoader) {
        val symbols = syncSymbols ?: return
        if (!coordinator.shouldRunForegroundResume()) return
        val app = context.applicationContext ?: context
        hostContext = app
        hostLoader = classLoader
        FeedPostMediaCache.initialize(app)
        scheduleForegroundSync(app, classLoader, symbols, preloadedFeed = null, trigger = "foreground_resume")
    }

    private fun scheduleForegroundSync(
        app: Context,
        classLoader: ClassLoader,
        symbols: FeedSyncSymbols,
        preloadedFeed: Any?,
        trigger: String,
    ) {
        val shouldDispatch = foregroundQueue.enqueue(
            payload = ForegroundPayload(app, classLoader, symbols),
            preloadedFeed = preloadedFeed,
            trigger = trigger,
        )
        if (!shouldDispatch) return
        submitForegroundDrain()
    }

    private fun submitForegroundDrain() {
        try {
            executor.execute {
                var finishedCleanly = false
                try {
                    while (true) {
                        val request = foregroundQueue.pollNextOrFinish()
                        if (request == null) {
                            finishedCleanly = true
                            return@execute
                        }
                        runForegroundSyncOnce(
                            request.payload.app,
                            request.payload.classLoader,
                            request.payload.symbols,
                            request.preloadedFeed,
                            request.trigger,
                        )
                    }
                } finally {
                    if (!finishedCleanly && foregroundQueue.resetAfterAbnormalExit()) {
                        submitForegroundDrain()
                    }
                }
            }
        } catch (failure: Throwable) {
            foregroundQueue.releaseOnSubmitFailure()
            throw failure
        }
    }

    /**
     * Background periodic sync entrypoint used by DailySync.
     * Refreshes the remote feed, hydrates all non-sponsored posts, and reads Room-backed CorePosts.
     * Falls back to GalleryPostController.refreshHomeFeedInBackground on older pre-Feed-V2 hosts.
     */
    internal fun syncInBackground(
        context: Context,
        resolvedSymbols: ResolvedSymbols,
        scope: ArchiveAccounts.Scope,
        completion: Consumer<Boolean>,
    ) {
        val app = context.applicationContext ?: context
        val loader = app.classLoader
        val symbols = syncSymbols ?: FeedSyncSymbolResolver.resolve(
            host = app,
            loader = loader,
            module = null,
            versionName = resolvedSymbols.versionName,
            versionCode = RuntimeKnowledge.versionCode,
            logger = { message -> Log.i(TAG, message) },
        )?.also { syncSymbols = it }
        if (feedMediaSymbols == null) {
            feedMediaSymbols = resolvedSymbols.feedMediaSymbols
        }
        if (symbols == null || !symbols.canFetchRemoteHomeFeed) {
            Log.i(TAG, "Feed V2 proactive sync unavailable for this host; falling back to legacy background refresh")
            GalleryPostController.refreshHomeFeedInBackground(app, resolvedSymbols.versionName, completion)
            return
        }
        executor.execute {
            var success = false
            try {
                val started = SystemClock.elapsedRealtime()
                val outcome = runCatching {
                    val gateway = HostGateway(app, loader, symbols, feedMediaSymbols, resolvedSymbols.versionName)
                    coordinator.execute(
                        gateway = gateway,
                        trigger = "daily_sync",
                        fetchRemoteFeed = symbols.canFetchRemoteHomeFeed,
                        forceHydrate = true,
                        requiredScope = scope,
                    )
                }.getOrElse { failure ->
                    Log.w(TAG, "Background proactive feed sync threw (${failure.javaClass.simpleName})")
                    SyncOutcome(success = false, reason = failure.javaClass.simpleName)
                }
                success = outcome.success
                val elapsedMs = SystemClock.elapsedRealtime() - started
                if (outcome.success) {
                    Log.i(
                        TAG,
                        "Proactive sync complete trigger=daily_sync feedPosts=${outcome.feedPostCount} " +
                            "hydrated=${outcome.hydratedCount} roomReads=${outcome.roomReadCount} elapsedMs=$elapsedMs",
                    )
                } else {
                    Log.w(
                        TAG,
                        "Proactive sync incomplete trigger=daily_sync reason=${outcome.reason} " +
                            "feedPosts=${outcome.feedPostCount} hydrated=${outcome.hydratedCount} " +
                            "roomReads=${outcome.roomReadCount} missing=${outcome.missingCount} elapsedMs=$elapsedMs",
                    )
                }
            } finally {
                completion.accept(success)
            }
        }
    }

    private fun runForegroundSyncOnce(
        app: Context,
        loader: ClassLoader,
        symbols: FeedSyncSymbols,
        preloadedFeed: Any?,
        trigger: String,
    ) {
        val started = SystemClock.elapsedRealtime()
        try {
            val gateway = HostGateway(app, loader, symbols, feedMediaSymbols, RuntimeKnowledge.versionName)
            val outcome = coordinator.execute(
                gateway = gateway,
                trigger = trigger,
                fetchRemoteFeed = false,
                forceHydrate = false,
                preloadedFeed = preloadedFeed,
                requiredScope = null,
            )
            val elapsedMs = SystemClock.elapsedRealtime() - started
            if (outcome.success) {
                if (outcome.hydratedCount > 0 || outcome.roomReadCount > 0) {
                    Log.i(
                        TAG,
                        "Proactive sync complete trigger=$trigger feedPosts=${outcome.feedPostCount} " +
                            "hydrated=${outcome.hydratedCount} roomReads=${outcome.roomReadCount} elapsedMs=$elapsedMs",
                    )
                }
            } else {
                Log.w(
                    TAG,
                    "Proactive sync incomplete trigger=$trigger reason=${outcome.reason} " +
                        "feedPosts=${outcome.feedPostCount} roomReads=${outcome.roomReadCount} " +
                        "missing=${outcome.missingCount} elapsedMs=$elapsedMs",
                )
            }
        } catch (failure: Throwable) {
            Log.w(TAG, "Foreground proactive feed sync failed trigger=$trigger (${failure.javaClass.simpleName})")
        }
    }

    private fun runRoomCatchupAfterAccountResolution(
        app: Context,
        loader: ClassLoader,
        symbols: FeedSyncSymbols,
        postIds: List<String>,
        scope: ArchiveAccounts.Scope,
    ) {
        if (scope.uid.isNullOrBlank() || ArchiveAccounts.snapshot() != scope) return
        val missingIds = postIds.filterNot { id ->
            isPostArchiveReady(runCatching { FeedPostMediaCache.get(id) }.getOrNull())
        }
        if (missingIds.isEmpty()) return
        val started = SystemClock.elapsedRealtime()
        runCatching {
            val gateway = HostGateway(app, loader, symbols, feedMediaSymbols, RuntimeKnowledge.versionName)
            val outcome = coordinator.execute(
                gateway = gateway,
                trigger = "account_catchup",
                fetchRemoteFeed = false,
                forceHydrate = false,
                explicitPostIds = missingIds,
                requiredScope = scope,
            )
            val elapsedMs = SystemClock.elapsedRealtime() - started
            if (outcome.success) {
                if (outcome.roomReadCount > 0) {
                    Log.i(
                        TAG,
                        "Post-account Room catch-up complete feedPosts=${outcome.feedPostCount} " +
                            "roomReads=${outcome.roomReadCount} elapsedMs=$elapsedMs",
                    )
                }
            } else {
                Log.w(
                    TAG,
                    "Post-account Room catch-up incomplete reason=${outcome.reason} " +
                        "feedPosts=${outcome.feedPostCount} roomReads=${outcome.roomReadCount} " +
                        "missing=${outcome.missingCount} elapsedMs=$elapsedMs",
                )
            }
        }.onFailure { failure ->
            Log.w(TAG, "Post-account Room catch-up failed (${failure.javaClass.simpleName})")
        }
    }

    private class HostGateway(
        private val context: Context,
        private val loader: ClassLoader,
        private val symbols: FeedSyncSymbols,
        private val mediaSymbols: FeedMediaSymbols?,
        private val versionName: String?,
    ) : Gateway {
        private val coroutineContext: Any by lazy {
            runCatching { GalleryPostController.processCoroutineContext(loader) }
                .getOrElse { createEmptyCoroutineContext(symbols.continuationInterface) }
        }
        private val stateHolder: Any by lazy {
            GalleryPostController.resolveKoinInstance(symbols.stateHolderClass, loader, versionName)
        }
        private val getCorePostUseCase: Any by lazy {
            GalleryPostController.resolveKoinInstance(symbols.getCorePostByIdClass, loader, versionName)
        }

        override fun fetchRemoteHomeFeed(): Boolean {
            val field = symbols.fetchHomeFeedField ?: return false
            val method = symbols.fetchHomeFeedMethod ?: return false
            val trigger = symbols.hardRefreshTrigger ?: return false
            return try {
                val useCase = requireNotNull(field.get(stateHolder)) { "FetchHomeFeedUseCase unavailable" }
                val result = invokeSuspendBlocking(
                    receiver = useCase,
                    method = method,
                    args = arrayOf(trigger),
                    timeoutSeconds = REMOTE_FEED_TIMEOUT_SECONDS,
                )
                !symbols.isFailureResult(result)
            } catch (failure: Throwable) {
                Log.w(TAG, "Remote home-feed refresh failed (${(failure.cause ?: failure).javaClass.simpleName})")
                false
            }
        }

        override fun readHomeFeed(): Any? {
            return try {
                val contentUseCase = requireNotNull(symbols.getHomeFeedContentField.get(stateHolder)) {
                    "GetHomeFeedContentUseCase unavailable"
                }
                val flow = requireNotNull(symbols.getHomeFeedContentMethod.invoke(contentUseCase, true)) {
                    "HomeFeedContent flow returned null"
                }
                require(symbols.flowClass.isInstance(flow)) { "Unexpected HomeFeedContent flow type" }
                val feed = invokeSuspendBlocking(
                    receiver = null,
                    method = symbols.flowFirstMethod,
                    args = arrayOf(flow),
                    timeoutSeconds = FEED_FLOW_TIMEOUT_SECONDS,
                )
                feed?.takeIf { symbols.homeFeedContentClass.isInstance(it) }
            } catch (failure: Throwable) {
                Log.w(TAG, "HomeFeedContent flow read failed (${(failure.cause ?: failure).javaClass.simpleName})")
                null
            }
        }

        override fun extractPostIds(homeFeed: Any?): List<String> = symbols.extractPostIds(homeFeed)

        override fun hydratePosts(postIds: List<String>): Boolean {
            if (postIds.isEmpty()) return true
            return try {
                val fetchPosts = GalleryPostController.resolveKoinInstance(symbols.fetchPostsUseCaseClass, loader, versionName)
                val wrappedIds = symbols.wrapPostIds(postIds)
                val result = invokeSuspendBlocking(
                    receiver = fetchPosts,
                    method = symbols.fetchPostsMethod,
                    args = arrayOf(wrappedIds, symbols.fullHydrationSize),
                    timeoutSeconds = HYDRATE_POSTS_TIMEOUT_SECONDS,
                )
                !symbols.isFailureResult(result)
            } catch (failure: Throwable) {
                Log.w(TAG, "Post hydration batch failed (${(failure.cause ?: failure).javaClass.simpleName})")
                false
            }
        }

        override fun readCorePostFromRoom(postId: String): Any? {
            return try {
                invokeSuspendBlocking(
                    receiver = getCorePostUseCase,
                    method = symbols.getCorePostByIdMethod,
                    args = arrayOf(postId, true),
                    timeoutSeconds = ROOM_READ_TIMEOUT_SECONDS,
                )
            } catch (_: Throwable) {
                null
            }
        }

        override fun observeCorePostIfNeeded(postId: String, corePost: Any?) {
            if (corePost == null) return
            val existing = FeedPostMediaCache.get(postId)
            val alreadyReady = isPostArchiveReady(existing)
            val needsLocation = existing != null &&
                existing.location == null &&
                mediaSymbols?.corePostLocationSymbols?.hasLocationFieldValue(corePost) == true
            if (alreadyReady && !needsLocation) return
            mediaSymbols?.corePostLocationSymbols?.let { reader ->
                FeedPostMediaCache.captureCorePostModel(corePost, reader)
            }
            if (!alreadyReady) {
                FeedPostMediaCache.captureCorePost(corePost, mediaSymbols)
            }
        }

        override fun isPostReadyInCache(postId: String): Boolean =
            isPostArchiveReady(FeedPostMediaCache.get(postId))

        override fun needsLocationCheck(postId: String): Boolean =
            FeedPostMediaCache.get(postId)?.let { isPostArchiveReady(it) && it.location == null } == true

        private fun invokeSuspendBlocking(
            receiver: Any?,
            method: Method,
            args: Array<Any?>,
            timeoutSeconds: Long,
        ): Any? {
            val continuationParam = method.parameterTypes.last()
            val done = CountDownLatch(1)
            val resumed = AtomicReference<Any?>()
            val completed = AtomicBoolean(false)

            val callback = Proxy.newProxyInstance(
                symbols.continuationInterface.classLoader ?: loader,
                arrayOf(symbols.continuationInterface),
                InvocationHandler { proxy, invoked, invocationArgs ->
                    when {
                        invoked.parameterCount == 0 && invoked.returnType.isInstance(coroutineContext) -> coroutineContext
                        invoked.parameterCount == 1 && invoked.returnType == Void.TYPE -> {
                            if (completed.compareAndSet(false, true)) {
                                resumed.set(invocationArgs?.firstOrNull())
                                done.countDown()
                            }
                            null
                        }
                        invoked.declaringClass == Any::class.java && invoked.name == "toString" -> "BeFuckFeedSyncContinuation"
                        invoked.declaringClass == Any::class.java && invoked.name == "hashCode" -> System.identityHashCode(proxy)
                        invoked.declaringClass == Any::class.java && invoked.name == "equals" -> proxy === invocationArgs?.firstOrNull()
                        else -> primitiveDefault(invoked.returnType)
                    }
                },
            )

            val continuationArg = if (continuationParam.isInterface) {
                callback
            } else {
                symbols.newCoroutineBridge(callback, coroutineContext)
            }

            method.isAccessible = true
            val immediate = try {
                method.invoke(receiver, *(args + continuationArg))
            } catch (failure: InvocationTargetException) {
                throw failure.targetException ?: failure
            }

            val value = if (immediate?.toString() == "COROUTINE_SUSPENDED") {
                check(done.await(timeoutSeconds, TimeUnit.SECONDS)) { "Host coroutine timed out" }
                resumed.get()
            } else {
                immediate
            }
            if (symbols.resultSuccessClass?.isInstance(value) != true) {
                GalleryPostController.findCoroutineFailure(value)?.let { throw it }
            }
            return value
        }

        private fun createEmptyCoroutineContext(continuationInterface: Class<*>): Any {
            val contextType = continuationInterface.declaredMethods.single { it.parameterCount == 0 }.returnType
            return Proxy.newProxyInstance(
                contextType.classLoader ?: loader,
                arrayOf(contextType),
                InvocationHandler { proxy, m, args ->
                    when {
                        m.declaringClass == Any::class.java && m.name == "equals" -> proxy === args?.firstOrNull()
                        m.declaringClass == Any::class.java && m.name == "hashCode" -> System.identityHashCode(proxy)
                        m.declaringClass == Any::class.java && m.name == "toString" -> "BeFuckEmptyCoroutineContext"
                        m.parameterCount == 2 -> args!![0]
                        m.parameterCount == 1 && m.parameterTypes[0] == contextType -> args!![0]
                        m.parameterCount == 1 && m.returnType == contextType -> proxy
                        else -> primitiveDefault(m.returnType)
                    }
                },
            )
        }

        private fun primitiveDefault(type: Class<*>): Any? = when (type) {
            Boolean::class.javaPrimitiveType -> false
            Byte::class.javaPrimitiveType -> 0.toByte()
            Short::class.javaPrimitiveType -> 0.toShort()
            Int::class.javaPrimitiveType -> 0
            Long::class.javaPrimitiveType -> 0L
            Float::class.javaPrimitiveType -> 0f
            Double::class.javaPrimitiveType -> 0.0
            Char::class.javaPrimitiveType -> '\u0000'
            else -> null
        }
    }
}
