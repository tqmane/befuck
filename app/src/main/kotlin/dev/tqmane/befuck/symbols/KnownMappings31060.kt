package dev.tqmane.befuck.symbols

import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

internal object KnownMappings31060 : HostMappings("3.106.0", 3611214L) {
    override val classes = mapOf(
        HostClass.RealMojiMenuItem to "c1k",
        HostClass.DualViewImageSize to "mc7",
        HostClass.HomeFeedItemEmitter to "wdg",
        HostClass.EmptyList to "gs7",
        HostClass.MyRealMojiState to "flf",
        HostClass.HomeGridTileContainer to "cba",
        HostClass.Unit to "pqp",
        HostClass.BeRealImageLoader to "bio",
        HostClass.DualViewInteractions to "nc7",
        HostClass.MyRealMojis to "glf",
        HostClass.HomeGridClick to "ca2",
        HostClass.RealMojiMenuAction to "v6k",
        HostClass.RealMojiMenuEntry to "w6k",
        HostClass.HomeFeedItem to "mi8",
        HostClass.MediaFlipState to "ac4",
        HostClass.HomeGridTile to "hxj",
        HostClass.DualViewPlayers to "ud7",
        HostClass.HomeFeed to "hna",
        HostClass.HomeFeedMapper to "ni8",
        HostClass.PostUploadScheduler to "xzl",
        HostClass.BtsMedia to "bci",
        HostClass.PullDownGridCard to "vlj",
        HostClass.CorePost to "zv5",
        HostClass.ResultSuccess to "sro",
        HostClass.GridCardIconAction to "jlj",
        HostClass.User to "v4q",
        HostClass.ImmutableListFactory to "jp7",
        HostClass.PostSender to "gym",
        HostClass.SponsoredPost to "rai",
        HostClass.RealMojis to "vei",
        HostClass.Function0 to "ht9",
        HostClass.KoinApplicationHolder to "r2c",
        HostClass.CoroutineStart to "qnb",
        HostClass.PostReactions to "tai",
        HostClass.RealMojiViewerItem to "r6k",
        HostClass.PublishedPost to "zv5",
        HostClass.DualMediaRenderer to "zc7",
        HostClass.CameraCountdown to "z18",
        HostClass.RealMojiSelection to "i7k",
        HostClass.Function1 to "lt9",
        HostClass.DualViewConfig to "ac7",
        HostClass.PostFeedState to "wai",
        HostClass.BlurredPostState to "wj8",
        HostClass.RegularPostState to "xj8",
        HostClass.MediaContainer to "l6s",
        HostClass.Function2 to "nt9",
        HostClass.LocationRepository to "ulc",
        HostClass.PostViewState to "yj8",
        HostClass.FeedRefreshReason to "p7n",
        HostClass.ImmutableList to "dsh",
        HostClass.FriendsOfFriendsItemEmitter to "i7g",
        HostClass.TimelineBlurredCard to "d78",
        HostClass.CameraFacing to "qb8",
        HostClass.HomeFeedPost to "zj8",
        HostClass.UnsentPostRepository to "rx5",
        HostClass.RealMojiViewModel to "o7k",
        HostClass.Flow to "fz8",
        HostClass.CreatePostContinuation to "zgf",
        HostClass.StableImageLoader to "aio",
        HostClass.UnsentPost to "dsp",
        HostClass.HomeFeedContent to "bk8",
        HostClass.HomeGridBadge to "cxj",
        HostClass.PersistentList to "fab",
        HostClass.FlowOperators to "p4n",
        HostClass.CameraViewModel to "dz2",
        HostClass.UploadFailure to "CompressionTooBigException",
        HostClass.Continuation to "yo5",
        HostClass.CurrentUserProvider to "r2a",
        HostClass.BeRealMedia to "eq1",
        HostClass.FeedBlurOptions to "gj8",
        HostClass.ContinuationImpl to "zo5",
        HostClass.HomeFeedStateHolder to "h4l",
        HostClass.SecondaryCameraOriginParser to "iqm",
        HostClass.PagerSnapLayoutInfo to "i8b",
        HostClass.CameraOriginParser to "zkm",
        HostClass.RealMojiRowState to "soj",
        HostClass.PostRepository to "fhf",
        HostClass.HomeGridTileRenderer to "aba",
        HostClass.DualViewData to "lc7",
        HostClass.ImageData to "b5o",
    )

