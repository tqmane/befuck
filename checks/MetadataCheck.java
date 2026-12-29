import dev.tqmane.befuck.download.PostMediaMetadata;
import dev.tqmane.befuck.runtime.RepairInference;
import dev.tqmane.befuck.runtime.ComposeHookScope;
import dev.tqmane.befuck.download.RealMojiDownloadAction;
import dev.tqmane.befuck.download.FeedPostMedia;
import dev.tqmane.befuck.posting.BeFakeAuthHeaders;
import dev.tqmane.befuck.posting.CropRegion;
import dev.tqmane.befuck.posting.VideoEdit;
import dev.tqmane.befuck.symbols.KnownMappings;
import dev.tqmane.befuck.symbols.HostMappings;
import dev.tqmane.befuck.symbols.HostClass;
import dev.tqmane.befuck.symbols.HostMethod;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Arrays;

/** Run with the Gradle :app:checkModule task. */
public final class MetadataCheck {
    private static final HostMappings LEGACY = KnownMappings.find("3.97.0", 3597523L);
    private static final HostMappings CURRENT = KnownMappings.find("3.97.1", 3599414L);
    private static final HostMappings LATEST = KnownMappings.find("3.98.0", 3600852L);
    public static void main(String[] args) throws Exception {
        checkComposeScopes();
        checkVideoEdits();
        assert LEGACY.isKnownVersion("3.97.0", 3597523L);
        assert !LEGACY.isKnownVersion("3.97.0", 3597524L);
        assert !LEGACY.isKnownVersion("3.98.0", 3597523L);
        assert !LEGACY.isKnownVersion(null, 3597523L);
        checkVersionMappings();
        checkLatestMapping();
        check3991Mapping();
        check31000Mapping();
        check31011Mapping();
        check31020Mapping();
        check31030Mapping();
        check31040Mapping();
        check31051Mapping();
        check31060Mapping();
        checkSmsRequestPayload();
        checkSmsCompatibility();
        checkTextFieldFocusMapping();
        checkAdClassification();
        checkRepackagedLicenseCompatibility();
        checkAdSelectorBoundary();
        checkKnownStrings();
        BeFakeAuthHeaders.capture("bereal.com.example.org", "Authorization", "Bearer rejected");
        assert !BeFakeAuthHeaders.hasAuthorization();
        BeFakeAuthHeaders.capture("MOBILE-L7.BEREAL.COM", "AUTHORIZATION", "Bearer test-only");
        assert BeFakeAuthHeaders.hasAuthorization();
        BeFakeAuthHeaders.capture("mobile-l7.bereal.com", "Cookie", "ignored");
        assert !BeFakeAuthHeaders.snapshot().containsKey("Cookie");
        var metadata = PostMediaMetadata.INSTANCE;
        long millis = Instant.parse("2026-10-05T08:24:51.573Z").toEpochMilli();
        assert metadata.parseTimestamp("2026-10-05T17:24:51.573+09:00") == millis;
        assert metadata.parseTimestamp("invalid") == null;
        var loader = MetadataCheck.class.getClassLoader();
        var reaction = new RealMojiFixture();
        var action = RealMojiDownloadAction.create(ddi.class, reaction);
        assert action.equals(RealMojiDownloadAction.create(ddi.class, reaction));
        var mediaField = RealMojiDownloadAction.class.getDeclaredField("media");
        mediaField.setAccessible(true);
        var saved = (FeedPostMedia) mediaField.get(java.lang.reflect.Proxy.getInvocationHandler(action));
        reaction.e = "https://cdn.bereal.network/second.jpg";
        assert !action.equals(RealMojiDownloadAction.create(ddi.class, reaction));
        assert saved.getPrimary().getUrl().endsWith("first.jpg") : "Selected RealMoji was not snapshotted";
        assert metadata.timestamp(saved) == reaction.h;
        assert metadata.filename(saved, "realmoji").contains("_realmoji_reaction-id");
        var inference = RepairInference.INSTANCE;
        assert inference.isBinderDescriptor("com.google.android.gms.maps.internal.IOnCameraIdleListener");
        assert inference.isBinderDescriptor("android.os.IServiceManager");
        assert !inference.isBinderDescriptor("recursionDepth");
        assert !inference.isBinderDescriptor("@");
        assert !inference.isBinderDescriptor("com.example.Invalid Descriptor");
        assert "recursionDepth".equals(inference.uniqueMissingKey(java.util.List.of("postId"), java.util.List.of("Event(postId=", ", recursionDepth="), 1));
        assert inference.uniqueMissingKey(java.util.List.of("postId"), java.util.List.of("Event(postId=", ", first=", ", second="), 1) == null;
        assert inference.uniqueMissingKey(java.util.List.of("postId"), java.util.List.of("Event(postId=", ", recursionDepth="), 2) == null;
        assert inference.uniqueMissingKey(java.util.List.of("postId"), java.util.List.of("Event(postId="), 1) == null;
        var write = Arrays.stream(PostMediaMetadata.class.getDeclaredMethods())
                .filter(m -> m.getName().startsWith("writeMp4Date") && m.getParameterCount() == 2)
                .findFirst().orElseThrow();
        var file = Files.createTempFile("befuck-metadata-check-", ".mp4");
        try {
            for (int version : new int[]{0, 1}) {
                byte[] header = new byte[version == 0 ? 12 : 20];
                header[0] = (byte) version;
                byte[] payload = {11, 22, 33, 44};
                byte[] input = atom("moov", atom("mvhd", header));
                byte[] samples = atom("mdat", payload);
                var buffer = new ByteArrayOutputStream();
                buffer.write(input); buffer.write(samples);
                Files.write(file, buffer.toByteArray());
                write.invoke(metadata, file.toFile(), millis);
                byte[] result = Files.readAllBytes(file);
                var fields = ByteBuffer.wrap(result);
                long expected = millis / 1000 + 2_082_844_800L;
                long actual = version == 0 ? Integer.toUnsignedLong(fields.getInt(20)) : fields.getLong(20);
                assert actual == expected : "Incorrect MP4 creation time";
                assert Arrays.equals(samples, Arrays.copyOfRange(result, input.length, result.length)) : "Media samples changed";
            }
            Files.write(file, ByteBuffer.allocate(8).putInt(4).putInt(0x6d6f6f76).array());
            try { write.invoke(metadata, file.toFile(), millis); throw new AssertionError("Accepted invalid atom size"); }
            catch (InvocationTargetException expected) { assert expected.getCause() instanceof IllegalArgumentException; }
        } finally { Files.deleteIfExists(file); }
        System.out.println("PASS: SMS host boundaries/signatures, stale text-field focus mapping, paused/nested Compose scopes, version guards, authentication host boundaries, timestamps, MP4 sample preservation, malformed atoms, repair inference, selected RealMoji snapshot");
    }

