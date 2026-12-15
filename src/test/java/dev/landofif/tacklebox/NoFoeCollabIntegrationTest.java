package dev.landofif.tacklebox;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tacklebox stands alone: no mixin, class lookup, texture or mod entry reaches into foecollab. */
class NoFoeCollabIntegrationTest {
    static final Path SRC = Path.of("src/main");

    @Test
    void theModEntryNamesOnlyItsOwnMixins() throws IOException {
        JsonObject mod = JsonParser.parseString(Files.readString(SRC.resolve("resources/fabric.mod.json"))).getAsJsonObject();
        assertFalse(mod.toString().toLowerCase().contains("foecollab"));
        assertEquals("[\"tacklebox.mixins.json\"]", mod.getAsJsonArray("mixins").toString());
        assertFalse(Files.exists(SRC.resolve("resources/tacklebox.foecollab.mixins.json")));
    }

    @Test
    void noCodeReachesIntoFoecollab() throws IOException {
        try (var files = Files.walk(SRC.resolve("java"))) {
            for (Path f : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f);
                assertFalse(src.contains("io.github.foecollab"), f.toString());
                assertFalse(src.contains("Identifier.of(\"foecollab\""), f.toString());
                assertFalse(src.contains("tacklebox.compat"), f.toString());
            }
        }
        assertFalse(Files.exists(SRC.resolve("java/dev/landofif/tacklebox/compat")));
        assertFalse(Files.exists(SRC.resolve("java/dev/landofif/tacklebox/foemixin")));
    }

    @Test
    void theOldEquipmentLookBecomesTheModsOwn() {
        TackleboxSettings s = new com.google.gson.Gson().fromJson("{\"equipLook\": \"DEFAULT\", \"lookVersion\": 1}", TackleboxSettings.class);
        s.sanitize();
        assertEquals(TackleboxSettings.BoxLook.HYPR, s.equipLook);
        assertEquals(s.equipSpacing, s.equipPitch());
        assertTrue(s.equipSpacing >= 16 && s.equipSpacing <= 26);
    }
}
