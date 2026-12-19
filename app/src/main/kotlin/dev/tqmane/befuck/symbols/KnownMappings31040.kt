package dev.tqmane.befuck.symbols

import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

internal object KnownMappings31040 : HostMappings("3.104.0", 3609504L) {
    override val classes = mapOf(
        HostClass.RealMojiMenuItem to "vvj",
        HostClass.DualViewImageSize to "z87",
        HostClass.HomeFeedItemEmitter to "ena",
        HostClass.EmptyList to "hp7",
        HostClass.MyRealMojiState to "tgf",
        HostClass.HomeGridTileContainer to "c7a",
        HostClass.Unit to "rip",
        HostClass.BeRealImageLoader to "bm1",
        HostClass.DualViewInteractions to "a97",
        HostClass.MyRealMojis to "ugf",
        HostClass.HomeGridClick to "q62",
        HostClass.RealMojiMenuAction to "o1k",
        HostClass.RealMojiMenuEntry to "p1k",
        HostClass.HomeFeedItem to "we8",
        HostClass.MediaFlipState to "a87",
        HostClass.HomeGridTile to "bsj",
        HostClass.DualViewPlayers to "ga7",
        HostClass.HomeFeed to "cja",
        HostClass.HomeFeedMapper to "xe8",
        HostClass.PostUploadScheduler to "re4",
        HostClass.BtsMedia to "l7i",
        HostClass.PullDownGridCard to "sgj",
        HostClass.CorePost to "ws5",
        HostClass.ResultSuccess to "ako",
        HostClass.GridCardIconAction to "hgj",
        HostClass.User to "zwp",
        HostClass.ImmutableListFactory to "iyh",
        HostClass.PostSender to "sqm",
        HostClass.SponsoredPost to "b6i",
        HostClass.RealMojis to "gai",
        HostClass.Function0 to "pp9",
        HostClass.KoinApplicationHolder to "wyb",
        HostClass.CoroutineStart to "fjb",
        HostClass.PostReactions to "d6i",
        HostClass.RealMojiViewerItem to "k1k",
        HostClass.PublishedPost to "ws5",
        HostClass.DualMediaRenderer to "l97",
        HostClass.CameraCountdown to "az7",
        HostClass.RealMojiSelection to "b2k",
        HostClass.Function1 to "tp9",
        HostClass.DualViewConfig to "n87",
        HostClass.PostFeedState to "g6i",
        HostClass.BlurredPostState to "gg8",
        HostClass.RegularPostState to "hg8",
        HostClass.MediaContainer to "ya0",
        HostClass.Function2 to "vp9",
        HostClass.LocationRepository to "cic",
        HostClass.PostViewState to "ig8",
        HostClass.FeedRefreshReason to "ozm",
        HostClass.ImmutableList to "snh",
        HostClass.FriendsOfFriendsItemEmitter to "t09",
        HostClass.TimelineBlurredCard to "d48",
        HostClass.CameraFacing to "l88",
        HostClass.HomeFeedPost to "jg8",
        HostClass.UnsentPostRepository to "su5",
        HostClass.RealMojiViewModel to "h2k",
        HostClass.Flow to "bw8",
        HostClass.CreatePostContinuation to "mcf",
        HostClass.StableImageLoader to "eao",
        HostClass.UnsentPost to "lkp",
        HostClass.HomeFeedContent to "lg8",
        HostClass.HomeGridBadge to "wrj",
        HostClass.PersistentList to "z5b",
        HostClass.FlowOperators to "nlr",
        HostClass.CameraViewModel to "vv2",
        HostClass.UploadFailure to "ss9",
        HostClass.Continuation to "vl5",
        HostClass.CurrentUserProvider to "zhf",
        HostClass.BeRealMedia to "pm1",
        HostClass.FeedBlurOptions to "qf8",
        HostClass.ContinuationImpl to "wl5",
        HostClass.HomeFeedStateHolder to "oyk",
        HostClass.SecondaryCameraOriginParser to "nzp",
        HostClass.PagerSnapLayoutInfo to "d4b",
        HostClass.CameraOriginParser to "ffp",
        HostClass.RealMojiRowState to "pjj",
        HostClass.PostRepository to "scf",
        HostClass.HomeGridTileRenderer to "a7a",
        HostClass.DualViewData to "y87",
        HostClass.ImageData to "gxn",
    )

