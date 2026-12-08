package dev.tqmane.befuck.symbols

import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

internal object KnownMappings31030 : HostMappings("3.103.0", 3607763L) {
    override val classes = mapOf(
        HostClass.RealMojiMenuItem to "ynj",
        HostClass.DualViewImageSize to "c77",
        HostClass.HomeFeedItemEmitter to "pka",
        HostClass.EmptyList to "kn7",
        HostClass.MyRealMojiState to "iaf",
        HostClass.HomeGridTileContainer to "p4a",
        HostClass.Unit to "z1p",
        HostClass.BeRealImageLoader to "wk1",
        HostClass.DualViewInteractions to "d77",
        HostClass.MyRealMojis to "jaf",
        HostClass.HomeGridClick to "f52",
        HostClass.RealMojiMenuAction to "otj",
        HostClass.RealMojiMenuEntry to "ptj",
        HostClass.HomeFeedItem to "xc8",
        HostClass.MediaFlipState to "d67",
        HostClass.HomeGridTile to "ekj",
        HostClass.DualViewPlayers to "j87",
        HostClass.HomeFeed to "pga",
        HostClass.HomeFeedMapper to "yc8",
        HostClass.PostUploadScheduler to "xc4",
        HostClass.BtsMedia to "t0i",
        HostClass.PullDownGridCard to "u8j",
        HostClass.CorePost to "yq5",
        HostClass.ResultSuccess to "i3o",
        HostClass.GridCardIconAction to "j8j",
        HostClass.User to "fgp",
        HostClass.ImmutableListFactory to "gsf",
        HostClass.PostSender to "gam",
        HostClass.SponsoredPost to "hzh",
        HostClass.RealMojis to "p3i",
        HostClass.Function0 to "jn9",
        HostClass.KoinApplicationHolder to "qvb",
        HostClass.CoroutineStart to "jgb",
        HostClass.PostReactions to "jzh",
        HostClass.RealMojiViewerItem to "ktj",
        HostClass.PublishedPost to "yq5",
        HostClass.DualMediaRenderer to "o77",
        HostClass.CameraCountdown to "hx7",
        HostClass.RealMojiSelection to "auj",
        HostClass.Function1 to "nn9",
        HostClass.DualViewConfig to "q67",
        HostClass.PostFeedState to "mzh",
        HostClass.BlurredPostState to "ge8",
        HostClass.RegularPostState to "he8",
        HostClass.MediaContainer to "dp",
        HostClass.Function2 to "pn9",
        HostClass.LocationRepository to "rec",
        HostClass.PostViewState to "ie8",
        HostClass.FeedRefreshReason to "cjm",
        HostClass.ImmutableList to "ygh",
        HostClass.FriendsOfFriendsItemEmitter to "ny8",
        HostClass.TimelineBlurredCard to "i28",
        HostClass.CameraFacing to "p68",
        HostClass.HomeFeedPost to "je8",
        HostClass.UnsentPostRepository to "vs5",
        HostClass.RealMojiViewModel to "guj",
        HostClass.Flow to "vt8",
        HostClass.CreatePostContinuation to "f6f",
        HostClass.StableImageLoader to "ntn",
        HostClass.UnsentPost to "s3p",
        HostClass.HomeFeedContent to "le8",
        HostClass.HomeGridBadge to "yjj",
        HostClass.PersistentList to "e3b",
        HostClass.FlowOperators to "p3q",
        HostClass.CameraViewModel to "ku2",
        HostClass.UploadFailure to "mq9",
        HostClass.Continuation to "zj5",
        HostClass.CurrentUserProvider to "nbf",
        HostClass.BeRealMedia to "kl1",
        HostClass.FeedBlurOptions to "rd8",
        HostClass.ContinuationImpl to "ak5",
        HostClass.HomeFeedStateHolder to "wik",
        HostClass.SecondaryCameraOriginParser to "qro",
        HostClass.PagerSnapLayoutInfo to "i1b",
        HostClass.CameraOriginParser to "ito",
        HostClass.RealMojiRowState to "qbj",
        HostClass.PostRepository to "l6f",
        HostClass.HomeGridTileRenderer to "n4a",
        HostClass.DualViewData to "b77",
        HostClass.ImageData to "ngn",
    )

