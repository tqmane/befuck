package dev.tqmane.befuck.symbols

import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

internal object KnownMappings31051 : HostMappings("3.105.1", 3611068L) {
    override val classes = mapOf(
        HostClass.RealMojiMenuItem to "ssj",
        HostClass.DualViewImageSize to "y77",
        HostClass.HomeFeedItemEmitter to "sla",
        HostClass.EmptyList to "fo7",
        HostClass.MyRealMojiState to "tdf",
        HostClass.HomeGridTileContainer to "p5a",
        HostClass.Unit to "vep",
        HostClass.BeRealImageLoader to "l6o",
        HostClass.DualViewInteractions to "z77",
        HostClass.MyRealMojis to "udf",
        HostClass.HomeGridClick to "g72",
        HostClass.RealMojiMenuAction to "lyj",
        HostClass.RealMojiMenuEntry to "myj",
        HostClass.HomeFeedItem to "rd8",
        HostClass.MediaFlipState to "fjj",
        HostClass.HomeGridTile to "yoj",
        HostClass.DualViewPlayers to "f97",
        HostClass.HomeFeed to "rha",
        HostClass.HomeFeedMapper to "sd8",
        HostClass.PostUploadScheduler to "re4",
        HostClass.BtsMedia to "d4i",
        HostClass.PullDownGridCard to "ndj",
        HostClass.CorePost to "is5",
        HostClass.ResultSuccess to "bgo",
        HostClass.GridCardIconAction to "bdj",
        HostClass.User to "xsp",
        HostClass.ImmutableListFactory to "ugb",
        HostClass.PostSender to "pnm",
        HostClass.SponsoredPost to "t2i",
        HostClass.RealMojis to "y6i",
        HostClass.Function0 to "yn9",
        HostClass.KoinApplicationHolder to "xvb",
        HostClass.CoroutineStart to "xgb",
        HostClass.PostReactions to "v2i",
        HostClass.RealMojiViewerItem to "hyj",
        HostClass.PublishedPost to "is5",
        HostClass.DualMediaRenderer to "k87",
        HostClass.CameraCountdown to "ay7",
        HostClass.RealMojiSelection to "yyj",
        HostClass.Function1 to "co9",
        HostClass.DualViewConfig to "m77",
        HostClass.PostFeedState to "y2i",
        HostClass.BlurredPostState to "bf8",
        HostClass.RegularPostState to "cf8",
        HostClass.MediaContainer to "yrr",
        HostClass.Function2 to "eo9",
        HostClass.LocationRepository to "yec",
        HostClass.PostViewState to "df8",
        HostClass.FeedRefreshReason to "jwm",
        HostClass.ImmutableList to "ikh",
        HostClass.FriendsOfFriendsItemEmitter to "bz8",
        HostClass.TimelineBlurredCard to "y28",
        HostClass.CameraFacing to "f78",
        HostClass.HomeFeedPost to "ef8",
        HostClass.UnsentPostRepository to "yl7",
        HostClass.RealMojiViewModel to "ezj",
        HostClass.Flow to "ju8",
        HostClass.CreatePostContinuation to "n9f",
        HostClass.StableImageLoader to "k6o",
        HostClass.UnsentPost to "jgp",
        HostClass.HomeFeedContent to "gf8",
        HostClass.HomeGridBadge to "toj",
        HostClass.PersistentList to "u3b",
        HostClass.FlowOperators to "y5p",
        HostClass.CameraViewModel to "hw2",
        HostClass.UploadFailure to "CompressionTooBigException",
        HostClass.Continuation to "il5",
        HostClass.CurrentUserProvider to "lx9",
        HostClass.BeRealMedia to "gn1",
        HostClass.FeedBlurOptions to "le8",
        HostClass.ContinuationImpl to "jl5",
        HostClass.HomeFeedStateHolder to "svk",
        HostClass.SecondaryCameraOriginParser to "kin",
        HostClass.PagerSnapLayoutInfo to "y1b",
        HostClass.CameraOriginParser to "v7o",
        HostClass.RealMojiRowState to "kgj",
        HostClass.PostRepository to "t9f",
        HostClass.HomeGridTileRenderer to "n5a",
        HostClass.DualViewData to "x77",
        HostClass.ImageData to "ttn",
    )