    override val methods = mapOf(
        HostMethod.ImmutableListCopy to "C",
        HostMethod.KoinApplication to "B",
        HostMethod.FlowFirst to "v",
        HostMethod.SecondaryCameraOrigin to "t",
        HostMethod.CameraOrigin to "n",
        HostMethod.KoinResolve to "e",
        HostMethod.ComposeTraceBegin to "A",
    )

    override val postContentsArity = 6
    override val publishedPostIdField = "a"
    override val gridCardBlurArgument = 13
    override val gridCardClickReplacement: Pair<Int, Int>? = null
    override val gridClickBranch = 13
    override val mediaFlipBranch = 4
    override val mediaOrientationArgument = 10
    override val homeFeedPostFieldCount = 13

    override fun postMapSymbols(loader: ClassLoader) = PostMapMappings31040.resolve(loader)

    override fun feedSyncSymbols(loader: ClassLoader): FeedSyncSymbols? = FeedSyncSymbolResolver.resolveKnown(
        loader,
        FeedSyncSymbolResolver.KnownFeedSyncConfig(
            stateHolder = "oyk",
            fetchHomeFeedField = "a",
            fetchHomeFeedMethod = "a",
            getHomeFeedContentField = "b",
            getHomeFeedContentMethod = "a",
            homeFeedContent = "cja",
            itemsIdsField = "a",
            feedItem = "fd8",
            itemIdField = "a",
            itemTypeField = "b",
            itemSponsoredField = "c",
            fetchPostsUseCase = "hn8",
            fetchPostsMethod = "a",
            postId = "n6i",
            getCorePostById = "wu9",
            getCorePostByIdMethod = "a",
            flow = "bw8",
            flowOperators = "nlr",
            flowFirstMethod = "v",
            continuation = "vl5",
            coroutineBridge = "fjb",
            coroutineBridgeStateField = "r",
            resultSuccess = "ako",
            resultFailure = "y88",
        ),
    )

    override fun sponsoredFeedFields(loader: ClassLoader): List<Field> {
        val owner = Class.forName(className(HostClass.PostFeedState), false, loader)
        return listOf(
            owner.getDeclaredField("e").apply {
                require(type == Class.forName(className(HostClass.SponsoredPost), false, loader) && !Modifier.isStatic(modifiers))
                isAccessible = true
            },
        )
    }

    override fun smsRequestConstructor(loader: ClassLoader): Constructor<*>? =
        resolveSmsRequestConstructor(loader, "zol")

    override fun realMojiMenuClick(loader: ClassLoader): Method =
        Class.forName("bfi", false, loader).getDeclaredMethod("invoke", Any::class.java)

    override fun realMojiMenuItem(loader: ClassLoader, label: String, icon: Int?): Any =
        realMojiMenuItemWithIconBeforeAccessibility(loader, label, icon)

    override val requiresRuntimeRecovery = true
    override val signingCertificateSha256 = "Lv29c48/2ukB7LlurS17mx7m0s6rkRvfexo9+BLzz8Q="

