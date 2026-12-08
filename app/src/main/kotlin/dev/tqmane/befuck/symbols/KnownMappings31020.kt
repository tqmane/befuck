package dev.tqmane.befuck.symbols

import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.lang.reflect.Modifier

internal object KnownMappings31020 : HostMappings("3.102.0", 3606719L) {
    override val classes = mapOf(
        HostClass.RealMojiMenuItem to "gjj",
        HostClass.DualViewImageSize to "f67",
        HostClass.HomeFeedItemEmitter to "gja",
        HostClass.EmptyList to "om7",
        HostClass.MyRealMojiState to "z8f",
        HostClass.HomeGridTileContainer to "e3a",
        HostClass.Unit to "f0p",
        HostClass.BeRealImageLoader to "axa",
        HostClass.DualViewInteractions to "g67",
        HostClass.MyRealMojis to "a9f",
        HostClass.HomeGridClick to "i52",
        HostClass.RealMojiMenuAction to "woj",
        HostClass.RealMojiMenuEntry to "xoj",
        HostClass.SponsoredPostState to "ewj",
        HostClass.HomeFeedItem to "ec8",
        HostClass.MediaFlipState to "g57",
        HostClass.HomeGridTile to "ifj",
        HostClass.DualViewPlayers to "n77",
        HostClass.HomeFeed to "gfa",
        HostClass.HomeFeedMapper to "fc8",
        HostClass.PostUploadScheduler to "vc4",
        HostClass.BtsMedia to "xwh",
        HostClass.PullDownGridCard to "s3j",
        HostClass.CorePost to "cq5",
        HostClass.ResultSuccess to "n1o",
        HostClass.GridCardIconAction to "g3j",
        HostClass.User to "iep",
        HostClass.ImmutableListFactory to "gjh",
        HostClass.PostSender to "g8m",
        HostClass.SponsoredPost to "bvh",
        HostClass.RealMojis to "c0i",
        HostClass.Function0 to "bm9",
        HostClass.KoinApplicationHolder to "gvb",
        HostClass.CoroutineStart to "cgb",
        HostClass.PostReactions to "dvh",
        HostClass.RealMojiViewerItem to "soj",
        HostClass.PublishedPost to "cq5",
        HostClass.DualMediaRenderer to "r67",
        HostClass.CameraCountdown to "jw7",
        HostClass.RealMojiSelection to "ipj",
        HostClass.Function1 to "fm9",
        HostClass.DualViewConfig to "t57",
        HostClass.PostFeedState to "gvh",
        HostClass.BlurredPostState to "qd8",
        HostClass.RegularPostState to "rd8",
        HostClass.MediaContainer to "n80",
        HostClass.Function2 to "hm9",
        HostClass.LocationRepository to "jec",
        HostClass.PostViewState to "sd8",
        HostClass.FeedRefreshReason to "fhm",
        HostClass.ImmutableList to "och",
        HostClass.FriendsOfFriendsItemEmitter to "fy8",
        HostClass.TimelineBlurredCard to "gf8",
        HostClass.CameraFacing to "p58",
        HostClass.HomeFeedPost to "td8",
        HostClass.UnsentPostRepository to "yr5",
        HostClass.RealMojiViewModel to "opj",
        HostClass.Flow to "ot8",
        HostClass.CreatePostContinuation to "u4f",
        HostClass.StableImageLoader to "rrn",
        HostClass.UnsentPost to "x1p",
        HostClass.HomeFeedContent to "vd8",
        HostClass.HomeGridBadge to "zej",
        HostClass.PersistentList to "x1b",
        HostClass.FlowOperators to "h2r",
        HostClass.CameraViewModel to "ku2",
        HostClass.UploadFailure to "ep9",
        HostClass.Continuation to "cj5",
        HostClass.CurrentUserProvider to "eaf",
        HostClass.BeRealMedia to "pl1",
        HostClass.FeedBlurOptions to "yc8",
        HostClass.ContinuationImpl to "dj5",
        HostClass.HomeFeedStateHolder to "xgk",
        HostClass.SecondaryCameraOriginParser to "qro",
        HostClass.PagerSnapLayoutInfo to "b0b",
        HostClass.CameraOriginParser to "yyb",
        HostClass.RealMojiRowState to "o6j",
        HostClass.PostRepository to "a5f",
        HostClass.HomeGridTileRenderer to "c3a",
        HostClass.DualViewData to "e67",
        HostClass.ImageData to "qen",
    )