    override val methods = mapOf(
        HostMethod.ImmutableListCopy to "P",
        HostMethod.KoinApplication to "B",
        HostMethod.FlowFirst to "u",
        HostMethod.SecondaryCameraOrigin to "i",
        HostMethod.CameraOrigin to "r",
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

    override fun postMapSymbols(loader: ClassLoader) = PostMapMappings31030.resolve(loader)

    override fun feedSyncSymbols(loader: ClassLoader): FeedSyncSymbols? = FeedSyncSymbolResolver.resolveKnown(
        loader,
        FeedSyncSymbolResolver.KnownFeedSyncConfig(
            stateHolder = "wik",
            fetchHomeFeedField = "a",
            fetchHomeFeedMethod = "a",
            getHomeFeedContentField = "b",
            getHomeFeedContentMethod = "a",
            homeFeedContent = "pga",
            itemsIdsField = "a",
            feedItem = "jb8",
            itemIdField = "a",
            itemTypeField = "b",
            itemSponsoredField = "c",
            fetchPostsUseCase = "dl8",
            fetchPostsMethod = "a",
            postId = "tzh",
            getCorePostById = "ps9",
            getCorePostByIdMethod = "a",
            flow = "vt8",
            flowOperators = "p3q",
            flowFirstMethod = "u",
            continuation = "zj5",
            coroutineBridge = "jgb",
            coroutineBridgeStateField = "r",
            resultSuccess = "i3o",
            resultFailure = "c78",
        ),
    )

    override fun sponsoredFeedFields(loader: ClassLoader): List<Field> {
        val owner = Class.forName(className(HostClass.PostFeedState), false, loader)
        // 3.103.0 removed realSponsoredPostUiState from PostFeedListViewState; e = sponsoredUiModel.
        return listOf(
            owner.getDeclaredField("e").apply {
                require(type == Class.forName(className(HostClass.SponsoredPost), false, loader) && !Modifier.isStatic(modifiers))
                isAccessible = true
            },
        )
    }

    override fun smsRequestConstructor(loader: ClassLoader): Constructor<*>? =
        resolveSmsRequestConstructor(loader, "e9l")

    override fun realMojiMenuClick(loader: ClassLoader): Method =
        Class.forName("psi", false, loader).getDeclaredMethod("invoke", Any::class.java)

    override fun realMojiMenuItem(loader: ClassLoader, label: String, icon: Int?): Any =
        realMojiMenuItemWithIconBeforeAccessibility(loader, label, icon)

    override val requiresRuntimeRecovery = true
    override val signingCertificateSha256 = "Lv29c48/2ukB7LlurS17mx7m0s6rkRvfexo9+BLzz8Q="

    override val lifecycleBindings = listOf(
        LifecycleBinding("androidx.annotation.experimental.Ijdc.wSxVCoydAy", "EgII",
            "bereal.app.BeRealApplication\$c2020060317", "onCreate", listOf("bereal.app.BeRealApplication")),
        LifecycleBinding("com.yoti.mobile.android.liveness.zoom.view.capture.model.GmkR.qWtSpvpG", "YsXB",
            "bereal.app.MainActivity\$c2020060317", "onCreate", listOf("bereal.app.MainActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.annotation.experimental.Ijdc.wSxVCoydAy", "rzEau",
            "bereal.app.MainActivity\$c2020060318", "onDestroy", listOf("bereal.app.MainActivity")),
        LifecycleBinding("com.yoti.mobile.android.liveness.zoom.view.capture.model.GmkR.qWtSpvpG", "NhtsLSWG",
            "bereal.app.MainActivity\$c2020060319", "onResume", listOf("bereal.app.MainActivity")),
        LifecycleBinding("com.yoti.mobile.android.liveness.data.OPN.GvtqOie", "UIImOolovrKfv",
            "bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.annotation.experimental.Ijdc.wSxVCoydAy", "TPeGkyLuvYo",
            "bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.annotation.experimental.Ijdc.wSxVCoydAy", "MpQxFj",
            "com.google.android.gms.auth.api.signin.RevocationBoundService\$c2020060317",
            "onBind", listOf("com.google.android.gms.auth.api.signin.RevocationBoundService", "android.content.Intent"),
            returnType = "android.os.IBinder"),
        LifecycleBinding("com.applovin.impl.GdqB.AWHtmoCP", "nvzStBXr",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.GenericIdpActivity", "android.os.Bundle")),
        LifecycleBinding("com.yoti.mobile.android.liveness.data.OPN.GvtqOie", "KhCnFmMeOVyT",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.GenericIdpActivity")),
        LifecycleBinding("androidx.annotation.experimental.Ijdc.wSxVCoydAy", "Owocqwf",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.RecaptchaActivity", "android.os.Bundle")),
        LifecycleBinding("com.yoti.mobile.android.liveness.data.OPN.GvtqOie", "nOZwRACyIAXjY",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.RecaptchaActivity")),
    )

    override val hostPairIpProgram = HostPairIpProgram(
        assetEntry = "assets/80EuGA3ElSewZ3c6",
        assetSha256 = "199f41a70a29fb8eecf3f1816517cf03e9d468398d1a4b10d209df20b7799447",
        dexOffset = 251198,
        dexLength = 29072,
        dexSha256 = "da0b48cd6290fd81d81a7d334ec0b7822a8a5ec617c96820e821bf8ea10ce33c",
        stringPools = listOf(
            PairIpStringPool("androidx.appcompat.graphics.drawable.TwdJ.MXUv", 391823, 298096),
            PairIpStringPool("androidx.browser.browseractions.pz.zUCVhahGRiHS", 330321, 315293),
            PairIpStringPool("androidx.camera.core.RmL.glWwBKitbQEP", 232226, 62488),
            PairIpStringPool("androidx.camera.core.featuregroup.impl.resolver.oZ.uKAT", 73630, 372314),
            PairIpStringPool("androidx.compose.ui.draganddrop.IOru.TckQrQeKxQPcV", 141652, 325272),
            PairIpStringPool("androidx.compose.ui.geometry.FED.UIoNDIAdD", 375448, 329797),
            PairIpStringPool("androidx.compose.ui.text.font.DvQ.xfOaFRVdxl", 54302, 205259),
            PairIpStringPool("androidx.credentials.internal.Yi.uxrAmFIQrNEGV", 228199, 41693),
            PairIpStringPool("androidx.lifecycle.serialization.XUO.uhKIU", 225448, 405823),
            PairIpStringPool("androidx.media3.muxer.qu.sJCmvWVEeyR", 112737, 392193),
            PairIpStringPool("androidx.navigation.ui.Ge.CIBXnPhkjnPZv", 303677, 8459),
            PairIpStringPool("androidx.window.area.utils.SbTC.ApaVHXUw", 391111, 369676),
            PairIpStringPool("bereal.app.profile.ui.v4.onboarding.nav.zlD.LCGUiek", 332500, 337934),
            PairIpStringPool("com.adjust.sdk.velH.hrrEDveDClAu", 158560, 34769),
            PairIpStringPool("com.google.android.exoplayer2.source.UYq.IyWSH", 322667, 337041),
            PairIpStringPool("com.google.android.exoplayer2.video.Qa.hVQbgTJcpC", 313791, 324834),
            PairIpStringPool("com.google.android.gms.internal.auth-api.Tnbp.fkFRSsM", 29577, 115800),
            PairIpStringPool("com.google.android.material.card.eM.rLxXDnnVETFnv", 217237, 121404),
            PairIpStringPool("com.iab.omid.library.pubmatic.processor.xmyV.CVxMuJVAyO", 302398, 75391),
            PairIpStringPool("com.moloco.sdk.xenoss.sdkdevkit.android.adrenderer.internal.templates.renderer.events.handlers.bfxh.KSLI", 343447, 366196),
            PairIpStringPool("com.shakebugs.shake.internal.utils.qph.qCOfhDfK", 101147, 41328),
            PairIpStringPool("com.shakebugs.shake.theme.FGn.zGFUaKFCgRUADm", 353442, 43891),
            PairIpStringPool("com.yoti.mobile.android.remote.debug.kDO.EtPLY", 199266, 158285),
            PairIpStringPool("com.yoti.mobile.android.yotidocs.common.di.xrlk.xdZn", 189195, 210721),
            PairIpStringPool("com.yoti.mobile.android.yotidocs.common.test.aC.yAtIPCSZKanaX", 205465, 175330),
            PairIpStringPool("com.yoti.mobile.android.yotisdkcore.core.domain.QX.YOQJcGGO", 307348, 340599),
            PairIpStringPool("com.yoti.mobile.android.yotisdkcore.validity_checks.data.model.pYWi.jKVvKoynjL", 7185, 402403),
            PairIpStringPool("net.pubnative.lite.sdk.contentinfo.listeners.rCL.FMFXB", 348988, 361599),
            PairIpStringPool("net.pubnative.lite.sdk.vpaid.protocol.CAJ.CVRQFyFlyS", 342268, 107038),
            PairIpStringPool("org.mp4parser.boxes.dolby.inQ.OpJHH", 127678, 285399),
            PairIpStringPool("org.mp4parser.boxes.microsoft.contentprotection.mr.ZXViKbFFKdODp", 147524, 356121),
            PairIpStringPool("zendesk.support.suas.Yf.UzUOkstjobt", 48899, 393740),
        ),
    )

    override fun repackagedStartupChecks(loader: ClassLoader): List<Method> =
        listOfNotNull(resolvePairIpLicenseCheck(loader))

    override fun resolveFeedAdSelector(loader: ClassLoader): Method? =
        resolveFeedAdSelector(loader, "e98", "d", "tq", "rp")

    override fun resolveNativeAdComposable(loader: ClassLoader): Method? = staticVoidMethod(
        loader,
        "f10",
        "a",
        "wcf",
        "jn9",
        "jn9",
        "jn9",
        "jn9",
        "jn9",
        "androidx.compose.ui.Modifier",
        "androidx.compose.ui.graphics.Shape",
        "androidx.compose.runtime.internal.ComposableLambdaImpl",
        "androidx.compose.runtime.Composer",
        "int",
        "int",
    )

    // The timeline no longer has the old canBlur argument; media hooks handle its content.
    override fun resolveTimelineBlurredCardComposable(classLoader: ClassLoader): Method? = null

    override fun resolvePullDownGridCardComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "u8j",
        "b",
        "ntn",
        "java.lang.String",
        "java.lang.String",
        "dp",
        "b77",
        "i1b",
        "jn9",
        "jn9",
        "jn9",
        "nn9",
        "qbj",
        "j8j",
        "boolean",
        "boolean",
        "jn9",
        "boolean",
        "jn9",
        "boolean",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.Composer",
        "int",
    )

    override fun resolvePullDownGridMediaComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "o77",
        "a",
        "b77",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.State",
        "boolean",
        "q67",
        "j87",
        "nn9",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "jn9",
        "nn9",
        "jn9",
        "nn9",
        "jn9",
        "nn9",
        "nn9",
        "boolean",
        "ntn",
        "nn9",
        "nn9",
        "c77",
        "boolean",
        "android.graphics.Bitmap\$Config",
        "d77",
        "nn9",
        "jn9",
        "boolean",
        "boolean",
        "boolean",
        "jn9",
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
        "o77",
        "b",
        "b77",
        "androidx.compose.ui.Modifier",
        "j87",
        "k82",
        "nn9",
        "nn9",
        "jn9",
        "nn9",
        "nn9",
        "nn9",
        "boolean",
        "ntn",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "boolean",
        "nn9",
        "nn9",
        "d77",
        "q67",
        "androidx.compose.runtime.State",
        "c77",
        "androidx.compose.runtime.State",
        "boolean",
        "jn9",
        "jn9",
        "android.graphics.Bitmap\$Config",
        "nn9",
        "jn9",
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
        val switchClass = Class.forName("j0g", false, loader)
        val ownerField = switchClass.getDeclaredField("u")
        require(ownerField.type.name == "o0g" && !Modifier.isStatic(ownerField.modifiers))
        switchClass.getDeclaredMethod("invoke", Any::class.java, Any::class.java, Any::class.java).takeIf {
            it.returnType == Any::class.java && !Modifier.isStatic(it.modifiers)
        }?.apply { isAccessible = true }
    }.getOrNull()
}