    private static void checkComposeScopes() {
        var composer = new Object();
        var emissions = new java.util.ArrayList<String>();
        var paused = ComposeHookScope.push(composer, () -> emissions.add("must not run"));
        ComposeHookScope.started(composer);
        ComposeHookScope.executed(composer, false);
        ComposeHookScope.ending(composer);
        ComposeHookScope.ended(composer);
        ComposeHookScope.pop(paused);
        assert emissions.isEmpty() : "A skipped/paused body emitted download UI";

        var outer = ComposeHookScope.push(composer, () -> {
            emissions.add("feed");
            // AndroidView creates its own nested restart group during injection.
            ComposeHookScope.started(composer);
            ComposeHookScope.executed(composer, true);
            ComposeHookScope.ending(composer);
            ComposeHookScope.ended(composer);
        });
        ComposeHookScope.started(composer);
        ComposeHookScope.executed(composer, true);
        var inner = ComposeHookScope.push(composer, () -> emissions.add("detail"));
        ComposeHookScope.started(composer);
        ComposeHookScope.executed(composer, true);
        ComposeHookScope.ending(new Object()); // Unrelated composers cannot mutate this frame.
        assert emissions.isEmpty();
        ComposeHookScope.ending(composer);
        assert emissions.equals(java.util.List.of("detail"));
        ComposeHookScope.ended(composer);
        ComposeHookScope.pop(inner);
        ComposeHookScope.ending(composer);
        assert emissions.equals(java.util.List.of("detail", "feed")) : "Nested injection re-entered the host callback";
        ComposeHookScope.ended(composer);
        ComposeHookScope.pop(outer);

        var failed = ComposeHookScope.push(composer, () -> { throw new IllegalStateException("fixture"); });
        ComposeHookScope.started(composer);
        ComposeHookScope.executed(composer, true);
        try { ComposeHookScope.ending(composer); throw new AssertionError("Injection error was swallowed"); }
        catch (IllegalStateException expected) { assert "fixture".equals(expected.getMessage()); }
        finally { ComposeHookScope.pop(failed); }
        ComposeHookScope.ending(composer);
        assert emissions.size() == 2 : "Failed composition left an active frame";
    }

    public interface FocusOffsetFixture {
        int d(int offset);
        int a(int offset);
    }

    private static void checkTextFieldFocusMapping() throws Exception {
        var loader = MetadataCheck.class.getClassLoader();
        var transform = FocusOffsetFixture.class.getMethod("d", int.class);
        FocusOffsetFixture original = new FocusOffsetFixture() {
            public int d(int offset) { return offset * 2; }
            public int a(int offset) { return offset / 2; }
        };
        var bounded = (FocusOffsetFixture) HostMappings.boundedFocusMapping(original, transform, 5);
        assert bounded.d(3) == 5 : "Stale layout must bound the transformed cursor";
        assert bounded.d(2) == 4 : "Valid transformed positions must stay unchanged";
        assert bounded.d(-1) == 0;
        assert bounded.a(12) == 6 : "Reverse mapping must stay unchanged";
        assert original.d(3) == 6 : "Do not change the text field's own mapping";
        var empty = (FocusOffsetFixture) HostMappings.boundedFocusMapping(original, transform, 0);
        assert empty.d(3) == 0 : "Empty layout must use the host's empty-field rectangle";
    }

    private static void checkSmsCompatibility() {
        String endpoint = "https://auth-l7.bereal.com/api/vonage/request-code";
        assert dev.tqmane.befuck.runtime.SmsAuthCompatibility.matches("POST", endpoint);
        assert dev.tqmane.befuck.runtime.SmsAuthCompatibility.matches("POST", endpoint.replace("request-code", "check-code"));
        for (String rejected : new String[]{
                endpoint.replace("https:", "http:"), endpoint.replace("auth-l7", "mobile-l7"),
                endpoint.replace("bereal.com", "bereal.com.example.org"), endpoint + "?redirect=1",
                endpoint + "/extra", endpoint + "#fragment", endpoint.replace("/api/", "/%61pi/"),
                endpoint.replace("auth-l7", "user@auth-l7"), "not a URL",
                endpoint.replace("bereal.com", "bereal.com:8080"),
                "https://ogma-l7.bereal.com/public.auth.v2.PhoneVerificationService/IssueTokenByPhoneNumber"}) {
            assert !dev.tqmane.befuck.runtime.SmsAuthCompatibility.matches("POST", rejected) : rejected;
        }
        assert !dev.tqmane.befuck.runtime.SmsAuthCompatibility.matches("GET", endpoint);
        var headers = dev.tqmane.befuck.runtime.SmsAuthCompatibility.headers("fixture-device", 1700000000L, "Asia/Tokyo");
        assert headers.get("bereal-signature").equals("MToxNzAwMDAwMDAwOq2F32QIrrv4OyvC8d8Ptu5ulUWkBOQnJvjI4a1QKQfr");
        assert headers.get("bereal-device-id").equals("fixture-device");
        assert headers.get("bereal-timezone").equals("Asia/Tokyo");
        assert headers.get("bereal-platform").equals("iOS");
        assert !headers.containsKey("authorization");
        assert !headers.get("bereal-signature").equals(
                dev.tqmane.befuck.runtime.SmsAuthCompatibility.headers("fixture-device", 1700000001L, "Asia/Tokyo").get("bereal-signature"));
        try {
            dev.tqmane.befuck.runtime.SmsAuthCompatibility.headers("", 1700000000L, "Asia/Tokyo");
            throw new AssertionError("Missing device identity accepted");
        } catch (IllegalArgumentException expected) { }
    }