    override val methods = mapOf(
        HostMethod.ImmutableListCopy to "H",
        HostMethod.KoinApplication to "B",
        HostMethod.FlowFirst to "x",
        HostMethod.SecondaryCameraOrigin to "m",
        HostMethod.CameraOrigin to "k",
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
    override val homeFeedPostFieldCount = 14

    override fun postMapSymbols(loader: ClassLoader) = PostMapMappings31020.resolve(loader)

    override fun feedSyncSymbols(loader: ClassLoader): FeedSyncSymbols? = FeedSyncSymbolResolver.resolveKnown(
        loader,
        FeedSyncSymbolResolver.KnownFeedSyncConfig(
            stateHolder = "xgk",
            fetchHomeFeedField = "a",
            fetchHomeFeedMethod = "a",
            getHomeFeedContentField = "b",
            getHomeFeedContentMethod = "a",
            homeFeedContent = "gfa",
            itemsIdsField = "a",
            feedItem = "qa8",
            itemIdField = "a",
            itemTypeField = "b",
            itemSponsoredField = "c",
            fetchPostsUseCase = "wk8",
            fetchPostsMethod = "a",
            postId = "wvh",
            getCorePostById = "gr9",
            getCorePostByIdMethod = "a",
            flow = "ot8",
            flowOperators = "h2r",
            flowFirstMethod = "x",
            continuation = "cj5",
            coroutineBridge = "cgb",
            coroutineBridgeStateField = "r",
            resultSuccess = "n1o",
            resultFailure = "c68",
        ),
    )

    override fun smsRequestConstructor(loader: ClassLoader): Constructor<*>? =
        resolveSmsRequestConstructor(loader, "e7l")

    override fun realMojiMenuClick(loader: ClassLoader): Method =
        Class.forName("n9j", false, loader).getDeclaredMethod("invoke", Any::class.java)

    override fun realMojiMenuItem(loader: ClassLoader, label: String, icon: Int?): Any =
        realMojiMenuItemWithIconBeforeAccessibility(loader, label, icon)

    override val requiresRuntimeRecovery = true
    override val signingCertificateSha256 = "Lv29c48/2ukB7LlurS17mx7m0s6rkRvfexo9+BLzz8Q="

    override val lifecycleBindings = listOf(
        LifecycleBinding("com.google.android.gms.location.ZgF.CYkbpGDldejhSq", "yvpF",
            "bereal.app.BeRealApplication\$c2020060317", "onCreate", listOf("bereal.app.BeRealApplication")),
        LifecycleBinding("com.google.android.gms.location.ZgF.CYkbpGDldejhSq", "TTpcVixBAF",
            "bereal.app.MainActivity\$c2020060317", "onCreate", listOf("bereal.app.MainActivity", "android.os.Bundle")),
        LifecycleBinding("com.moloco.sdk.internal.publisher.nativead.parser.hUWh.rZxeGLuRc", "xTstOtJPXdKn",
            "bereal.app.MainActivity\$c2020060318", "onDestroy", listOf("bereal.app.MainActivity")),
        LifecycleBinding("com.moloco.sdk.internal.publisher.nativead.parser.hUWh.rZxeGLuRc", "sDoKxw",
            "bereal.app.MainActivity\$c2020060319", "onResume", listOf("bereal.app.MainActivity")),
        LifecycleBinding("com.moloco.sdk.internal.android_context.Ks.FxNrXxx", "qsl",
            "bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.grid.config.GridMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("com.moloco.sdk.internal.publisher.nativead.parser.hUWh.rZxeGLuRc", "xERW",
            "bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity\$c2020060317",
            "onCreate", listOf("bereal.app.features.memories.widget.glanceui.single.config.SingleMemoryWidgetConfigureActivity", "android.os.Bundle")),
        LifecycleBinding("com.applovin.impl.PG.KmuXJJwNzzgeg", "OeEHSBkQlA",
            "com.google.android.gms.auth.api.signin.RevocationBoundService\$c2020060317",
            "onBind", listOf("com.google.android.gms.auth.api.signin.RevocationBoundService", "android.content.Intent"),
            returnType = "android.os.IBinder"),
        LifecycleBinding("com.google.android.gms.location.ZgF.CYkbpGDldejhSq", "BinTUaaiXc",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.GenericIdpActivity", "android.os.Bundle")),
        LifecycleBinding("com.moloco.sdk.internal.android_context.Ks.FxNrXxx", "kZZoGZHMK",
            "com.google.firebase.auth.internal.GenericIdpActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.GenericIdpActivity")),
        LifecycleBinding("com.google.android.gms.location.ZgF.CYkbpGDldejhSq", "FqYQZsgpB",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060317",
            "onCreate", listOf("com.google.firebase.auth.internal.RecaptchaActivity", "android.os.Bundle")),
        LifecycleBinding("com.google.android.gms.location.ZgF.CYkbpGDldejhSq", "jGOnyvRonBKpoxg",
            "com.google.firebase.auth.internal.RecaptchaActivity\$c2020060318",
            "onResume", listOf("com.google.firebase.auth.internal.RecaptchaActivity")),
    )

    override val hostPairIpProgram = HostPairIpProgram(
        assetEntry = "assets/GG8zT5Ogv0CLrRIK",
        assetSha256 = "e7cac9e3a45917ef0b7e3d3940d6e228a9993fd2b274c30f41a7bf335f9f62f1",
        dexOffset = 85593,
        dexLength = 29076,
        dexSha256 = "aaf075f90bfd24e874f688d642e9f24b790072dafeea484067221a8fbd3c4f0c",
        stringPools = listOf(
            PairIpStringPool("android.support.v4.media.session.jqju.CmHldQTGOrvW", 299615, 13367),
            PairIpStringPool("androidx.browser.Ta.AlXoTyTjMmaFy", 115469, 329773),
            PairIpStringPool("androidx.camera.core.impl.annotation.nW.zkJgKZ", 271449, 174514),
            PairIpStringPool("androidx.camera.video.internal.compat.quirk.oCD.rEOBvxm", 320261, 136836),
            PairIpStringPool("androidx.compose.material.icons.sharp.sL.TVsvDkGiUTw", 208556, 55312),
            PairIpStringPool("androidx.compose.ui.input.rotary.Nnn.HtRIF", 5260, 16162),
            PairIpStringPool("androidx.compose.ui.state.Sim.chMCSnNkgHMRi", 354225, 166578),
            PairIpStringPool("androidx.core.database.sqlite.XQf.rSIgiUqvesxBGV", 219953, 66808),
            PairIpStringPool("androidx.cursoradapter.Oci.GWhRPevN", 215721, 239387),
            PairIpStringPool("androidx.customview.cyWc.BRMd", 32145, 156017),
            PairIpStringPool("androidx.lifecycle.livedata.core.ktx.Tu.zFhr", 165450, 379866),
            PairIpStringPool("androidx.webkit.LTMG.OIkfLetqcikB", 354504, 242909),
            PairIpStringPool("androidx.window.area.utils.ft.ZDNjZxLdbgIk", 85209, 11344),
            PairIpStringPool("bereal.app.features.qrinvite.ui.navigation.Kn.TdxEVyT", 296418, 15799),
            PairIpStringPool("bereal.app.navigation.v2.ywNu.eFFPS", 323019, 330164),
            PairIpStringPool("com.appharbr.sdk.engine.mediators.unity.interstitial.Dt.PcHgVzxnaOZZqs", 66552, 317582),
            PairIpStringPool("com.applovin.mediation.adapters.googleadmanager.asPR.dPInN", 397208, 326724),
            PairIpStringPool("com.iab.omid.library.applovin.webviewclient.xc.KNgCpsLn", 393096, 25230),
            PairIpStringPool("com.moloco.sdk.internal.ilrd.provider.lZte.wVaV", 364720, 16870),
            PairIpStringPool("com.moloco.sdk.internal.services.encryption.ELe.YnCpTVgIftF", 156710, 192861),
            PairIpStringPool("com.moloco.sdk.xenoss.sdkdevkit.android.adrenderer.internal.media.bsf.SToUPDgMeLIrxQ", 332468, 274092),
            PairIpStringPool("com.moloco.sdk.xenoss.sdkdevkit.android.adrenderer.internal.vast.render.compose.pSk.eHpACxhOvdSGa", 320095, 279430),
            PairIpStringPool("com.pubmatic.sdk.openwrap.pY.BKsFe", 216215, 119141),
            PairIpStringPool("com.pubmatic.sdk.video.vastparser.VUIG.UbLqMfAubX", 31372, 338887),
            PairIpStringPool("com.yoti.mobile.android.liveness.zoom.di.WZs.eiHzIjOnT", 125029, 336579),
            PairIpStringPool("com.yoti.mobile.android.liveness.zoom.di.module.nhup.BspXAV", 10409, 325433),
            PairIpStringPool("com.yoti.mobile.android.yotisdkcore.feature.documentcapture.data.WIEb.zMCfQWl", 361911, 303642),
            PairIpStringPool("io.adn.sdk.internal.data.api.local.ODZA.sTpkRZq", 234480, 16692),
            PairIpStringPool("io.adn.sdk.internal.domain.model.config.krxi.KXEAicsbXeEj", 189267, 358249),
            PairIpStringPool("net.pubnative.lite.sdk.db.PQTO.bVYKoAxMqwxydG", 30499, 196643),
            PairIpStringPool("net.pubnative.lite.sdk.models.bidstream.ob.SlmMdUpDOZ", 183086, 378009),
            PairIpStringPool("org.chromium.net.httpflags.BZlY.AXiTqeVM", 39174, 162874),
        ),
    )

    override fun repackagedStartupChecks(loader: ClassLoader): List<Method> =
        listOfNotNull(resolvePairIpLicenseCheck(loader))

    override fun resolveFeedAdSelector(loader: ClassLoader): Method? =
        resolveFeedAdSelector(loader, "e88", "d", "qq", "op")

    override fun resolveNativeAdComposable(loader: ClassLoader): Method? = staticVoidMethod(
        loader,
        "b10",
        "a",
        "mbf",
        "bm9",
        "bm9",
        "bm9",
        "bm9",
        "bm9",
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
        "s3j",
        "b",
        "rrn",
        "java.lang.String",
        "java.lang.String",
        "n80",
        "e67",
        "b0b",
        "bm9",
        "bm9",
        "bm9",
        "fm9",
        "o6j",
        "g3j",
        "boolean",
        "boolean",
        "bm9",
        "boolean",
        "bm9",
        "boolean",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.Composer",
        "int",
    )

    override fun resolvePullDownGridMediaComposable(classLoader: ClassLoader): Method? = staticVoidMethod(
        classLoader,
        "r67",
        "a",
        "e67",
        "androidx.compose.ui.Modifier",
        "androidx.compose.runtime.State",
        "boolean",
        "t57",
        "n77",
        "fm9",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "bm9",
        "fm9",
        "bm9",
        "fm9",
        "bm9",
        "fm9",
        "fm9",
        "boolean",
        "rrn",
        "fm9",
        "fm9",
        "f67",
        "boolean",
        "android.graphics.Bitmap\$Config",
        "g67",
        "fm9",
        "bm9",
        "boolean",
        "boolean",
        "boolean",
        "bm9",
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
        "r67",
        "b",
        "e67",
        "androidx.compose.ui.Modifier",
        "n77",
        "n82",
        "fm9",
        "fm9",
        "bm9",
        "fm9",
        "fm9",
        "fm9",
        "boolean",
        "rrn",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "androidx.compose.runtime.State",
        "boolean",
        "fm9",
        "fm9",
        "g67",
        "t57",
        "androidx.compose.runtime.State",
        "f67",
        "androidx.compose.runtime.State",
        "boolean",
        "bm9",
        "bm9",
        "android.graphics.Bitmap\$Config",
        "fm9",
        "bm9",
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
            (method.name == "f" || method.name == "g" || method.name == "i") &&
                ((p.size == 3 && p[0] == String::class.java && Throwable::class.java.isAssignableFrom(p[1]) &&
                    Map::class.java.isAssignableFrom(p[2])) ||
                    (p.size == 2 && p[0] == String::class.java && Throwable::class.java.isAssignableFrom(p[1])))
        }.onEach { it.isAccessible = true }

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
        val switchClass = Class.forName("swf", false, loader)
        val ownerField = switchClass.getDeclaredField("u")
        require(ownerField.type.name == "xwf" && !Modifier.isStatic(ownerField.modifiers))
        switchClass.getDeclaredMethod("invoke", Any::class.java, Any::class.java, Any::class.java).takeIf {
            it.returnType == Any::class.java && !Modifier.isStatic(it.modifiers)
        }?.apply { isAccessible = true }
    }.getOrNull()
}