    override val lifecycleBindings = listOf(
        LifecycleBinding("bereal.app.navigation.v2.ph.uXPwwMyeAxw", "xsEaTUQbEdacaiu",
            "bereal.app.BeRealApplication\$c2020060317", "onCreate", listOf("bereal.app.BeRealApplication")),
        LifecycleBinding("androidx.compose.runtime.composer.linkbuffer.changelist.vL.ZxzzwZDURYLQS", "STsBMLsUXrXK",
            "bereal.app.MainActivity\$c2020060317", "onCreate", listOf("bereal.app.MainActivity", "android.os.Bundle")),
        LifecycleBinding("io.adn.sdk.internal.domain.repository.Wlrq.UygMzrzScDKu", "uKRWnNsHVVmxrb",
            "bereal.app.MainActivity\$c2020060318", "onDestroy", listOf("bereal.app.MainActivity")),
        LifecycleBinding("io.adn.sdk.internal.domain.repository.Wlrq.UygMzrzScDKu", "bpmmOJkvWpYkXL",
            "bereal.app.MainActivity\$c2020060319", "onResume", listOf("bereal.app.MainActivity")),
        LifecycleBinding("io.adn.sdk.internal.domain.repository.Wlrq.UygMzrzScDKu", "VONpncUJF",
            "bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("io.adn.sdk.internal.domain.repository.Wlrq.UygMzrzScDKu", "GPPiejd",
            "bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("io.adn.sdk.internal.domain.repository.Wlrq.UygMzrzScDKu", "pSdHeOOINP",
            "com.google.android.gms.auth.api.signin.RevocationBoundService\$c2020060317",
            "onBind", listOf("com.google.android.gms.auth.api.signin.RevocationBoundService", "android.content.Intent"),
            returnType = "android.os.IBinder"),
        LifecycleBinding("androidx.compose.runtime.composer.linkbuffer.changelist.vL.ZxzzwZDURYLQS", "tMitxVaD",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.GenericIdpActivity", "android.os.Bundle")),
        LifecycleBinding("bereal.app.navigation.v2.ph.uXPwwMyeAxw", "QzvRVzf",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.GenericIdpActivity")),
        LifecycleBinding("io.adn.sdk.internal.domain.repository.Wlrq.UygMzrzScDKu", "KLyRNcJPEWDb",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.RecaptchaActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.compose.runtime.composer.linkbuffer.changelist.vL.ZxzzwZDURYLQS", "uRNIQV",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.RecaptchaActivity")),
    )

    override val hostPairIpProgram = HostPairIpProgram(
        assetEntry = "assets/wS7bQwAJCGIRVkNr",
        assetSha256 = "ee99493a8af2545a8427ca3908a0cca1b171c935ec099b03b5961314a7bc6f1b",
        dexOffset = 3660,
        dexLength = 29068,
        dexSha256 = "d2b1f2f8dd663bb30e0c2c1db93c854ced27ab7d110cdd8c4f1eb16b1592331e",
        stringPools = listOf(
            PairIpStringPool("androidx.camera.video.internal.Toy.WnPXCc", 239515, 334954),
            PairIpStringPool("androidx.compose.foundation.platform.DOx.bQQLoTTUc", 217185, 50190),
            PairIpStringPool("androidx.compose.foundation.text.contextmenu.qSH.osiTbcNS", 348750, 73739),
            PairIpStringPool("androidx.compose.material.navigation.lbLx.NmooLwU", 336207, 345250),
            PairIpStringPool("androidx.compose.ui.layout.WlMB.SQRixRZGjbUt", 177447, 353031),
            PairIpStringPool("androidx.compose.ui.scrollcapture.YnR.DAJVla", 156008, 38139),
            PairIpStringPool("androidx.core.database.sqlite.zmgO.MRZThHNdzTu", 356547, 70885),
            PairIpStringPool("androidx.credentials.internal.Tmh.DEMghtxvLPLKX", 342920, 151612),
            PairIpStringPool("androidx.credentials.playservices.controllers.CreatePublicKeyCredential.xIjo.ZYoLWCYER", 89198, 296874),
            PairIpStringPool("androidx.glance.appwidget.components.KQ.bZmcaCcBuiN", 144756, 274979),
            PairIpStringPool("androidx.media3.exoplayer.source.ads.McWe.XnziVULV", 36496, 242592),
            PairIpStringPool("androidx.media3.exoplayer.video.spherical.CzT.aIGCSUcmMNBzg", 316309, 167698),
            PairIpStringPool("androidx.savedstate.compose.tB.bYEjzwgiseu", 143538, 305760),
            PairIpStringPool("androidx.work.impl.utils.qU.nKoWkAZVnach", 337582, 79372),
            PairIpStringPool("bereal.app.features.sharing.ui.Lt.yXfPn", 312628, 374437),
            PairIpStringPool("bereal.app.features.streaks.ui.comeback.plv.qKCdWLRBj", 98981, 277924),
            PairIpStringPool("com.applovin.mediation.uauf.OshCcDnwOPh", 247900, 341050),
            PairIpStringPool("com.google.android.gms.ads.internal.client.beFf.BLTbA", 400141, 161314),
            PairIpStringPool("com.google.android.gms.common.sqlite.iE.AuWjmvANrAqrX", 274441, 416915),
            PairIpStringPool("com.google.android.play.core.hsdp.service.fp.vUFP", 35469, 59655),
            PairIpStringPool("com.google.firebase.OeRc.BhUnP", 142601, 225646),
            PairIpStringPool("com.iab.omid.library.voodooio.devicevolume.qkr.EEOCbydbiuezU", 165027, 310442),
            PairIpStringPool("com.inmobi.media.core.config.models.qeH.UBVmzZGnrB", 191891, 98629),
            PairIpStringPool("com.moloco.sdk.common_adapter_internal.rc.yBYqkziq", 230152, 299485),
            PairIpStringPool("com.moloco.sdk.internal.error.Bb.WqEgqwuriHvQf", 395040, 418262),
            PairIpStringPool("com.moloco.sdk.internal.services.analytics.tiM.vpch", 435537, 272776),
            PairIpStringPool("com.moloco.sdk.xenoss.sdkdevkit.android.adrenderer.internal.vast.model.Yj.VLWfFmvYE", 374127, 81767),
            PairIpStringPool("com.sourcepoint.mobile_core.utils.AVq.jOUnctvkoBJQ", 423795, 3232),
            PairIpStringPool("io.adn.sdk.internal.domain.usecase.gjEh.Hzfy", 236269, 149128),
            PairIpStringPool("net.pubnative.lite.sdk.interstitial.viewModel.Jq.lBegchyS", 85466, 176604),
            PairIpStringPool("okhttp3.internal.connection.jm.tHzdtfPYG", 242813, 408669),
            PairIpStringPool("okhttp3.internal.platform.yo.QJTIwF", 259698, 431555),
        ),
    )

    override fun repackagedStartupChecks(loader: ClassLoader): List<Method> =
        listOfNotNull(resolvePairIpLicenseCheck(loader))

    override fun resolveFeedAdSelector(loader: ClassLoader): Method? =
        resolveFeedAdSelector(loader, "ab8", "d", "br", "zp")

    override fun resolveNativeAdComposable(loader: ClassLoader): Method? = staticVoidMethod(
        loader,
        "p10",
        "a",
        "hjf",
        "pp9",
        "pp9",
        "pp9",
        "pp9",
        "pp9",
        "androidx.compose.ui.Modifier",
        "androidx.compose.ui.graphics.Shape",
        "androidx.compose.runtime.internal.ComposableLambdaImpl",
        "androidx.compose.runtime.Composer",
        "int",
        "int",
    )

    override fun resolveTimelineBlurredCardComposable(classLoader: ClassLoader): Method? = null

    override fun resolvePullDownGridCardComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "sgj",
        "b",
        "eao",
        "java.lang.String",
        "java.lang.String",
        "ya0",
        "y87",
        "d4b",
        "pp9",
        "pp9",
        "pp9",
        "tp9",
        "pjj",
        "hgj",
        "boolean",
        "boolean",
        "pp9",
        "boolean",
        "pp9",
        "boolean",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.Composer",
        "int",
    )

    override fun resolvePullDownGridMediaComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "l97",
        "a",
        "y87",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.State",
        "boolean",
        "n87",
        "ga7",
        "tp9",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "pp9",
        "tp9",
        "pp9",
        "tp9",
        "pp9",
        "tp9",
        "tp9",
        "boolean",
        "eao",
        "tp9",
        "tp9",
        "z87",
        "boolean",
        "android.graphics.Bitmap\$Config",
        "a97",
        "tp9",
        "pp9",
        "boolean",
        "boolean",
        "boolean",
        "pp9",
        "java.lang.String",
        "androidx.compose.runtime.Composer",
        "int",
        "int",
        "int",
        "int",
        "int",
        "int",
    )

    override fun mediaOrientationMethod(loader: ClassLoader): Method? = staticVoidMethod(
        loader,
        "l97",
        "b",
        "y87",
        "androidx.compose.ui.Modifier",
        "ga7",
        "v92",
        "tp9",
        "tp9",
        "pp9",
        "tp9",
        "tp9",
        "tp9",
        "boolean",
        "eao",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "boolean",
        "tp9",
        "tp9",
        "a97",
        "n87",
        "androidx.compose.runtime.State",
        "z87",
        "androidx.compose.runtime.State",
        "boolean",
        "pp9",
        "pp9",
        "android.graphics.Bitmap\$Config",
        "tp9",
        "pp9",
        "boolean",
        "boolean",
        "java.lang.String",
        "androidx.compose.runtime.Composer",
        "int",
        "int",
        "int",
        "int",
    )

    override fun uploadWorkerDiagnosticMethods(loader: ClassLoader): List<Method> =
        uploadWorkerClass(loader).declaredMethods.filter { method ->
            val p = method.parameterTypes
            (method.name == "h" || method.name == "i") &&
                ((p.size == 3 && p[0] == String::class.java && Throwable::class.java.isAssignableFrom(p[1]) &&
                    Map::class.java.isAssignableFrom(p[2])) ||
                    (p.size == 2 && p[0] == String::class.java && Throwable::class.java.isAssignableFrom(p[1])))
        }.onEach { it.isAccessible = true }

    override fun uploadWorkerStepMethod(loader: ClassLoader): Method? =
        uploadWorkerClass(loader).declaredMethods.firstOrNull { method ->
            val p = method.parameterTypes
            method.name == "l" && method.returnType == Any::class.java && p.size == 3 &&
                p[0] == Int::class.javaPrimitiveType && p[1] == String::class.java
        }?.apply { isAccessible = true }

    override fun officialPostObservationContract(loader: ClassLoader): OfficialPostObservationContract {
        val corePost = type(HostClass.CorePost, loader)
        val mediaModel = type(HostClass.BeRealMedia, loader)
        val createContinuation = type(HostClass.CreatePostContinuation, loader)
        val postRepository = type(HostClass.PostRepository, loader)
        val unsentRepository = type(HostClass.UnsentPostRepository, loader)
        val unsentPost = type(HostClass.UnsentPost, loader)
        return OfficialPostObservationContract(
            currentUserClass = type(HostClass.User, loader),
            mediaModelClass = mediaModel,
            mediaAspectRatioField = mediaModel.getDeclaredField("aspectRatio").apply { isAccessible = true },
            createContinuationClass = createContinuation,
            pendingCoreField = createContinuation.getDeclaredField("r").apply { isAccessible = true },
            publishMethods = postRepository.declaredMethods.filter { m ->
                m.name == "e" && m.parameterCount == 5 && m.parameterTypes[0] == corePost
            },
            unsentSaveMethods = unsentRepository.declaredMethods.filter { m ->
                m.name == "q" && m.parameterCount == 2 && m.parameterTypes[0] == unsentPost
            },
        )
    }

    override fun resolveCurrentUserProvider(classLoader: ClassLoader): Pair<Class<*>?, Method?> {
        return try {
            val provider = Class.forName(className(HostClass.CurrentUserProvider), false, classLoader)
            val method = provider.declaredMethods.singleOrNull { candidate ->
                candidate.name == "h" &&
                    candidate.returnType == Any::class.java &&
                    candidate.parameterCount == 1 &&
                    isContinuationContract(candidate.parameterTypes[0])
            }?.apply { isAccessible = true }
            provider to method
        } catch (_: Throwable) {
            null to null
        }
    }

    override fun feedPostBlurSwitchInvoke(loader: ClassLoader): Method? = runCatching {
        val switchClass = Class.forName("u6g", false, loader)
        val ownerField = switchClass.getDeclaredField("u")
        require(ownerField.type.name == "a7g" && !Modifier.isStatic(ownerField.modifiers))
        switchClass.getDeclaredMethod("invoke", Any::class.java, Any::class.java, Any::class.java).takeIf {
            it.returnType == Any::class.java && !Modifier.isStatic(it.modifiers)
        }?.apply { isAccessible = true }
    }.getOrNull()
}