    private static void checkSmsRequestPayload() throws Exception {
        var loader = MetadataCheck.class.getClassLoader();
        var constructor = LEGACY.smsRequestConstructor(loader);
        assert constructor.getDeclaringClass() == mtj.class;
        Object[] missing = {"device-fixture", "stable-fixture", "phone-fixture", null};
        Object[] repaired = LEGACY.smsRequestArguments(missing);
        assert missing[3] == null : "Must not mutate the caller's arguments";
        assert repaired != missing && ((java.util.ArrayList<?>) repaired[3]).isEmpty();
        for (int i = 0; i < 3; i++) assert repaired[i] == missing[i];
        assert LEGACY.smsRequestArguments(repaired) == repaired : "Repair must be idempotent";
        var tokens = new java.util.ArrayList<>(java.util.List.of(new Object()));
        Object[] populated = {missing[0], missing[1], missing[2], tokens};
        assert LEGACY.smsRequestArguments(populated) == populated;
        assert populated[3] == tokens : "Existing challenge tokens must retain identity and contents";
        assert tokens.size() == 1;
        var validTokens = new java.util.ArrayList<>(java.util.List.of(
                new hj0("private-recaptcha-fixture", "RE"), new hj0("private-prelude-fixture", "PR")));
        Object[] valid = {missing[0], missing[1], missing[2], validTokens};
        String shape = LEGACY.smsRequestShape(loader, valid);
        assert shape.contains("recaptcha=1; prelude=1");
        assert shape.contains("unknownIdentifiers=0; missingTokens=0; invalidEntries=0");
        for (String secret : new String[]{"device-fixture", "stable-fixture", "phone-fixture",
                "private-recaptcha-fixture", "private-prelude-fixture"}) assert !shape.contains(secret);
        assert valid[3] == validTokens && validTokens.size() == 2 : "Diagnostics must not change tokens";
        var malformed = new java.util.ArrayList<Object>();
        malformed.add(new hj0(null, "RE"));
        malformed.add(new hj0(" ", "private-unknown-provider"));
        malformed.add(null);
        malformed.add(new Object() { @Override public String toString() { throw new AssertionError("Must not stringify"); } });
        shape = LEGACY.smsRequestShape(loader, new Object[]{null, "", null, malformed});
        assert shape.contains("deviceIdPresent=false; stableDeviceIdPresent=false; phonePresent=false");
        assert shape.contains("unknownIdentifiers=1; missingTokens=2; invalidEntries=2");
        assert !shape.contains("private-unknown-provider");
        assert LEGACY.smsRequestShape(loader, new Object[0]).equals("unexpectedArguments=true");
        assert LEGACY.smsRequestShape(loader, missing).equals("tokenListPresent=false");
    }

    private static void checkKnownStrings() throws Exception {
        var loader = MetadataCheck.class.getClassLoader();
        var repairs = LEGACY.runtimeStringRepairs(loader);
        var fixture = okhttp3.internal.connection.udV.ewVWKVT.class;
        assert repairs.size() == 2 : "Exclude final, instance, non-String, and missing fields";
        assert "".equals(repairs.get(fixture.getDeclaredField("PLXlOOMCGp")));
        assert "video/x-vnd.on2.vp9".equals(repairs.get(fixture.getDeclaredField("oiooMrpCpO")));
        assert okhttp3.internal.connection.udV.ewVWKVT.PLXlOOMCGp == null : "Resolution must not write fields";
        assert "already initialized".equals(okhttp3.internal.connection.udV.ewVWKVT.oiooMrpCpO);
    }

    private static void checkVideoEdits() {
        var landscape = CropRegion.portrait(1920, 1080);
        var size = landscape.outputSize(1920, 1080);
        assert size.getFirst() == 540 && size.getSecond() == 720;
        assert landscape.getLeft() > 0 && landscape.getRight() < 1;
        var portrait = CropRegion.portrait(1080, 1920);
        assert portrait.getTop() > 0 && portrait.getBottom() < 1;
        var nativeVideo = CropRegion.portrait(1080, 1440);
        assert nativeVideo.getLeft() == 0 && nativeVideo.getTop() == 0;
        assert nativeVideo.getRight() == 1 && nativeVideo.getBottom() == 1;
        var rotated = new CropRegion(.25f, .25f, .75f, .75f, 90).outputSize(1920, 1080);
        assert rotated.getFirst() == 406 && rotated.getSecond() == 720;
        var original = new VideoEdit(3954, 7954, landscape);
        var aligned = original.withDuration(2000).validateSource(8000);
        assert aligned.getStartMs() == 3954 && aligned.getEndMs() == 5954;
        assert aligned.getCrop() == original.getCrop();
        assert original.getEndMs() == 7954 : "Pair alignment must not mutate the selection snapshot";
        assert VideoEdit.initial(120000).getDurationMs() == 30000 : "Long sources can select a short interval";
        assert VideoEdit.initial(1).getDurationMs() == 1;
        assert aligned.withDuration(4000).validateSource(8000).getEndMs() == 7954;
        for (Runnable invalid : new Runnable[]{
                () -> new VideoEdit(-1, 1000, landscape),
                () -> new VideoEdit(1000, 1000, landscape),
                () -> new VideoEdit(0, 30001, landscape),
                () -> aligned.withDuration(5000).validateSource(8000),
                () -> new CropRegion(Float.NaN, 0, 1, 1, 0),
                () -> new CropRegion(1, 0, 0, 1, 0),
                () -> new CropRegion(0, 0, 1, 1, 45)}) {
            try { invalid.run(); throw new AssertionError("Invalid video edit was accepted"); }
            catch (IllegalArgumentException expected) { }
        }
    }

    private static void checkVersionMappings() throws Exception {
        assert LEGACY != null && CURRENT != null && LEGACY != CURRENT;
        assert KnownMappings.find("3.97.1", 3597523L) == null;
        assert KnownMappings.find("3.97.0", 3599414L) == null;
        assert KnownMappings.find("3.98.0", 3599414L) == null;
        assert KnownMappings.find(null, 3599414L) == null;
        for (var role : HostClass.values()) {
            assert !LEGACY.className(role).isBlank() && !CURRENT.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) {
            assert !LEGACY.methodName(role).isBlank() && !CURRENT.methodName(role).isBlank() : role;
        }
        assert LEGACY.className(HostClass.PostFeedState).equals("okg");
        assert CURRENT.className(HostClass.PostFeedState).equals("hlg");
        assert LEGACY.methodName(HostMethod.FlowFirst).equals("x");
        assert CURRENT.methodName(HostMethod.FlowFirst).equals("s");
        assert LEGACY.getRequiresRuntimeRecovery() && !CURRENT.getRequiresRuntimeRecovery();
        assert LEGACY.getLifecycleDexAsset() != null && CURRENT.getLifecycleDexAsset() == null;
        assert CURRENT.getLifecycleBindings().isEmpty();
        var loader = MetadataCheck.class.getClassLoader();
        assert CURRENT.runtimeStringRepairs(loader).isEmpty();
        assert CURRENT.bootstrapStringRepairs(loader).isEmpty();
        assert CURRENT.smsRequestConstructor(loader) == null;
        assert CURRENT.isAdViewClass(AdManagerViewFixture.class);
        var fields = CURRENT.sponsoredFeedFields(loader);
        var card = new hlg();
        card.e = new clg();
        card.h = new yki();
        assert fields.size() == 2 && fields.get(0).get(card) == card.e && fields.get(1).get(card) == card.h;
    }