    override val methods = mapOf(
        HostMethod.ImmutableListCopy to "u",
        HostMethod.KoinApplication to "B",
        HostMethod.FlowFirst to "w",
        HostMethod.SecondaryCameraOrigin to "W",
        HostMethod.CameraOrigin to "X",
        HostMethod.KoinResolve to "e",
        HostMethod.ComposeTraceBegin to "B",
    )

    override val postContentsArity = 6
    override val publishedPostIdField = "a"
    override val gridCardBlurArgument = 13
    override val gridCardClickReplacement: Pair<Int, Int>? = null
    override val gridClickBranch = 13
    override val mediaFlipBranch = 8
    override val mediaOrientationArgument = 10
    override val homeFeedPostFieldCount = 13

    override fun postMapSymbols(loader: ClassLoader) = PostMapMappings31060.resolve(loader)

    override fun feedSyncSymbols(loader: ClassLoader): FeedSyncSymbols? = FeedSyncSymbolResolver.resolveKnown(
        loader,
        FeedSyncSymbolResolver.KnownFeedSyncConfig(
            stateHolder = "h4l",
            fetchHomeFeedField = "a",
            fetchHomeFeedMethod = "a",
            getHomeFeedContentField = "b",
            getHomeFeedContentMethod = "a",
            homeFeedContent = "hna",
            itemsIdsField = "a",
            feedItem = "tg8",
            itemIdField = "a",
            itemTypeField = "b",
            itemSponsoredField = "c",
            fetchPostsUseCase = "uq8",
            fetchPostsMethod = "a",
            postId = "dbi",
            getCorePostById = "hy9",
            getCorePostByIdMethod = "a",
            flow = "fz8",
            flowOperators = "p4n",
            flowFirstMethod = "w",
            continuation = "yo5",
            coroutineBridge = "qnb",
            coroutineBridgeStateField = "r",
            resultSuccess = "sro",
            resultFailure = "cc8",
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
        resolveSmsRequestConstructor(loader, "hxl")

    override fun realMojiMenuClick(loader: ClassLoader): Method =
        Class.forName("pji", false, loader).getDeclaredMethod("invoke", Any::class.java)

    override fun realMojiMenuItem(loader: ClassLoader, label: String, icon: Int?): Any =
        realMojiMenuItemWithIconBeforeAccessibility(loader, label, icon)

    override val requiresRuntimeRecovery = true
    override val signingCertificateSha256 = "Lv29c48/2ukB7LlurS17mx7m0s6rkRvfexo9+BLzz8Q="

    override val lifecycleBindings = listOf(
        LifecycleBinding("androidx.credentials.playservices.controllers.GetSignInIntent.Xemq.aoOAvfvbqRf", "JivGEESVeRaPVwp",
            "bereal.app.MainActivity\$c2020060317", "onCreate", listOf("bereal.app.MainActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.credentials.playservices.controllers.GetSignInIntent.Xemq.aoOAvfvbqRf", "KuGh",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060317", "onCreate",
            listOf("com.google.firebase.auth.internal.GenericIdpActivity", "android.os.Bundle")),
        LifecycleBinding("androidx.credentials.playservices.controllers.GetSignInIntent.Xemq.aoOAvfvbqRf", "gRKaDvFfIFkFcCb",
            "com.google.android.gms.auth.api.signin.RevocationBoundService\$c2020060317", "onBind",
            listOf("com.google.android.gms.auth.api.signin.RevocationBoundService", "android.content.Intent"),
            returnType = "android.os.IBinder"),
        LifecycleBinding("com.applovin.impl.communicator.qImQ.JsOzQ", "JUZS",
            "bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("com.applovin.impl.communicator.qImQ.JsOzQ", "KvvdgpsbPCeYpN",
            "bereal.app.MainActivity\$c2020060318", "onDestroy", listOf("bereal.app.MainActivity")),
        LifecycleBinding("com.applovin.impl.communicator.qImQ.JsOzQ", "pqgVTdKMi",
            "bereal.app.BeRealApplication\$c2020060317", "onCreate", listOf("bereal.app.BeRealApplication")),
        LifecycleBinding("com.applovin.impl.communicator.qImQ.JsOzQ", "xZawuWGy",
            "bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("com.google.android.gms.common.data.OJ.GPYhADsAlLgL", "zTlxDQzotVa",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060317", "onCreate",
            listOf("com.google.firebase.auth.internal.RecaptchaActivity", "android.os.Bundle")),
        LifecycleBinding("com.google.android.gms.location.eFR.OWYCiX", "oPLxvJwJNyEN",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060318", "onResume",
            listOf("com.google.firebase.auth.internal.RecaptchaActivity")),
        LifecycleBinding("com.google.android.gms.location.eFR.OWYCiX", "qPxxmfTawz",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060318", "onResume",
            listOf("com.google.firebase.auth.internal.GenericIdpActivity")),
        LifecycleBinding("com.google.android.gms.location.eFR.OWYCiX", "wsSLOOx",
            "bereal.app.MainActivity\$c2020060319", "onResume", listOf("bereal.app.MainActivity")),
    )

    override val hostPairIpProgram = HostPairIpProgram(
        assetEntry = "assets/vNRK5MmIj2S7wD8L",
        assetSha256 = "25fed55299c5811461a63373218bdb2fe5dadc57bc7a3bf5033cdee78610459d",
        dexOffset = 127241,
        dexLength = 29104,
        dexSha256 = "752e1018e6c2e592f7d2931419033b5cd3664169516e593b26e5747d968b72e2",
        stringPools = listOf(
            PairIpStringPool("android.text.GnW.kVLA", 394672, 242864),
            PairIpStringPool("androidx.compose.foundation.Mjy.mScuBxeCh", 62501, 194326),
            PairIpStringPool("androidx.compose.foundation.text.handwriting.eTrj.dOxNMWSEhQyp", 82988, 267190),
            PairIpStringPool("androidx.compose.material3.internal.colorUtil.Oa.vbIlwnrZdx", 86180, 174311),
            PairIpStringPool("androidx.compose.runtime.composer.Nm.HWeMBB", 279855, 346434),
            PairIpStringPool("androidx.compose.ui.adaptive.JMv.xtiburRtms", 344120, 367286),
            PairIpStringPool("androidx.core.app.unusedapprestrictions.PsJh.FbAti", 316255, 174637),
            PairIpStringPool("androidx.dynamicanimation.animation.eh.NfokvddLNpA", 166404, 323142),
            PairIpStringPool("androidx.glance.appwidget.protobuf.YW.fEPPGHAGYlUhu", 198156, 286417),
            PairIpStringPool("androidx.lifecycle.internal.lCY.DIBcYM", 157427, 159682),
            PairIpStringPool("androidx.media3.effect.Td.aBRcREp", 364966, 110902),
            PairIpStringPool("androidx.media3.extractor.metadata.emsg.LiC.FkCBuAMJ", 395421, 171834),
            PairIpStringPool("androidx.media3.extractor.qE.ROuJMP", 36106, 299388),
            PairIpStringPool("bereal.app.features.album.domain.sisY.rtgitbYNiHtk", 368445, 205669),
            PairIpStringPool("bereal.app.features.memories.recap.data.local.models.wnT.VxESKLkPyDIO", 292117, 337671),
            PairIpStringPool("bereal.app.platform.data.core.storage.domain.messaging.repository.model.QmW.LgLwuesdVAuWSu", 202696, 20487),
            PairIpStringPool("com.appharbr.sdk.engine.diagnostic.uj.cLpkTIiraWxJBm", 211419, 57806),
            PairIpStringPool("com.appharbr.sdk.engine.mediators.admob.rewardedinterstitial.TRBE.znuoP", 58059, 331032),
            PairIpStringPool("com.applovin.mediation.adapters.googleadmanager.oT.CAhZ", 388485, 41994),
            PairIpStringPool("com.datadog.android.rum.internal.domain.scope.vY.pPsu", 324772, 266812),
            PairIpStringPool("com.google.android.gms.measurement_base.Jt.WiHYS", 33825, 395852),
            PairIpStringPool("com.inmobi.media.ads.network.common.model.oGR.YgXwVQmd", 64086, 258787),
            PairIpStringPool("com.moloco.sdk.xenoss.sdkdevkit.android.adrenderer.internal.templates.renderer.events.jSnM.jPNIAG", 259328, 406330),
            PairIpStringPool("com.moloco.sdk.xenoss.sdkdevkit.android.adrenderer.internal.videoplayer.SpcZ.uuVycgAyET", 348479, 251500),
            PairIpStringPool("com.pubmatic.sdk.common.view.cta.ods.bGPUCXEGxISsg", 310391, 387399),
            PairIpStringPool("com.sourcepoint.cmplibrary.util.nT.uBJOsx", 370574, 250550),
            PairIpStringPool("com.sourcepoint.mobile_core.network.responses.nbo.HeBaIatsDVxXo", 232528, 3710),
            PairIpStringPool("com.yoti.mobile.android.liveness.zoom.c.ltWE.NPZWyDG", 246851, 319529),
            PairIpStringPool("com.yoti.mobile.android.liveness.zoom.m.wR.SLGvK", 404785, 252457),
            PairIpStringPool("io.ktor.client.plugins.contentnegotiation.KqBq.VlNyLpN", 219878, 253946),
            PairIpStringPool("net.pubnative.lite.sdk.utils.bOBS.vMpIAOpZfoJK", 123123, 386708),
            PairIpStringPool("okhttp3.internal.http.FQe.nRnwBjlKZwQub", 38644, 90226),
        ),
    )

    override fun repackagedStartupChecks(loader: ClassLoader): List<Method> =
        listOfNotNull(resolvePairIpLicenseCheck(loader))

    override fun resolveFeedAdSelector(loader: ClassLoader): Method? =
        resolveFeedAdSelector(loader, "ke8", "d", "wt", "lp")

    override fun resolveNativeAdComposable(loader: ClassLoader): Method? = staticVoidMethod(
        loader,
        "g40",
        "a",
        "rnf",
        "ht9",
        "ht9",
        "ht9",
        "ht9",
        "ht9",
        "androidx.compose.ui.Modifier",
        "lt9",
        "androidx.compose.ui.graphics.Shape",
        "androidx.compose.runtime.internal.ComposableLambdaImpl",
        "androidx.compose.runtime.Composer",
        "int",
        "int",
    )

    override fun resolveTimelineBlurredCardComposable(classLoader: ClassLoader): Method? = null

    override fun resolvePullDownGridCardComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "vlj",
        "b",
        "aio",
        "java.lang.String",
        "java.lang.String",
        "l6s",
        "lc7",
        "i8b",
        "ht9",
        "ht9",
        "ht9",
        "lt9",
        "soj",
        "jlj",
        "boolean",
        "boolean",
        "ht9",
        "boolean",
        "ht9",
        "boolean",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.Composer",
        "int",
    )

    override fun resolvePullDownGridMediaComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "zc7",
        "a",
        "lc7",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.State",
        "boolean",
        "ac7",
        "ud7",
        "lt9",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "ht9",
        "lt9",
        "ht9",
        "lt9",
        "ht9",
        "lt9",
        "lt9",
        "boolean",
        "aio",
        "lt9",
        "lt9",
        "mc7",
        "boolean",
        "android.graphics.Bitmap\$Config",
        "nc7",
        "lt9",
        "ht9",
        "boolean",
        "boolean",
        "boolean",
        "ht9",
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
        "zc7",
        "b",
        "lc7",
        "androidx.compose.ui.Modifier",
        "ud7",
        "gd2",
        "lt9",
        "lt9",
        "ht9",
        "lt9",
        "lt9",
        "lt9",
        "boolean",
        "aio",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "boolean",
        "lt9",
        "lt9",
        "nc7",
        "ac7",
        "androidx.compose.runtime.State",
        "mc7",
        "androidx.compose.runtime.State",
        "boolean",
        "ht9",
        "ht9",
        "android.graphics.Bitmap\$Config",
        "lt9",
        "ht9",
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
                m.name == "s" && m.parameterCount == 2 && m.parameterTypes[0] == unsentPost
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
        val switchClass = Class.forName("abg", false, loader)
        val ownerField = switchClass.getDeclaredField("u")
        require(ownerField.type.name == "gbg" && !Modifier.isStatic(ownerField.modifiers))
        switchClass.getDeclaredMethod("invoke", Any::class.java, Any::class.java, Any::class.java).takeIf {
            it.returnType == Any::class.java && !Modifier.isStatic(it.modifiers)
        }?.apply { isAccessible = true }
    }.getOrNull()
}
