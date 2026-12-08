package dev.tqmane.befuck.download

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import dev.tqmane.befuck.BuildConfig
import dev.tqmane.befuck.archive.ArchiveAccounts
import dev.tqmane.befuck.symbols.FeedSyncSymbolResolver
import dev.tqmane.befuck.symbols.FeedSyncSymbols
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ProactiveFeedSyncTest {
    private enum class FakeFeedItemType { Post, DirectDeal }
    private enum class FakeHydrationSize { Small, Full }
    private enum class FakeHomeFeedTrigger { FirstCall, Polling, HardRefresh }

    private class FakeFeedItem(
        @JvmField val a: String,
        @JvmField val b: FakeFeedItemType,
        @JvmField val c: Boolean,
    )

    private class FakeHomeFeed(
        @JvmField val a: List<FakeFeedItem>,
    )

    private class FakePostId(@JvmField val a: String)
    private interface FakeFlow
    private interface FakeContinuation
    private class FakeBridge(@JvmField var r: Int)
    private open class FakeResultBase
    private class FakeResultSuccess(@JvmField val a: Any?) : FakeResultBase()
    private class FakeResultFailure(@JvmField val a: Any?) : FakeResultBase()
    private open class FakeOtherResultBase
    private class FakeOtherSuccess(@JvmField val a: Any?) : FakeOtherResultBase()
    private class FakeOtherFailure(@JvmField val a: Any?) : FakeOtherResultBase()
    private class FakeUseCase {
        fun fetchHomeFeed(trigger: FakeHomeFeedTrigger, cont: FakeContinuation): Any? = FakeResultSuccess(Unit)
        fun getContent(force: Boolean): FakeFlow = object : FakeFlow {}
        fun fetchPosts(ids: List<Any>, size: FakeHydrationSize, cont: FakeContinuation): Any? = FakeResultSuccess(Unit)
        fun getCorePost(id: String, light: Boolean, cont: FakeContinuation): Any? = null
        companion object {
            @JvmStatic fun flowFirst(flow: FakeFlow, cont: FakeContinuation): Any? = null
        }
    }
    private class FakeStateHolder(
        @JvmField val a: FakeUseCase,
        @JvmField val b: FakeUseCase,
    )

    private fun fakeSymbols(): FeedSyncSymbols = FeedSyncSymbols(
        stateHolderClass = FakeStateHolder::class.java,
        stateHolderUpdateMethod = null,
        fetchHomeFeedField = FakeStateHolder::class.java.getDeclaredField("a"),
        fetchHomeFeedMethod = FakeUseCase::class.java.getDeclaredMethod("fetchHomeFeed", FakeHomeFeedTrigger::class.java, FakeContinuation::class.java),
        hardRefreshTrigger = FakeHomeFeedTrigger.HardRefresh,
        getHomeFeedContentField = FakeStateHolder::class.java.getDeclaredField("b"),
        getHomeFeedContentMethod = FakeUseCase::class.java.getDeclaredMethod("getContent", Boolean::class.javaPrimitiveType),
        homeFeedContentClass = FakeHomeFeed::class.java,
        itemsIdsField = FakeHomeFeed::class.java.getDeclaredField("a"),
        feedItemClass = FakeFeedItem::class.java,
        itemIdField = FakeFeedItem::class.java.getDeclaredField("a"),
        itemTypeField = FakeFeedItem::class.java.getDeclaredField("b"),
        itemSponsoredField = FakeFeedItem::class.java.getDeclaredField("c"),
        fetchPostsUseCaseClass = FakeUseCase::class.java,
        fetchPostsMethod = FakeUseCase::class.java.getDeclaredMethod("fetchPosts", List::class.java, FakeHydrationSize::class.java, FakeContinuation::class.java),
        postIdConstructor = FakePostId::class.java.getDeclaredConstructor(String::class.java),
        fullHydrationSize = FakeHydrationSize.Full,
        getCorePostByIdClass = FakeUseCase::class.java,
        getCorePostByIdMethod = FakeUseCase::class.java.getDeclaredMethod("getCorePost", String::class.java, Boolean::class.javaPrimitiveType, FakeContinuation::class.java),
        flowClass = FakeFlow::class.java,
        flowFirstMethod = FakeUseCase::class.java.getDeclaredMethod("flowFirst", FakeFlow::class.java, FakeContinuation::class.java),
        continuationInterface = FakeContinuation::class.java,
        coroutineBridgeClass = FakeBridge::class.java,
        coroutineBridgeStateField = FakeBridge::class.java.getDeclaredField("r"),
        resultSuccessClass = FakeResultSuccess::class.java,
        resultFailureClass = FakeResultFailure::class.java,
    )

    private class RecordingGateway(
        var remoteFeedOk: Boolean = true,
        var feed: Any? = "feed",
        var postIds: List<String> = emptyList(),
        var hydrateOk: Boolean = true,
        val readyInCache: MutableSet<String> = linkedSetOf(),
        val roomPosts: MutableMap<String, Any> = linkedMapOf(),
        val hydratedRoomPosts: MutableMap<String, Any> = linkedMapOf(),
        val locationMissingIds: MutableSet<String> = linkedSetOf(),
        var onStep: ((String) -> Unit)? = null,
    ) : ProactiveFeedSync.Gateway {
        val events = mutableListOf<String>()
        val hydratedBatches = mutableListOf<List<String>>()
        val roomReadIds = mutableListOf<String>()
        val observedIds = mutableListOf<String>()

        override fun fetchRemoteHomeFeed(): Boolean {
            events += "fetchRemote"
            onStep?.invoke("fetchRemote")
            return remoteFeedOk
        }

        override fun readHomeFeed(): Any? {
            events += "readFeed"
            onStep?.invoke("readFeed")
            return feed
        }

        override fun extractPostIds(homeFeed: Any?): List<String> = postIds

        override fun hydratePosts(postIds: List<String>): Boolean {
            events += "hydrate:${postIds.joinToString(",")}"
            hydratedBatches += postIds
            if (hydrateOk) {
                for (id in postIds) {
                    hydratedRoomPosts[id]?.let { roomPosts[id] = it }
                }
            }
            onStep?.invoke("hydrate")
            return hydrateOk
        }

        override fun readCorePostFromRoom(postId: String): Any? {
            events += "room:$postId"
            roomReadIds += postId
            onStep?.invoke("room:$postId")
            return roomPosts[postId]
        }

        override fun observeCorePostIfNeeded(postId: String, corePost: Any?) {
            observedIds += postId
            readyInCache += postId
        }

        override fun isPostReadyInCache(postId: String): Boolean = postId in readyInCache

        override fun needsLocationCheck(postId: String): Boolean = postId in locationMissingIds
    }

    @Test fun extractPostIdsFiltersAdsSponsoredDraftsBlanksAndDuplicates() {
        val symbols = fakeSymbols()
        val feed = FakeHomeFeed(
            listOf(
                FakeFeedItem("post-1", FakeFeedItemType.Post, false),
                FakeFeedItem("ad-1", FakeFeedItemType.DirectDeal, false),
                FakeFeedItem("sponsored-1", FakeFeedItemType.Post, true),
                FakeFeedItem("berealLocal-draft", FakeFeedItemType.Post, false),
                FakeFeedItem("   ", FakeFeedItemType.Post, false),
                FakeFeedItem("post-2", FakeFeedItemType.Post, false),
                FakeFeedItem("post-1", FakeFeedItemType.Post, false),
            ),
        )
        assertEquals(listOf("post-1", "post-2"), symbols.extractPostIds(feed))
        assertTrue(symbols.extractPostIds(null).isEmpty())
        assertTrue(symbols.extractPostIds("wrong-type").isEmpty())
        assertFalse(symbols.isFailureResult(FakeResultSuccess(Unit)))
        assertTrue(symbols.isFailureResult(FakeResultFailure("network")))
        assertTrue(symbols.isFailureResult(IllegalStateException("boom")))
    }

    @Test fun foregroundSyncHydratesAllFriendsWithoutScrollingAndDeduplicatesWithinCooldown() {
        var now = 1_000L
        val scope = ArchiveAccounts.Scope("viewer-1", 1L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { now },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        // Mirror real Feed V2: unhydrated posts are absent from Room until hydratePosts populates Room.
        val gateway = RecordingGateway(
            postIds = listOf("post-1", "post-2", "post-3"),
            hydratedRoomPosts = linkedMapOf("post-1" to Any(), "post-2" to Any(), "post-3" to Any()),
        )

        val first = coordinator.execute(
            gateway = gateway,
            trigger = "feed_observed",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "preloaded",
        )
        assertTrue(first.success)
        assertEquals(3, first.feedPostCount)
        assertEquals(3, first.hydratedCount)
        assertEquals(3, first.roomReadCount)
        assertFalse("Foreground observed feed should not trigger remote hard refresh", "fetchRemote" in gateway.events)
        assertEquals(listOf(listOf("post-1", "post-2", "post-3")), gateway.hydratedBatches)
        assertEquals(listOf("post-1", "post-2", "post-3"), gateway.observedIds)

        // Second emission arrives 10s later with 1 newly added unhydrated friend post.
        now += 10_000L
        gateway.postIds = listOf("post-1", "post-2", "post-3", "post-4")
        gateway.hydratedRoomPosts["post-4"] = Any()
        gateway.hydratedBatches.clear()
        gateway.roomReadIds.clear()
        gateway.observedIds.clear()

        val second = coordinator.execute(
            gateway = gateway,
            trigger = "feed_observed",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "preloaded-2",
        )
        assertTrue(second.success)
        assertEquals(4, second.feedPostCount)
        assertEquals(1, second.hydratedCount)
        assertEquals(1, second.roomReadCount)
        assertEquals(listOf(listOf("post-4")), gateway.hydratedBatches)
        assertEquals(listOf("post-4"), gateway.observedIds)
    }

    @Test fun foregroundSyncSkipsNetworkHydrationForAlreadyArchivedAndAlreadyInRoomPosts() {
        val scope = ArchiveAccounts.Scope("viewer-1", 10L)
        // Fresh Coordinator simulates a cold app restart with an empty in-memory cooldown map.
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { 1_000L },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val gateway = RecordingGateway(
            postIds = listOf("post-archived", "post-in-room", "post-unhydrated"),
            readyInCache = linkedSetOf("post-archived"),
            roomPosts = linkedMapOf("post-in-room" to Any()),
            hydratedRoomPosts = linkedMapOf("post-unhydrated" to Any()),
        )

        val first = coordinator.execute(
            gateway = gateway,
            trigger = "foreground_resume",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "feed",
        )
        assertTrue(first.success)
        assertEquals(3, first.feedPostCount)
        assertEquals(1, first.hydratedCount)
        assertEquals(2, first.roomReadCount)
        assertEquals(listOf(listOf("post-unhydrated")), gateway.hydratedBatches)
        assertFalse("Already archived post should not be read from Room when location check is not needed", "post-archived" in gateway.roomReadIds)
        assertEquals(listOf("post-in-room", "post-unhydrated"), gateway.observedIds)

        // Subsequent cold start with all three posts already archived does zero network and zero Room reads.
        val coldRestartCoordinator = ProactiveFeedSync.Coordinator(
            clock = { 2_000L },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        gateway.hydratedBatches.clear()
        gateway.roomReadIds.clear()
        val second = coldRestartCoordinator.execute(
            gateway = gateway,
            trigger = "foreground_resume",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "feed",
        )
        assertTrue(second.success)
        assertEquals(0, second.hydratedCount)
        assertEquals(0, second.roomReadCount)
        assertTrue(gateway.hydratedBatches.isEmpty())
        assertTrue(gateway.roomReadIds.isEmpty())
    }

    @Test fun foregroundSyncChecksRoomOncePerProcessForArchivedPostsMissingLocation() {
        val scope = ArchiveAccounts.Scope("viewer-1", 11L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { 1_000L },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val gateway = RecordingGateway(
            postIds = listOf("post-with-loc", "post-no-loc"),
            readyInCache = linkedSetOf("post-with-loc", "post-no-loc"),
            roomPosts = linkedMapOf("post-with-loc" to Any(), "post-no-loc" to Any()),
            locationMissingIds = linkedSetOf("post-no-loc"),
        )

        val first = coordinator.execute(
            gateway = gateway,
            trigger = "foreground_resume",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "feed",
        )
        assertTrue(first.success)
        assertEquals(0, first.hydratedCount)
        assertEquals(1, first.roomReadCount)
        assertTrue(gateway.hydratedBatches.isEmpty())
        assertEquals(listOf("post-no-loc"), gateway.roomReadIds)

        // Second pass in the same process does not repeatedly re-read Room for the same post.
        gateway.roomReadIds.clear()
        val second = coordinator.execute(
            gateway = gateway,
            trigger = "feed_observed",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "feed",
        )
        assertTrue(second.success)
        assertEquals(0, second.hydratedCount)
        assertEquals(0, second.roomReadCount)
        assertTrue(gateway.roomReadIds.isEmpty())
    }

    @Test fun backgroundDailySyncRefreshesRemoteFeedAndForcesHydrationAndRoomReads() {
        var now = 1_000L
        val scope = ArchiveAccounts.Scope("viewer-1", 2L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { now },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val gateway = RecordingGateway(
            postIds = listOf("post-a", "post-b"),
            roomPosts = linkedMapOf("post-a" to Any(), "post-b" to Any()),
        )

        // Pre-warm foreground cooldown for post-a.
        assertTrue(
            coordinator.execute(
                gateway = gateway,
                trigger = "feed_observed",
                fetchRemoteFeed = false,
                forceHydrate = false,
                preloadedFeed = "preloaded",
            ).success,
        )
        gateway.events.clear()
        gateway.hydratedBatches.clear()
        gateway.roomReadIds.clear()

        // Background sync must still fetch remote feed, hydrate all IDs, and read all Room CorePosts.
        now += 5_000L
        val bg = coordinator.execute(
            gateway = gateway,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = scope,
        )
        assertTrue(bg.success)
        assertEquals(2, bg.feedPostCount)
        assertEquals(2, bg.hydratedCount)
        assertEquals(2, bg.roomReadCount)
        assertEquals(
            listOf("fetchRemote", "readFeed", "hydrate:post-a,post-b", "room:post-a", "room:post-b"),
            gateway.events,
        )
    }

    @Test fun backgroundSyncFailsClosedWhenRemoteRefreshFailsOrAccountChanges() {
        var currentScope = ArchiveAccounts.Scope("viewer-1", 3L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { 10_000L },
            scopeProvider = { currentScope },
            sleepBetweenReads = {},
        )
        val failedRemote = RecordingGateway(remoteFeedOk = false, postIds = listOf("post-1"))
        val remoteOutcome = coordinator.execute(
            gateway = failedRemote,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = currentScope,
        )
        assertFalse(remoteOutcome.success)
        assertEquals("remote_feed_failed", remoteOutcome.reason)
        assertTrue(failedRemote.hydratedBatches.isEmpty())

        // Account switch mid-sync during hydration must abort before Room reads.
        val switchingGateway = RecordingGateway(
            postIds = listOf("post-1", "post-2"),
            roomPosts = linkedMapOf("post-1" to Any(), "post-2" to Any()),
            onStep = { step ->
                if (step == "hydrate") {
                    currentScope = ArchiveAccounts.Scope("viewer-2", 4L)
                }
            },
        )
        val switchedOutcome = coordinator.execute(
            gateway = switchingGateway,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = ArchiveAccounts.Scope("viewer-1", 3L),
        )
        assertFalse(switchedOutcome.success)
        assertEquals("account_changed", switchedOutcome.reason)
        assertTrue(switchingGateway.roomReadIds.isEmpty())
    }

    @Test fun preAccountForegroundPostsAreTrackedForPostAccountRoomCatchup() {
        var scope = ArchiveAccounts.Scope(null, 0L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { 1_000L },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val gateway = RecordingGateway(
            postIds = listOf("post-early-1", "post-early-2"),
            roomPosts = linkedMapOf("post-early-1" to Any(), "post-early-2" to Any()),
        )
        val early = coordinator.execute(
            gateway = gateway,
            trigger = "feed_observed",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "early-feed",
        )
        assertTrue(early.success)

        // First proven login transitions null -> viewer-1 (gen + 1).
        scope = ArchiveAccounts.Scope("viewer-1", 1L)
        val pending = coordinator.consumePreAccountPostIds(scope)
        assertEquals(listOf("post-early-1", "post-early-2"), pending)
        assertTrue(coordinator.consumePreAccountPostIds(scope).isEmpty())
    }

    @Test fun missingRoomResultInNonemptyBatchReportsIncompleteAndRetriesOnNextSync() {
        var now = 1_000L
        val scope = ArchiveAccounts.Scope("viewer-1", 5L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { now },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val gateway = RecordingGateway(
            postIds = listOf("post-1", "post-2", "post-3"),
            roomPosts = linkedMapOf("post-1" to Any(), "post-3" to Any()),
        )

        val first = coordinator.execute(
            gateway = gateway,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = scope,
        )
        assertFalse(first.success)
        assertEquals("posts_missing_from_archive", first.reason)
        assertEquals(3, first.feedPostCount)
        assertEquals(3, first.hydratedCount)
        assertEquals(2, first.roomReadCount)
        assertEquals(1, first.missingCount)

        // The missing post must not stay suppressed by cooldown on a subsequent foreground sync.
        now += 5_000L
        gateway.hydratedRoomPosts["post-2"] = Any()
        gateway.hydratedBatches.clear()
        gateway.roomReadIds.clear()
        gateway.observedIds.clear()

        val retry = coordinator.execute(
            gateway = gateway,
            trigger = "feed_observed",
            fetchRemoteFeed = false,
            forceHydrate = false,
            preloadedFeed = "retry-feed",
        )
        assertTrue(retry.success)
        assertEquals(0, retry.missingCount)
        assertEquals(listOf(listOf("post-2")), gateway.hydratedBatches)
        assertEquals(listOf("post-2"), gateway.observedIds)
    }

    @Test fun exhaustingRoomReadBudgetReportsIncompleteWhenUnreadPostsRemainMissing() {
        var now = 10_000L
        val scope = ArchiveAccounts.Scope("viewer-1", 6L)
        val postIds = (1..40).map { "post-$it" }
        val roomPosts = postIds.associateWith { Any() }.toMutableMap()
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { now },
            scopeProvider = { scope },
            sleepBetweenReads = { now += 900L },
        )
        val gateway = RecordingGateway(
            postIds = postIds,
            roomPosts = roomPosts,
        )

        // 30_000ms budget / 900ms per step -> 34 reads complete before clock exceeds deadline on index 34.
        val outcome = coordinator.execute(
            gateway = gateway,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = scope,
        )
        assertFalse(outcome.success)
        assertEquals("room_read_budget_exhausted", outcome.reason)
        assertEquals(40, outcome.feedPostCount)
        assertEquals(40, outcome.hydratedCount)
        assertTrue("Expected partial Room reads before deadline", outcome.roomReadCount in 1 until 40)
        assertEquals(40 - outcome.roomReadCount, outcome.missingCount)
    }

    @Test fun postsAlreadyCapturedByOtherHooksDoNotCauseFalseFailureOnMissingRoomOrBudgetExhaustion() {
        var now = 10_000L
        val scope = ArchiveAccounts.Scope("viewer-1", 7L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { now },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )

        // Subcase 1: Room lookup returns null for post-2, but another capture hook already archived it.
        val missingRoomButArchived = RecordingGateway(
            postIds = listOf("post-1", "post-2"),
            roomPosts = linkedMapOf("post-1" to Any()),
            readyInCache = linkedSetOf("post-2"),
        )
        val outcome1 = coordinator.execute(
            gateway = missingRoomButArchived,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = scope,
        )
        assertTrue(outcome1.success)
        assertEquals(0, outcome1.missingCount)
        assertEquals(1, outcome1.roomReadCount)
        assertEquals(listOf("post-1", "post-2"), missingRoomButArchived.roomReadIds)

        // Subcase 2: Budget expires before visiting the remaining posts, which were already captured
        // by another hook (pre-existing or captured concurrently during the pass).
        val postIds = (1..10).map { "p-$it" }
        val budgetCoordinator = ProactiveFeedSync.Coordinator(
            clock = { now },
            scopeProvider = { scope },
            sleepBetweenReads = { now += 16_000L },
        )
        val capturedByOtherHook = RecordingGateway(
            postIds = postIds,
            roomPosts = linkedMapOf("p-1" to Any(), "p-2" to Any()),
            readyInCache = linkedSetOf("p-3", "p-4", "p-5", "p-6", "p-7", "p-8", "p-9"),
        )
        // Simulate another hook capturing p-10 asynchronously while p-2 is being read.
        capturedByOtherHook.onStep = { step ->
            if (step == "room:p-2") {
                capturedByOtherHook.readyInCache += "p-10"
            }
        }
        val outcome2 = budgetCoordinator.execute(
            gateway = capturedByOtherHook,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = scope,
        )
        assertTrue("Already-archived unread posts must not fail the run", outcome2.success)
        assertEquals(0, outcome2.missingCount)
        // Missing posts (p-1, p-2) were prioritized ahead of already-ready posts.
        assertEquals(listOf("p-1", "p-2"), capturedByOtherHook.roomReadIds.take(2))
    }

    @Test fun nonNullRoomResultThatNeverBecomesArchiveReadyReportsIncomplete() {
        val scope = ArchiveAccounts.Scope("viewer-1", 8L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { 1_000L },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val uncapturedGateway = object : ProactiveFeedSync.Gateway {
            override fun fetchRemoteHomeFeed(): Boolean = true
            override fun readHomeFeed(): Any? = "feed"
            override fun extractPostIds(homeFeed: Any?): List<String> = listOf("post-unusable")
            override fun hydratePosts(postIds: List<String>): Boolean = true
            override fun readCorePostFromRoom(postId: String): Any? = Any()
            override fun observeCorePostIfNeeded(postId: String, corePost: Any?) = Unit
            override fun isPostReadyInCache(postId: String): Boolean = false
        }
        val outcome = coordinator.execute(
            gateway = uncapturedGateway,
            trigger = "daily_sync",
            fetchRemoteFeed = true,
            forceHydrate = true,
            requiredScope = scope,
        )
        assertFalse(outcome.success)
        assertEquals("posts_missing_from_archive", outcome.reason)
        assertEquals(1, outcome.roomReadCount)
        assertEquals(1, outcome.missingCount)
    }

    @Test fun resolveResultPairDisambiguatesSharedSuperclassWhenMultipleSuccessClassesExist() {
        // Mirrors hosts where multiple unrelated classes use "Success(value=" in toString().
        val paired = FeedSyncSymbolResolver.resolveResultPair(
            successes = listOf(FakeResultSuccess::class.java, FakeOtherSuccess::class.java),
            failures = listOf(FakeResultFailure::class.java),
        )
        assertEquals(FakeResultSuccess::class.java to FakeResultFailure::class.java, paired)

        // Unique failure without matching success still preserves failure detection.
        val failureOnly = FeedSyncSymbolResolver.resolveResultPair(
            successes = emptyList(),
            failures = listOf(FakeResultFailure::class.java),
        )
        assertEquals(null to FakeResultFailure::class.java, failureOnly)

        // Two distinct complete Success/Failure hierarchies stay safely unresolved instead of guessing.
        val ambiguous = FeedSyncSymbolResolver.resolveResultPair(
            successes = listOf(FakeResultSuccess::class.java, FakeOtherSuccess::class.java),
            failures = listOf(FakeResultFailure::class.java, FakeOtherFailure::class.java),
        )
        assertEquals(null to null, ambiguous)
    }

    @Test fun feedSyncSymbolResolverIdentityStaysConsistentWhenBackgroundPassesNullModule() {
        val hostContext: Context = object : ContextWrapper(RuntimeEnvironment.getApplication()) {
            override fun getPackageName(): String = "com.bereal.ft"
        }
        val moduleApkA = File.createTempFile("befuck-mod-a-", ".apk").apply {
            writeBytes(byteArrayOf(5, 6, 7, 8))
            deleteOnExit()
        }
        val moduleApkB = File.createTempFile("befuck-mod-b-", ".apk").apply {
            writeBytes(byteArrayOf(5, 6, 7, 8, 9, 10))
            setLastModified(moduleApkA.lastModified() + 30_000L)
            deleteOnExit()
        }
        val moduleInfoA = ApplicationInfo().apply {
            packageName = BuildConfig.APPLICATION_ID
            sourceDir = moduleApkA.absolutePath
        }
        val moduleInfoB = ApplicationInfo().apply {
            packageName = BuildConfig.APPLICATION_ID
            sourceDir = moduleApkB.absolutePath
        }

        FeedSyncSymbolResolver.resetForTesting()
        try {
            val startupIdentity = FeedSyncSymbolResolver.resolveIdentity(hostContext, moduleInfoA, "3.103.0", 3607763L)
            FeedSyncSymbolResolver.clearCache()
            val backgroundIdentity = FeedSyncSymbolResolver.resolveIdentity(hostContext, null, "3.103.0", 3607763L)
            assertEquals(startupIdentity, backgroundIdentity)

            // Even after full reset or APK path/size/mtime change, the semantic identity stays identical.
            FeedSyncSymbolResolver.resetForTesting()
            assertEquals(startupIdentity, FeedSyncSymbolResolver.resolveIdentity(hostContext, null, "3.103.0", 3607763L))
            assertEquals(startupIdentity, FeedSyncSymbolResolver.resolveIdentity(hostContext, moduleInfoB, "3.103.0", 3607763L))
        } finally {
            FeedSyncSymbolResolver.resetForTesting()
        }
    }

    @Test fun feedSyncSymbolResolverRestoresPersistedUnavailableCacheWithoutRescanning() {
        val app = RuntimeEnvironment.getApplication()
        val hostContext: Context = object : ContextWrapper(app) {
            override fun getPackageName(): String = "com.bereal.ft"
            override fun getApplicationContext(): Context = this
        }
        val settings = app.getSharedPreferences("befuck_runtime", Context.MODE_PRIVATE)
        FeedSyncSymbolResolver.resetForTesting()
        settings.edit().clear().commit()
        try {
            val identity = FeedSyncSymbolResolver.resolveIdentity(hostContext, null, "99.0.0", 9900000L)
            settings.edit().putString(
                "reader:feed-sync",
                org.json.JSONObject()
                    .put("schema", 2)
                    .put("identity", identity)
                    .put("unavailable", true)
                    .toString(),
            ).commit()
            val logs = mutableListOf<String>()
            val resolved = FeedSyncSymbolResolver.resolve(
                host = hostContext,
                loader = javaClass.classLoader!!,
                module = null,
                versionName = "99.0.0",
                versionCode = 9900000L,
                logger = { logs += it },
            )
            assertNull(resolved)
            assertTrue("Expected persisted negative cache to skip DexKit scan without logging scan failure: $logs", logs.isEmpty())

            // In-memory negative cache stays active for the same identity even after prefs are removed, until clearCache().
            settings.edit().remove("reader:feed-sync").commit()
            val cachedNull = FeedSyncSymbolResolver.resolve(
                host = hostContext,
                loader = javaClass.classLoader!!,
                module = null,
                versionName = "99.0.0",
                versionCode = 9900000L,
                logger = { logs += it },
            )
            assertNull(cachedNull)
            assertTrue(logs.isEmpty())
        } finally {
            settings.edit().clear().commit()
            FeedSyncSymbolResolver.resetForTesting()
        }
    }

    @Test fun foregroundRequestQueuePreservesPreloadedFeedAndHasNoLostWakeup() {
        val queue = ProactiveFeedSync.ForegroundRequestQueue<String>()
        assertTrue(queue.enqueue("p1", "feed-1", "feed_observed"))
        // A null-feed resume must not overwrite the pending preloaded feed or trigger.
        assertFalse(queue.enqueue("p2", null, "foreground_resume"))

        val first = queue.pollNextOrFinish()
        assertNotNull(first)
        assertEquals("p2", first!!.payload)
        assertEquals("feed-1", first.preloadedFeed)
        assertEquals("feed_observed", first.trigger)

        // While still in-flight (before pollNextOrFinish returns null), a newer feed coalesces
        // and must be returned on the next poll without spawning a second worker or losing wakeup.
        assertFalse(queue.enqueue("p3", "feed-2", "feed_observed"))
        assertFalse(queue.enqueue("p4", "feed-3", "feed_observed"))
        val second = queue.pollNextOrFinish()
        assertNotNull(second)
        assertEquals("p4", second!!.payload)
        assertEquals("feed-3", second.preloadedFeed)
        assertEquals("feed_observed", second.trigger)

        // Draining to idle transitions inFlight=false atomically; next enqueue dispatches again.
        assertNull(queue.pollNextOrFinish())
        assertTrue(queue.enqueue("p5", null, "foreground_resume"))
        queue.releaseOnSubmitFailure()
        assertTrue(queue.enqueue("p6", null, "foreground_resume"))
        val afterRetry = queue.pollNextOrFinish()
        assertEquals("p6", afterRetry?.payload)
        assertNull(queue.pollNextOrFinish())
    }

    @Test fun postArchiveReadinessRequiresUsernameAndAnyMediaIncludingBtsOnly() {
        val item = FeedMediaItem("https://cdn.example/media.webp", "image/webp", 100, 100)
        assertFalse(ProactiveFeedSync.isPostArchiveReady(null))
        assertFalse(
            ProactiveFeedSync.isPostArchiveReady(
                FeedPostMedia("p1", null, null, null, null, capturedAtMillis = 1L, username = "alice"),
            ),
        )
        assertFalse(
            ProactiveFeedSync.isPostArchiveReady(
                FeedPostMedia("p2", null, null, item, null, capturedAtMillis = 1L, username = "   "),
            ),
        )
        assertTrue(
            ProactiveFeedSync.isPostArchiveReady(
                FeedPostMedia("p3", null, null, item, null, capturedAtMillis = 1L, username = "alice"),
            ),
        )
        assertTrue(
            ProactiveFeedSync.isPostArchiveReady(
                FeedPostMedia("p4", null, null, null, null, capturedAtMillis = 1L, username = "alice", bts = item),
            ),
        )
    }

    @Test fun explicitPostIdsAreDeduplicatedAndBlankEntriesFiltered() {
        val scope = ArchiveAccounts.Scope("viewer-1", 9L)
        val coordinator = ProactiveFeedSync.Coordinator(
            clock = { 1_000L },
            scopeProvider = { scope },
            sleepBetweenReads = {},
        )
        val gateway = RecordingGateway(
            roomPosts = linkedMapOf("post-1" to Any(), "post-2" to Any()),
        )
        val outcome = coordinator.execute(
            gateway = gateway,
            trigger = "account_catchup",
            fetchRemoteFeed = false,
            forceHydrate = false,
            explicitPostIds = listOf("post-1", "", "   ", "post-1", "post-2"),
            requiredScope = scope,
        )
        assertTrue(outcome.success)
        assertEquals(2, outcome.feedPostCount)
        assertEquals(listOf("post-1", "post-2"), gateway.roomReadIds)
    }
}