    private static void checkAdSelectorBoundary() throws Exception {
        // A version-specific, verified nullable selection boundary, not a generic
        // ViewGroup hook or a coroutine that could remain suspended indefinitely.
        var loader = MetadataCheck.class.getClassLoader();
        assert LEGACY.resolveFeedAdSelector(loader) == null;
        var method = CURRENT.resolveFeedAdSelector(loader);
        assert method != null : "3.97.1 ad selector mapping missing";
        assert method.getDeclaringClass() == eg7.class;
        assert method.getParameterCount() == 1 && method.getParameterTypes()[0] == lp.class;
        assert method.getReturnType() == ko.class;
        assert !java.lang.reflect.Modifier.isStatic(method.getModifiers());
        assert method.invoke(new eg7(), new lp()) instanceof ko
                : "Fixture preserves non-null ad selection for the unhooked path";
        // Any class loader without the verified symbol shape must fail closed.
        assert CURRENT.resolveFeedAdSelector(new ClassLoader(null) {}) == null;
    }

    private static void checkLatestMapping() throws Exception {
        assert LATEST != null && LATEST != CURRENT && LATEST != LEGACY;
        assert LATEST.methodName(HostMethod.ComposeTraceBegin).equals("A");
        assert CURRENT.methodName(HostMethod.ComposeTraceBegin).equals("z");
        assert KnownMappings.find("3.98.0", 3600853L) == null;
        assert KnownMappings.find("3.97.1", 3600852L) == null;
        assert KnownMappings.find("3.98.1", 3600852L) == null;
        assert KnownMappings.find(null, 3600852L) == null;
        for (var role : HostClass.values()) {
            // The detail card no longer receives a separate GridCardAction.
            if (role != HostClass.GridCardAction) assert !LATEST.className(role).isBlank() : role;
        }
        var item = (a0i) LATEST.realMojiMenuItem(MetadataCheck.class.getClassLoader(), "Save", 42);
        assert item.title.equals("Save") && item.subtitle == null;
        assert item.icon == 42 && item.accessibility.equals("Save") && !item.destructive;
        var noIcon = (a0i) LATEST.realMojiMenuItem(MetadataCheck.class.getClassLoader(), "Save", null);
        assert noIcon.icon == null;
        assert LATEST.realMojiMenuClick(MetadataCheck.class.getClassLoader()).getDeclaringClass() == wif.class;
        var absent = new ClassLoader(null) {};
        assert LATEST.resolvePullDownGridCardComposable(absent) == null;
        assert LATEST.resolvePullDownGridMediaComposable(absent) == null;
        assert LATEST.resolveFeedAdSelector(absent) == null;
        assert LATEST.mediaOrientationMethod(absent) == null;
        assert LATEST.resolveTimelineBlurredCardComposable(absent) == null;
        assert LATEST.postMapSymbols(absent) == null;
    }