    override val methods = mapOf(
        HostMethod.ImmutableListCopy to "G",
        HostMethod.KoinApplication to "B",
        HostMethod.FlowFirst to "x",
        HostMethod.SecondaryCameraOrigin to "c0",
        HostMethod.CameraOrigin to "Q",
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

    override fun postMapSymbols(loader: ClassLoader) = PostMapMappings31051.resolve(loader)

    override fun feedSyncSymbols(loader: ClassLoader): FeedSyncSymbols? = FeedSyncSymbolResolver.resolveKnown(
        loader,
        FeedSyncSymbolResolver.KnownFeedSyncConfig(
            stateHolder = "svk",
            fetchHomeFeedField = "a",
            fetchHomeFeedMethod = "a",
            getHomeFeedContentField = "b",
            getHomeFeedContentMethod = "a",
            homeFeedContent = "rha",
            itemsIdsField = "a",
            feedItem = "ac8",
            itemIdField = "a",
            itemTypeField = "b",
            itemSponsoredField = "c",
            fetchPostsUseCase = "yl8",
            fetchPostsMethod = "a",
            postId = "f3i",
            getCorePostById = "ys9",
            getCorePostByIdMethod = "a",
            flow = "ju8",
            flowOperators = "y5p",
            flowFirstMethod = "x",
            continuation = "il5",
            coroutineBridge = "xgb",
            coroutineBridgeStateField = "r",
            resultSuccess = "bgo",
            resultFailure = "r78",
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
        resolveSmsRequestConstructor(loader, "anl")

    override fun realMojiMenuClick(loader: ClassLoader): Method =
        Class.forName("fgh", false, loader).getDeclaredMethod("invoke", Any::class.java)

    override fun realMojiMenuItem(loader: ClassLoader, label: String, icon: Int?): Any =
        realMojiMenuItemWithIconBeforeAccessibility(loader, label, icon)

    override val requiresRuntimeRecovery = true
    override val signingCertificateSha256 = "Lv29c48/2ukB7LlurS17mx7m0s6rkRvfexo9+BLzz8Q="

    override val lifecycleBindings = listOf(
        LifecycleBinding("androidx.compose.runtime.external.kotlinx.collections.immutable.implementations.immutableList.Hwnv.LNGzQWntmFiws", "guCLtrsVPPdF",
            "bereal.app.MainActivity\$c2020060318", "onDestroy", listOf("bereal.app.MainActivity")),
        LifecycleBinding("androidx.compose.ui.text.input.Ln.AyfirbJarIi", "CecDSlNuwHGFLz",
            "bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.compose.ui.text.input.Ln.AyfirbJarIi", "DaeqoTjR",
            "bereal.app.MainActivity\$c2020060317", "onCreate", listOf("bereal.app.MainActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.compose.ui.text.input.Ln.AyfirbJarIi", "yTAuVVILShEntig",
            "bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.lifecycle.process.dJAM.dEFoFSs", "AzCb",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.GenericIdpActivity")),
        LifecycleBinding("androidx.lifecycle.process.dJAM.dEFoFSs", "SEvs",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.RecaptchaActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.lifecycle.process.dJAM.dEFoFSs", "pwVobxtOcSlN",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.RecaptchaActivity")),
        LifecycleBinding("androidx.lifecycle.process.dJAM.dEFoFSs", "uRXCl",
            "bereal.app.BeRealApplication\$c2020060317", "onCreate", listOf("bereal.app.BeRealApplication")),
        LifecycleBinding("androidx.lifecycle.process.dJAM.dEFoFSs", "xlE",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.GenericIdpActivity", "android.os.Bundle")),
        LifecycleBinding("kotlinx.serialization.encoding.sNm.ejuW", "AzWNbzJq",
            "com.google.android.gms.auth.api.signin.RevocationBoundService\$c2020060317",
            "onBind", listOf("com.google.android.gms.auth.api.signin.RevocationBoundService", "android.content.Intent"),
            returnType = "android.os.IBinder"),
        LifecycleBinding("kotlinx.serialization.encoding.sNm.ejuW", "KPvwx",
            "bereal.app.MainActivity\$c2020060319", "onResume", listOf("bereal.app.MainActivity")),
    )

    override val hostPairIpProgram = HostPairIpProgram(
        assetEntry = "assets/OG4ah1mfsjZgXcvW",
        assetSha256 = "fba90cca5403bf8960d4fbb0aac9ce71456198dc8859851bd35705f63758089c",
        dexOffset = 286335,
        dexLength = 29284,
        dexSha256 = "39d5961d6af7068afe597ae02bc48eae6f0bf8f876dad47fb9874f8a76f18edd",
        stringPools = listOf(
            PairIpStringPool("androidx.compose.animation.core.EOHQ.DhpxoyKvYzt", 135489, 156202),
            PairIpStringPool("androidx.compose.animation.internal.DuUs.hEJlZfBt", 271413, 2828),
            PairIpStringPool("androidx.compose.foundation.internal.fWM.pnOcdAvwhPrLI", 254552, 332793),
            PairIpStringPool("androidx.compose.foundation.text.contextmenu.modifier.Gptg.LMzJdMYfZTl", 51804, 369028),
            PairIpStringPool("androidx.core.splashscreen.ttmc.HQnEaTGhhDNDly", 226920, 173438),
            PairIpStringPool("androidx.glance.text.uXuT.wvOSaNReZ", 422455, 341280),
            PairIpStringPool("androidx.lifecycle.livedata.ktx.GYqA.QyKA", 186578, 60074),
            PairIpStringPool("androidx.media3.exoplayer.video.spherical.LX.wiUC", 388104, 105861),
            PairIpStringPool("androidx.privacysandbox.ads.adservices.topics.ArJ.ypbWfvkxCu", 162251, 361060),
            PairIpStringPool("androidx.webkit.Wfd.zHNVqr", 131652, 268007),
            PairIpStringPool("androidx.work.impl.utils.taskexecutor.CAc.EXQuz", 319180, 214136),
            PairIpStringPool("bereal.app.music.spotify.data.datasources.remotespotify.model.error.cS.ypIZgbUPsJzxT", 108945, 77081),
            PairIpStringPool("bereal.app.notification.data.fke.afqmHl", 335765, 329989),
            PairIpStringPool("com.android.installreferrer.api.UdFM.xiPlqCvuKKSYFr", 18106, 351427),
            PairIpStringPool("com.android.installreferrer.commons.ur.lTZIFb", 158445, 246787),
            PairIpStringPool("com.applovin.impl.mediation.debugger.ui.testmode.XYSz.VNaLloNfciz", 8114, 221811),
            PairIpStringPool("com.applovin.shadow.okhttp3.internal.authenticator.jA.rROEz", 102702, 212407),
            PairIpStringPool("com.google.android.datatransport.runtime.scheduling.jobscheduling.XNS.XZvo", 346079, 362113),
            PairIpStringPool("com.google.android.exoplayer2.extractor.mp4.mhGD.xxTwxLOkG", 147102, 261123),
            PairIpStringPool("com.google.android.gms.appset.nSZU.KBHPUOyuZ", 116562, 118702),
            PairIpStringPool("com.google.android.material.theme.BlAP.QPMDzZBMNWCpZ", 335072, 119489),
            PairIpStringPool("com.google.common.util.concurrent.apUQ.WoLBgFe", 247065, 158913),
            PairIpStringPool("com.google.mlkit.vision.face.internal.qv.PZPslbShhtfv", 243690, 330773),
            PairIpStringPool("com.iab.gpp.encoder.oWtV.gHRL", 44325, 242279),
            PairIpStringPool("com.pubmatic.sdk.nativead.response.Oyvd.zRpMGF", 385346, 434756),
            PairIpStringPool("com.pubmatic.sdk.video.xmlserialiser.qu.jqrDw", 396954, 216275),
            PairIpStringPool("com.yoti.mobile.android.liveness.view.educational.Emk.qnJXUNOiLGXAI", 1859, 81267),
            PairIpStringPool("com.yoti.mobile.android.yotidocs.common.extension.cybf.DsAOns", 18391, 73237),
            PairIpStringPool("io.adn.sdk.internal.common.logger.AMFI.mbWPhxLF", 180259, 6894),
            PairIpStringPool("io.adn.sdk.internal.domain.model.gqb.DaAzmvqLbKZVN", 237416, 230255),
            PairIpStringPool("io.adn.sdk.internal.ui.common.inappbrowser.qXH.RexVFdcAcLAsW", 416650, 379999),
            PairIpStringPool("io.adn.sdk.internal.ui.common.lifecycle.dCWo.szUxQCc", 385128, 191721),
        ),
    )

    override fun repackagedStartupChecks(loader: ClassLoader): List<Method> =
        listOfNotNull(resolvePairIpLicenseCheck(loader))

    override fun resolveFeedAdSelector(loader: ClassLoader): Method? =
        resolveFeedAdSelector(loader, "t98", "d", "cs", "kp")

    override fun resolveNativeAdComposable(loader: ClassLoader): Method? = staticVoidMethod(
        loader,
        "o20",
        "a",
        "ggf",
        "yn9",
        "yn9",
        "yn9",
        "yn9",
        "yn9",
        "androidx.compose.ui.Modifier",
        "yn9",
        "androidx.compose.ui.graphics.Shape",
        "androidx.compose.runtime.internal.ComposableLambdaImpl",
        "androidx.compose.runtime.Composer",
        "int",
        "int",
    )

    override fun resolveTimelineBlurredCardComposable(classLoader: ClassLoader): Method? = null

    override fun resolvePullDownGridCardComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "ndj",
        "b",
        "k6o",
        "java.lang.String",
        "java.lang.String",
        "yrr",
        "x77",
        "y1b",
        "yn9",
        "yn9",
        "yn9",
        "co9",
        "kgj",
        "bdj",
        "boolean",
        "boolean",
        "yn9",
        "boolean",
        "yn9",
        "boolean",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.Composer",
        "int",
    )

    override fun resolvePullDownGridMediaComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "k87",
        "a",
        "x77",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.State",
        "boolean",
        "m77",
        "f97",
        "co9",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "yn9",
        "co9",
        "yn9",
        "co9",
        "yn9",
        "co9",
        "co9",
        "boolean",
        "k6o",
        "co9",
        "co9",
        "y77",
        "boolean",
        "android.graphics.Bitmap\$Config",
        "z77",
        "co9",
        "yn9",
        "boolean",
        "boolean",
        "boolean",
        "yn9",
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
        "k87",
        "b",
        "x77",
        "androidx.compose.ui.Modifier",
        "f97",
        "ka2",
        "co9",
        "co9",
        "yn9",
        "co9",
        "co9",
        "co9",
        "boolean",
        "k6o",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "boolean",
        "co9",
        "co9",
        "z77",
        "m77",
        "androidx.compose.runtime.State",
        "y77",
        "androidx.compose.runtime.State",
        "boolean",
        "yn9",
        "yn9",
        "android.graphics.Bitmap\$Config",
        "co9",
        "yn9",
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
                m.name == "a" && m.parameterCount == 2 && m.parameterTypes[0] == unsentPost
            },
        )
    }

    override fun resolveCurrentUserProvider(classLoader: ClassLoader): Pair<Class<*>?, Method?> {
        return try {
            val provider = Class.forName(className(HostClass.CurrentUserProvider), false, classLoader)
            val method = provider.declaredMethods.singleOrNull { candidate ->
                candidate.name == "a" &&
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
        val switchClass = Class.forName("q3g", false, loader)
        val ownerField = switchClass.getDeclaredField("u")
        require(ownerField.type.name == "w3g" && !Modifier.isStatic(ownerField.modifiers))
        switchClass.getDeclaredMethod("invoke", Any::class.java, Any::class.java, Any::class.java).takeIf {
            it.returnType == Any::class.java && !Modifier.isStatic(it.modifiers)
        }?.apply { isAccessible = true }
    }.getOrNull()
}
