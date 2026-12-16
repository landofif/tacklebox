package dev.landofif.tacklebox;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tacklebox runs next to FOE+ (docs/dev/foe-plus.md). A @Redirect on a class FOE+ also hooks drops its
 * change or ours depending on load order, and a cancel at HEAD hides the call from its hooks.
 */
class FoePlusCompatIntegrationTest {
    static final Path MIXIN = Path.of("src/main/java/dev/landofif/tacklebox/mixin");

    /** Vanilla classes FOE+ 1.1.14 has mixins on, by tacklebox's yarn name. */
    static final List<String> FOE_PLUS_TARGETS = List.of(
            "HandledScreen", "ChatHud", "ChatScreen", "ClientPlayNetworkHandler", "TextFieldWidget",
            "EntityRenderManager", "FishingBobberEntity", "FishingBobberEntityRenderer", "FishingBobberEntityState",
            "DrawContext", "InGameHud", "ArmorFeatureRenderer", "HeldItemRenderer", "ParticleManager", "Entity",
            "PlayerListHud", "BossBarHud", "PlayerEntityRenderer", "LivingEntityRenderer", "Screen");

    @Test
    void noRedirectOnAClassFoePlusHooks() throws IOException {
        try (var files = Files.list(MIXIN)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f);
                for (String target : FOE_PLUS_TARGETS) {
                    if (src.contains("@Mixin(" + target + ".class)")) {
                        assertFalse(src.contains("@Redirect"), f + " redirects in " + target + ", which FOE+ also hooks: use @WrapOperation");
                    }
                }
            }
        }
    }

    @Test
    void theBiteTitleIsNotCancelledBeforeOtherModsSeeIt() throws IOException {
        String src = Files.readString(MIXIN.resolve("InGameHudOverlayMixin.java"));
        int start = src.indexOf("private void tacklebox$title(");
        int end = src.indexOf("\n    }\n", start);
        assertTrue(start > 0 && end > start);
        assertFalse(src.substring(start, end).contains("cancel()"), "setTitle is cancelled at HEAD, FOE+ misses the bite");
        assertFalse(src.contains("@Inject(method = \"setTitle\", at = @At(\"HEAD\"), cancellable = true)"));
    }
}
