package za.co.neroland.neroruins.telemetry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.sentry.SentryEvent;

import org.junit.jupiter.api.Test;

/** Which mixin crashes the telemetry filter drops as another mod's, and which it still reports. */
class ForeignMixinFailureTest {

    private static final String WORLD_LIST =
            "net.minecraft.client.gui.screens.worldselection.WorldSelectionList$WorldListEntry";

    private static String failed(String target) {
        return "java.lang.RuntimeException: Mixin transformation of " + target + " failed";
    }

    /** What the JVM throws on every call after the first: the message is kept, the cause is not. */
    private static SentryEvent relinked(String target) {
        return new SentryEvent(new RuntimeException("mouseClicked event handler",
                new BootstrapMethodError(failed(target))));
    }

    @Test
    void dropsAForeignTargetWhoseCauseTheJvmLeftOut() {
        assertTrue(ForeignMixinFailure.matches(relinked(WORLD_LIST)));
    }

    @Test
    void reportsEveryTargetOfOurOwnMixins() {
        for (String target : ForeignMixinFailure.OWN_TARGETS) {
            assertFalse(ForeignMixinFailure.matches(relinked(target)), target);
        }
        assertFalse(ForeignMixinFailure.matches(relinked("za.co.neroland.neroruins.Example")));
    }

    @Test
    void reportsATargetItCannotRead() {
        assertFalse(ForeignMixinFailure.matches(relinked("net.minecraft.class_528$class_4272")));
    }

    @Test
    void reportsWhenACauseIsStillThere() {
        BootstrapMethodError error = new BootstrapMethodError(failed(WORLD_LIST), new IllegalStateException("ours"));
        assertFalse(ForeignMixinFailure.matches(new SentryEvent(error)));
    }

    @Test
    void reportsOtherLinkageErrors() {
        assertFalse(ForeignMixinFailure.matches(new SentryEvent(new NoSuchMethodError("foo()V"))));
        assertFalse(ForeignMixinFailure.matches(new SentryEvent()));
    }

    /** The first mixin NeroRuins ships must add its target to {@link ForeignMixinFailure#OWN_TARGETS}. */
    @Test
    void ownTargetsStayEmptyWhileThereAreNoMixins() throws IOException {
        JsonObject config = JsonParser.parseString(
                new String(resource("neroruins-common.mixins.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        int mixins = config.getAsJsonArray("mixins").size() + config.getAsJsonArray("client").size();
        assertEquals(mixins == 0, ForeignMixinFailure.OWN_TARGETS.isEmpty());
    }

    private static byte[] resource(String path) throws IOException {
        try (InputStream in = ForeignMixinFailureTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return in.readAllBytes();
        }
    }
}