    private static void check3991Mapping() throws Exception {
        var mapping = KnownMappings.find("3.99.1", 3603560L);
        assert mapping != null;
        assert KnownMappings.find("3.99.1", 3603561L) == null;
        assert KnownMappings.find("3.98.0", 3603560L) == null;
        assert KnownMappings.find("3.99.2", 3603560L) == null;
        assert KnownMappings.find(null, 3603560L) == null;
        for (var role : HostClass.values()) {
            // The retired MemoryV2 DTO and old detail-card action are absent from this APK.
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        var absent = new ClassLoader(null) {};
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(MetadataCheck.class.getClassLoader());
        assert selector != null : "3.99.1 ad selector mapping missing";
        assert selector.getDeclaringClass() == nq7.class && selector.getName().equals("d");
        assert selector.getReturnType() == np.class && selector.getParameterTypes()[0] == pq.class;
        assert selector.invoke(new nq7(), new pq()) instanceof np;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(MetadataCheck.class.getClassLoader());
        assert ad != null : "3.99.1 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == h00.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 12 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == sqe.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31000Mapping() throws Exception {
        var mapping = KnownMappings.find("3.100.0", 3604882L);
        assert mapping != null;
        assert KnownMappings.find("3.100.0", 3604883L) == null;
        assert KnownMappings.find("3.99.1", 3604882L) == null;
        assert KnownMappings.find("3.100.1", 3604882L) == null;
        assert KnownMappings.find(null, 3604882L) == null;
        for (var role : HostClass.values()) {
            // The retired MemoryV2 DTO and old detail-card action remain absent from this APK.
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        var absent = new ClassLoader(null) {};
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(MetadataCheck.class.getClassLoader());
        assert selector != null : "3.100.0 ad selector mapping missing";
        assert selector.getDeclaringClass() == yt7.class && selector.getName().equals("d");
        assert selector.getReturnType() == lp.class && selector.getParameterTypes()[0] == nq.class;
        assert selector.invoke(new yt7(), new nq()) instanceof lp;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(MetadataCheck.class.getClassLoader());
        assert ad != null : "3.100.0 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == q00.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 12 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == wue.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31011Mapping() throws Exception {
        var mapping = KnownMappings.find("3.101.1", 3606462L);
        assert mapping != null;
        assert KnownMappings.find("3.101.1", 3606463L) == null;
        assert KnownMappings.find("3.100.0", 3606462L) == null;
        assert KnownMappings.find("3.101.2", 3606462L) == null;
        assert KnownMappings.find(null, 3606462L) == null;
        for (var role : HostClass.values()) {
            // The retired MemoryV2 DTO and old detail-card action remain absent from this APK.
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        var absent = new ClassLoader(null) {};
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(MetadataCheck.class.getClassLoader());
        assert selector != null : "3.101.1 ad selector mapping missing";
        assert selector.getDeclaringClass() == oy7.class && selector.getName().equals("d");
        assert selector.getReturnType() == jp.class && selector.getParameterTypes()[0] == lq.class;
        assert selector.invoke(new oy7(), new lq()) instanceof jp;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(MetadataCheck.class.getClassLoader());
        assert ad != null : "3.101.1 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == x00.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 12 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == n0f.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31020Mapping() throws Exception {
        var mapping = KnownMappings.find("3.102.0", 3606719L);
        assert mapping != null;
        assert KnownMappings.find("3.102.0", 3606720L) == null;
        assert KnownMappings.find("3.101.1", 3606719L) == null;
        assert KnownMappings.find("3.102.1", 3606719L) == null;
        assert KnownMappings.find(null, 3606719L) == null;
        for (var role : HostClass.values()) {
            // The retired MemoryV2 DTO and old detail-card action remain absent from this APK.
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        assert mapping.getMediaFlipBranch() == 4;
        assert mapping.getGridClickBranch() == 13;
        assert mapping.getGridCardBlurArgument() == 13;
        assert mapping.getHomeFeedPostFieldCount() == 14;
        assert mapping.className(HostClass.HomeFeedPost).equals("td8");
        assert mapping.className(HostClass.BlurredPostState).equals("qd8");
        assert mapping.className(HostClass.RegularPostState).equals("rd8");
        assert mapping.className(HostClass.PostViewState).equals("sd8");
        assert mapping.getRequiresRuntimeRecovery();
        assert mapping.getLifecycleBindings().size() == 11;
        assert mapping.getHostPairIpProgram() != null
                && mapping.getHostPairIpProgram().getStringPools().size() == 32;
        assert mapping.getSigningCertificateSha256() != null;
        var absent = new ClassLoader(null) {};
        assert mapping.feedPostBlurSwitchInvoke(absent) == null;
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(MetadataCheck.class.getClassLoader());
        assert selector != null : "3.102.0 ad selector mapping missing";
        assert selector.getDeclaringClass() == e88.class && selector.getName().equals("d");
        assert selector.getReturnType() == op.class && selector.getParameterTypes()[0] == qq.class;
        assert selector.invoke(new e88(), new qq()) instanceof op;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(MetadataCheck.class.getClassLoader());
        assert ad != null : "3.102.0 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == b10.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 12 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == mbf.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31030Mapping() throws Exception {
        var mapping = KnownMappings.find("3.103.0", 3607763L);
        assert mapping != null;
        assert KnownMappings.find("3.103.0", 3607764L) == null;
        assert KnownMappings.find("3.102.0", 3607763L) == null;
        assert KnownMappings.find("3.103.1", 3607763L) == null;
        assert KnownMappings.find(null, 3607763L) == null;
        for (var role : HostClass.values()) {
            // The retired MemoryV2 DTO, old detail-card action, and removed SponsoredPostState are absent in 3.103.0.
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel && role != HostClass.SponsoredPostState)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        assert mapping.getMediaFlipBranch() == 4;
        assert mapping.getGridClickBranch() == 13;
        assert mapping.getGridCardBlurArgument() == 13;
        assert mapping.getHomeFeedPostFieldCount() == 13;
        assert mapping.className(HostClass.HomeFeedPost).equals("je8");
        assert mapping.className(HostClass.BlurredPostState).equals("ge8");
        assert mapping.className(HostClass.RegularPostState).equals("he8");
        assert mapping.className(HostClass.PostViewState).equals("ie8");
        assert mapping.getRequiresRuntimeRecovery();
        assert mapping.getLifecycleBindings().size() == 11;
        assert mapping.getHostPairIpProgram() != null
                && mapping.getHostPairIpProgram().getStringPools().size() == 32;
        assert mapping.getSigningCertificateSha256() != null;
        assert mapping.repackagedLicenseCheck(MetadataCheck.class.getClassLoader()) == null;
        var loader = MetadataCheck.class.getClassLoader();
        var sponsored = mapping.sponsoredFeedFields(loader);
        var card = new mzh();
        card.e = new hzh();
        assert sponsored.size() == 1 && sponsored.get(0).get(card) == card.e;
        var absent = new ClassLoader(null) {};
        assert mapping.feedPostBlurSwitchInvoke(absent) == null;
        assert mapping.feedSyncSymbols(absent) == null;
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(loader);
        assert selector != null : "3.103.0 ad selector mapping missing";
        assert selector.getDeclaringClass() == e98.class && selector.getName().equals("d");
        assert selector.getReturnType() == rp.class && selector.getParameterTypes()[0] == tq.class;
        assert selector.invoke(new e98(), new tq()) instanceof rp;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(loader);
        assert ad != null : "3.103.0 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == f10.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 12 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == wcf.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31040Mapping() throws Exception {
        var mapping = KnownMappings.find("3.104.0", 3609504L);
        assert mapping != null : "Missing 3.104.0 mapping";
        assert KnownMappings.isSupportedVersion("3.104.0", 3609504L);
        assert !mapping.isKnownVersion("3.104.0", 3609505L);
        for (var role : HostClass.values()) {
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel && role != HostClass.SponsoredPostState)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        assert mapping.getMediaFlipBranch() == 4;
        assert mapping.getGridClickBranch() == 13;
        assert mapping.getGridCardBlurArgument() == 13;
        assert mapping.getHomeFeedPostFieldCount() == 13;
        assert mapping.className(HostClass.HomeFeedPost).equals("jg8");
        assert mapping.className(HostClass.BlurredPostState).equals("gg8");
        assert mapping.className(HostClass.RegularPostState).equals("hg8");
        assert mapping.className(HostClass.PostViewState).equals("ig8");
        assert mapping.getRequiresRuntimeRecovery();
        assert mapping.getLifecycleBindings().size() == 11;
        assert mapping.getHostPairIpProgram() != null
                && mapping.getHostPairIpProgram().getStringPools().size() == 32;
        assert mapping.getSigningCertificateSha256() != null;
        assert mapping.repackagedLicenseCheck(MetadataCheck.class.getClassLoader()) == null;
        var loader = MetadataCheck.class.getClassLoader();
        var sponsored = mapping.sponsoredFeedFields(loader);
        var card = new g6i();
        card.e = new b6i();
        assert sponsored.size() == 1 && sponsored.get(0).get(card) == card.e;
        var absent = new ClassLoader(null) {};
        assert mapping.feedPostBlurSwitchInvoke(absent) == null;
        assert mapping.feedSyncSymbols(absent) == null;
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(loader);
        assert selector != null : "3.104.0 ad selector mapping missing";
        assert selector.getDeclaringClass() == ab8.class && selector.getName().equals("d");
        assert selector.getReturnType() == zp.class && selector.getParameterTypes()[0] == br.class;
        assert selector.invoke(new ab8(), new br()) instanceof zp;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(loader);
        assert ad != null : "3.104.0 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == p10.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 12 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == hjf.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31051Mapping() throws Exception {
        var mapping = KnownMappings.find("3.105.1", 3611068L);
        assert mapping != null : "Missing 3.105.1 mapping";
        assert KnownMappings.isSupportedVersion("3.105.1", 3611068L);
        assert !mapping.isKnownVersion("3.105.1", 3611069L);
        assert KnownMappings.find("3.105.1", 3611069L) == null;
        assert KnownMappings.find("3.104.0", 3611068L) == null;
        assert KnownMappings.find("3.105.2", 3611068L) == null;
        assert KnownMappings.find(null, 3611068L) == null;
        for (var role : HostClass.values()) {
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel && role != HostClass.SponsoredPostState)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        assert mapping.getMediaFlipBranch() == 4;
        assert mapping.getGridClickBranch() == 13;
        assert mapping.getGridCardBlurArgument() == 13;
        assert mapping.getHomeFeedPostFieldCount() == 13;
        assert mapping.className(HostClass.HomeFeedPost).equals("ef8");
        assert mapping.className(HostClass.BlurredPostState).equals("bf8");
        assert mapping.className(HostClass.RegularPostState).equals("cf8");
        assert mapping.className(HostClass.PostViewState).equals("df8");
        assert mapping.className(HostClass.PostFeedState).equals("y2i");
        assert mapping.className(HostClass.SponsoredPost).equals("t2i");
        assert mapping.className(HostClass.FeedBlurOptions).equals("le8");
        assert mapping.className(HostClass.HomeFeedMapper).equals("sd8");
        assert mapping.className(HostClass.HomeFeed).equals("rha");
        assert mapping.className(HostClass.CorePost).equals("is5");
        assert mapping.className(HostClass.User).equals("xsp");
        assert mapping.className(HostClass.PostSender).equals("pnm");
        assert mapping.className(HostClass.PostRepository).equals("t9f");
        assert mapping.className(HostClass.UnsentPostRepository).equals("yl7");
        assert mapping.className(HostClass.UnsentPost).equals("jgp");
        assert mapping.className(HostClass.CreatePostContinuation).equals("n9f");
        assert mapping.className(HostClass.UploadFailure).equals("CompressionTooBigException");
        assert mapping.className(HostClass.CameraOriginParser).equals("v7o");
        assert mapping.className(HostClass.SecondaryCameraOriginParser).equals("kin");
        assert mapping.className(HostClass.CameraViewModel).equals("hw2");
        assert mapping.className(HostClass.LocationRepository).equals("yec");
        assert mapping.className(HostClass.Function0).equals("yn9");
        assert mapping.className(HostClass.Function1).equals("co9");
        assert mapping.className(HostClass.Function2).equals("eo9");
        assert mapping.getRequiresRuntimeRecovery();
        assert mapping.getLifecycleBindings().size() == 11;
        assert mapping.getHostPairIpProgram() != null
                && mapping.getHostPairIpProgram().getStringPools().size() == 32;
        assert mapping.getSigningCertificateSha256() != null;
        assert mapping.repackagedLicenseCheck(MetadataCheck.class.getClassLoader()) == null;
        var loader = MetadataCheck.class.getClassLoader();
        var sponsored = mapping.sponsoredFeedFields(loader);
        var card = new y2i();
        card.e = new t2i();
        assert sponsored.size() == 1 && sponsored.get(0).get(card) == card.e;
        var sms = mapping.smsRequestConstructor(loader);
        assert sms != null && sms.getDeclaringClass() == anl.class;
        var provider = mapping.resolveCurrentUserProvider(loader);
        assert provider.getFirst() == lx9.class && provider.getSecond() != null;
        var absent = new ClassLoader(null) {};
        assert mapping.feedPostBlurSwitchInvoke(absent) == null;
        assert mapping.feedSyncSymbols(absent) == null;
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(loader);
        assert selector != null : "3.105.1 ad selector mapping missing";
        assert selector.getDeclaringClass() == t98.class && selector.getName().equals("d");
        assert selector.getReturnType() == kp.class && selector.getParameterTypes()[0] == cs.class;
        assert selector.invoke(new t98(), new cs()) instanceof kp;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(loader);
        assert ad != null : "3.105.1 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == o20.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 13 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == ggf.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert ad.getParameterTypes()[7] == yn9.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void check31060Mapping() throws Exception {
        var mapping = KnownMappings.find("3.106.0", 3611214L);
        assert mapping != null : "Missing 3.106.0 mapping";
        assert KnownMappings.isSupportedVersion("3.106.0", 3611214L);
        assert !mapping.isKnownVersion("3.106.0", 3611215L);
        assert KnownMappings.find("3.106.0", 3611215L) == null;
        assert KnownMappings.find("3.105.1", 3611214L) == null;
        assert KnownMappings.find("3.106.1", 3611214L) == null;
        assert KnownMappings.find(null, 3611214L) == null;
        for (var role : HostClass.values()) {
            if (role != HostClass.GridCardAction && role != HostClass.FeedPostRemoteModel && role != HostClass.SponsoredPostState)
                assert !mapping.className(role).isBlank() : role;
        }
        for (var role : HostMethod.values()) assert !mapping.methodName(role).isBlank() : role;
        assert mapping.getMediaFlipBranch() == 8;
        assert mapping.getGridClickBranch() == 13;
        assert mapping.getGridCardBlurArgument() == 13;
        assert mapping.getHomeFeedPostFieldCount() == 13;
        assert mapping.getPostContentsArity() == 6;
        assert mapping.getPublishedPostIdField().equals("a");
        assert mapping.className(HostClass.HomeFeedPost).equals("zj8");
        assert mapping.className(HostClass.BlurredPostState).equals("wj8");
        assert mapping.className(HostClass.RegularPostState).equals("xj8");
        assert mapping.className(HostClass.PostViewState).equals("yj8");
        assert mapping.className(HostClass.PostFeedState).equals("wai");
        assert mapping.className(HostClass.SponsoredPost).equals("rai");
        assert mapping.className(HostClass.FeedBlurOptions).equals("gj8");
        assert mapping.className(HostClass.HomeFeedMapper).equals("ni8");
        assert mapping.className(HostClass.HomeFeed).equals("hna");
        assert mapping.className(HostClass.CorePost).equals("zv5");
        assert mapping.className(HostClass.User).equals("v4q");
        assert mapping.className(HostClass.PostSender).equals("gym");
        assert mapping.className(HostClass.PostRepository).equals("fhf");
        assert mapping.className(HostClass.UnsentPostRepository).equals("rx5");
        assert mapping.className(HostClass.UnsentPost).equals("dsp");
        assert mapping.className(HostClass.CreatePostContinuation).equals("zgf");
        assert mapping.className(HostClass.CurrentUserProvider).equals("r2a");
        assert mapping.className(HostClass.ResultSuccess).equals("sro");
        assert mapping.className(HostClass.BtsMedia).equals("bci");
        assert mapping.className(HostClass.UploadFailure).equals("CompressionTooBigException");
        assert mapping.className(HostClass.CameraOriginParser).equals("zkm");
        assert mapping.className(HostClass.SecondaryCameraOriginParser).equals("iqm");
        assert mapping.className(HostClass.CameraViewModel).equals("dz2");
        assert mapping.className(HostClass.LocationRepository).equals("ulc");
        assert mapping.className(HostClass.Function0).equals("ht9");
        assert mapping.className(HostClass.Function1).equals("lt9");
        assert mapping.className(HostClass.Function2).equals("nt9");
        assert mapping.methodName(HostMethod.ImmutableListCopy).equals("u");
        assert mapping.methodName(HostMethod.KoinApplication).equals("B");
        assert mapping.methodName(HostMethod.FlowFirst).equals("w");
        assert mapping.methodName(HostMethod.SecondaryCameraOrigin).equals("W");
        assert mapping.methodName(HostMethod.CameraOrigin).equals("X");
        assert mapping.methodName(HostMethod.KoinResolve).equals("e");
        assert mapping.methodName(HostMethod.ComposeTraceBegin).equals("B");
        assert mapping.getRequiresRuntimeRecovery();
        assert mapping.getLifecycleBindings().size() == 11;
        assert mapping.getHostPairIpProgram() != null
                && mapping.getHostPairIpProgram().getStringPools().size() == 32;
        assert mapping.getSigningCertificateSha256() != null;
        assert mapping.repackagedLicenseCheck(MetadataCheck.class.getClassLoader()) == null;
        var loader = MetadataCheck.class.getClassLoader();
        var sponsored = mapping.sponsoredFeedFields(loader);
        var card = new wai();
        card.e = new rai();
        assert sponsored.size() == 1 && sponsored.get(0).get(card) == card.e;
        var sms = mapping.smsRequestConstructor(loader);
        assert sms != null && sms.getDeclaringClass() == hxl.class;
        var provider = mapping.resolveCurrentUserProvider(loader);
        assert provider.getFirst() == r2a.class && provider.getSecond() != null;
        assert provider.getSecond().getParameterTypes()[0] == zo5.class;
        var blurSwitch = mapping.feedPostBlurSwitchInvoke(loader);
        assert blurSwitch != null && blurSwitch.getDeclaringClass() == abg.class;
        assert blurSwitch.getName().equals("invoke");
        assert mapping.realMojiMenuClick(loader).getDeclaringClass() == pji.class;
        var postContract = mapping.officialPostObservationContract(loader);
        assert postContract.getCreateContinuationClass() == zgf.class;
        assert postContract.getPendingCoreField().getName().equals("r");
        assert postContract.getPublishMethods().size() == 1
                && postContract.getPublishMethods().get(0).getDeclaringClass() == fhf.class;
        assert postContract.getUnsentSaveMethods().size() == 1
                && postContract.getUnsentSaveMethods().get(0).getDeclaringClass() == rx5.class;
        var absent = new ClassLoader(null) {};
        assert mapping.feedPostBlurSwitchInvoke(absent) == null;
        assert mapping.feedSyncSymbols(absent) == null;
        assert mapping.resolvePullDownGridCardComposable(absent) == null;
        assert mapping.resolvePullDownGridMediaComposable(absent) == null;
        assert mapping.postMapSymbols(absent) == null;
        var selector = mapping.resolveFeedAdSelector(loader);
        assert selector != null : "3.106.0 ad selector mapping missing";
        assert selector.getDeclaringClass() == ke8.class && selector.getName().equals("d");
        assert selector.getReturnType() == lp.class && selector.getParameterTypes()[0] == wt.class;
        assert selector.invoke(new ke8(), new wt()) instanceof lp;
        assert mapping.resolveFeedAdSelector(absent) == null;
        var ad = mapping.resolveNativeAdComposable(loader);
        assert ad != null : "3.106.0 native Compose ad mapping missing";
        assert ad.getDeclaringClass() == g40.class && ad.getName().equals("a");
        assert ad.getParameterCount() == 13 && ad.getReturnType() == Void.TYPE;
        assert ad.getParameterTypes()[0] == rnf.class;
        assert ad.getParameterTypes()[6] == androidx.compose.ui.Modifier.class;
        assert ad.getParameterTypes()[7] == lt9.class;
        assert mapping.resolveNativeAdComposable(absent) == null;
    }

    private static void checkRepackagedLicenseCompatibility() throws Exception {
        var loader = MetadataCheck.class.getClassLoader();
        assert LEGACY.repackagedLicenseCheck(loader) == null : "Never alter original 3.97.0 license behavior";
        var method = CURRENT.repackagedLicenseCheck(loader);
        assert method != null : "Missing 3.97.1 PairIP entrypoint";
        assert method.getDeclaringClass() == com.pairip.licensecheck.LicenseClient.class;
        assert method.getName().equals("checkLicense");
        assert method.getReturnType() == Void.TYPE;
        assert java.lang.reflect.Modifier.isStatic(method.getModifiers());
        assert method.getParameterCount() == 1
                && method.getParameterTypes()[0] == android.content.Context.class;
        assert CURRENT.repackagedLicenseCheck(new ClassLoader(null) {}) == null
                : "No unsafe fallback when exact PairIP class is absent";
        com.pairip.licensecheck.LicenseClient.checkLicense(new android.content.Context());
    }

    private static void checkAdClassification() throws Exception {
        assert LEGACY.isAdViewClass(AdManagerViewFixture.class)
                : "SDK subclasses must remain hidden";
        assert !LEGACY.isAdViewClass(OrdinaryAdViewNamedFixture.class)
                : "An ad-like name is not evidence that a view is an advertisement";
        assert !LEGACY.isAdViewClass(Object.class);
        var loader = MetadataCheck.class.getClassLoader();
        var fields = LEGACY.sponsoredFeedFields(loader);
        assert fields.size() == 2;
        var ordinary = new okg();
        for (var field : fields) assert field.get(ordinary) == null;
        var loading = new okg();
        loading.e = new jkg();
        assert fields.get(0).get(loading) == loading.e : "Catch a sponsored card before its loaded state exists";
        assert fields.get(1).get(loading) == null;
        var loaded = new okg();
        loaded.h = new eki();
        assert fields.get(1).get(loaded) == loaded.h;
    }

    public static final class RealMojiFixture {
        public String a = "reaction-id", b = "owner-id", c = "笞｡", e = "https://cdn.bereal.network/first.jpg", f = "owner";
        public long h = 1_759_655_091_573L;
    }

    private static byte[] atom(String name, byte[] payload) throws Exception {
        var output = new ByteArrayOutputStream();
        var data = new DataOutputStream(output);
        data.writeInt(8 + payload.length); data.writeBytes(name); data.write(payload);
        return output.toByteArray();
    }
}

// The 3.97.1 APK maps its nullable Native/MREC ad selector to eg7.c(lp): ko?.
// No SDK/host code is run in this reflection fixture.
class eg7 { public ko c(lp placement) { return new ko(); } }
class lp {}
class ko {}

// 3.99.1 moved the same nullable ad boundary to d; c is now a coroutine operation.
class nq7 { public np d(pq placement) { return new np(); } }
class pq {}
class np {}
class sqe {}
interface a49 {}
class h00 {
    public static void a(sqe state, a49 action1, a49 action2, a49 action3, a49 action4, a49 action5,
                         androidx.compose.ui.Modifier modifier, androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}

// 3.100.0 ad selector returns lp for nq placement; q00 renders wue ad cards.
class yt7 { public lp d(nq placement) { return new lp(); } }
class nq {}
class wue {}
interface p79 {}
class q00 {
    public static void a(wue state, p79 action1, p79 action2, p79 action3, p79 action4, p79 action5,
                         androidx.compose.ui.Modifier modifier, androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}

// 3.101.1 ad selector returns jp for lq placement; x00 renders n0f ad cards.
class oy7 { public jp d(lq placement) { return new jp(); } }
class lq {}
class jp {}
class n0f {}
interface jc9 {}
class x00 {
    public static void a(n0f state, jc9 action1, jc9 action2, jc9 action3, jc9 action4, jc9 action5,
                         androidx.compose.ui.Modifier modifier, androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}

// 3.102.0 ad selector returns op for qq placement; b10 renders mbf ad cards.
class e88 { public op d(qq placement) { return new op(); } }
class qq {}
class op {}
class mbf {}
interface bm9 {}
class b10 {
    public static void a(mbf state, bm9 action1, bm9 action2, bm9 action3, bm9 action4, bm9 action5,
                         androidx.compose.ui.Modifier modifier, androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}

// 3.103.0 ad selector returns rp for tq placement; f10 renders wcf ad cards; mzh.e is hzh (h became boolean).
class e98 { public rp d(tq placement) { return new rp(); } }
class tq {}
class rp {}
class wcf {}
interface jn9 {}
class f10 {
    public static void a(wcf state, jn9 action1, jn9 action2, jn9 action3, jn9 action4, jn9 action5,
                         androidx.compose.ui.Modifier modifier, androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}
class mzh { public hzh e; public boolean h; }
class hzh {}

// 3.104.0 ad selector returns zp for br placement; p10 renders hjf ad cards; g6i.e is b6i.
class ab8 { public zp d(br placement) { return new zp(); } }
class br {}
class zp {}
class hjf {}
interface pp9 {}
class p10 {
    public static void a(hjf state, pp9 action1, pp9 action2, pp9 action3, pp9 action4, pp9 action5,
                         androidx.compose.ui.Modifier modifier, androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}
class g6i { public b6i e; public boolean h; }
class b6i {}

// 3.105.1 ad selector returns kp for cs placement; o20 renders ggf ad cards; y2i.e is t2i.
class t98 { public kp d(cs placement) { return new kp(); } }
class cs {}
class kp {}
class ggf {}
interface yn9 {}
class o20 {
    public static void a(ggf state, yn9 action1, yn9 action2, yn9 action3, yn9 action4, yn9 action5,
                         androidx.compose.ui.Modifier modifier, yn9 action7,
                         androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}
class y2i { public t2i e; }
class t2i {}

// 3.105.1 SMS request and current-user provider reflection fixtures.
class anl {
    private String deviceId, stableDeviceId, phoneNumber;
    private java.util.List<?> tokens;
    anl(String deviceId, String stableDeviceId, String phoneNumber, java.util.ArrayList<?> tokens) {
        this.deviceId = deviceId;
        this.stableDeviceId = stableDeviceId;
        this.phoneNumber = phoneNumber;
        this.tokens = tokens;
    }
}
interface il5 {
    void resumeWith(Object value);
    Object getContext();
}
class lx9 { public Object a(il5 continuation) { return null; } }

class AdManagerViewFixture extends com.google.android.gms.ads.BaseAdView {}
class OrdinaryAdViewNamedFixture {}
class okg { public jkg e; public eki h; }
class jkg {}
class eki {}
class hlg { public clg e; public yki h; }
class clg {}
class yki {}
class hj0 {
    private final String token, identifier;
    hj0(String token, String identifier) { this.token = token; this.identifier = identifier; }
}

// Native menu action is a marker interface; the download action must remain separate from delete/report.
interface ddi {}

// Exact 3.97.0 request signature; contains no real account or device data.
class mtj {
    private String deviceId, stableDeviceId, phoneNumber;
    private java.util.List<?> tokens;
    mtj(String deviceId, String stableDeviceId, String phoneNumber, java.util.ArrayList<?> tokens) {
        this.deviceId = deviceId;
        this.stableDeviceId = stableDeviceId;
        this.phoneNumber = phoneNumber;
        this.tokens = tokens;
    }
}

// 3.106.0 ad selector, native ad renderer, post pipeline and provider fixtures.
class ke8 { public lp d(wt placement) { return new lp(); } }
class wt {}
class rnf {}
interface ht9 { Object invoke(); }
interface lt9 { Object invoke(Object value); }
class g40 {
    public static void a(rnf state, ht9 action1, ht9 action2, ht9 action3, ht9 action4, ht9 action5,
                         androidx.compose.ui.Modifier modifier, lt9 action7,
                         androidx.compose.ui.graphics.Shape shape,
                         androidx.compose.runtime.internal.ComposableLambdaImpl content,
                         androidx.compose.runtime.Composer composer, int flags, int flags2) {
        throw new AssertionError("Resolving a renderer must not execute it");
    }
}
class wai { public rai e; }
class rai {}
class hxl {
    private String deviceId, stableDeviceId, phoneNumber;
    private java.util.List<?> tokens;
    hxl(String deviceId, String stableDeviceId, String phoneNumber, java.util.ArrayList<?> tokens) {
        this.deviceId = deviceId;
        this.stableDeviceId = stableDeviceId;
        this.phoneNumber = phoneNumber;
        this.tokens = tokens;
    }
}
interface zo5 {
    void resumeWith(Object value);
    Object getContext();
}
class r2a { public Object a(zo5 continuation) { return null; } }
class gbg {}
class abg {
    public gbg u;
    public Object invoke(Object first, Object second, Object third) { return null; }
}
class pji { public Object invoke(Object action) { return null; } }
class zv5 {}
class eq1 { public float aspectRatio; }
class zgf { public zv5 r; }
class fmh {}
class dsp {}
class fhf { public Object e(zv5 post, fmh payload, int retry, java.util.UUID id, zo5 continuation) { return null; } }
class rx5 { public Object s(dsp post, zo5 continuation) { return null; } }
class v4q {}
