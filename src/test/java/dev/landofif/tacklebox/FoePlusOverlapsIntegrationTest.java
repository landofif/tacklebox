package dev.landofif.tacklebox;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.landofif.tacklebox.screen.SettingsPages;
import dev.landofif.tacklebox.util.ConfigBackups;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** The features FOE+ also has are gone (docs/dev/foe-plus.md): old settings still load, and their numbers are kept in a copy. */
class FoePlusOverlapsIntegrationTest {
    /** A settings file from before the removal, with some of the settings it dropped. */
    private static final String OLD = """
            {"levelBars": true, "hotbarLook": "HYPR", "bobberSkin": "DUCK", "travelMap": true, "votes": [1794930175600],
             "timersHud": {"on": true, "scale": 105}, "fishStats": {"fish": 225577}, "fishStatsImported": true,
             "timerMode": "BOTH", "presetsMenu": true, "itemSearch": false, "questsHud": true}
            """;

    private static Set<String> rows() {
        return SettingsPages.build().stream().flatMap(p -> p.tiles().stream()).flatMap(t -> t.rows().stream()).map(r -> r.name).collect(Collectors.toSet());
    }

    @Test
    void oldSettingsLoadAndKeepWhatStays() {
        TackleboxSettings s = new Gson().fromJson(OLD, TackleboxSettings.class);
        s.sanitize();
        assertEquals(TackleboxSettings.TimerMode.BOTH, s.timerMode);
        assertTrue(s.presetsMenu);
        assertFalse(s.itemSearch);
        assertTrue(s.questsHud);
    }

    @Test
    void theOldFileIsCopiedOnceBeforeItsNumbersAreDropped(@TempDir Path dir) throws IOException {
        Path settings = Files.writeString(dir.resolve("settings.json"), OLD);
        Path copy = dir.resolve("settings-before-foe-plus-removal.json");
        assertTrue(ConfigBackups.keepRemoved(settings));
        assertEquals(OLD, Files.readString(copy));

        Files.writeString(settings, "{\"questsHud\": true}"); // the first save without the removed settings
        assertFalse(ConfigBackups.keepRemoved(settings));
        Files.writeString(settings, "{\"fishStats\": {}}"); // an older jar was started in between
        assertFalse(ConfigBackups.keepRemoved(settings));
        assertEquals(OLD, Files.readString(copy), "the first copy stays");
    }

    @Test
    void newSettingsAreNotCopied(@TempDir Path dir) throws IOException {
        Path settings = Files.writeString(dir.resolve("settings.json"), new Gson().toJson(new TackleboxSettings()));
        assertFalse(ConfigBackups.keepRemoved(settings));
    }

    @Test
    void theirSettingsAreGoneAndTheKeptOnesAreThere() {
        Set<String> rows = rows();
        for (String gone : List.of("water rings", "chummer range ring", "rarity circles", "lure and bait uses", "short rank tags", "level progress hud",
                "hotbar look", "equipment hud", "catch title", "big catch moment", "travel map", "pet prices", "timers hud", "mini event hud",
                "event hud", "fish stats hud", "dry streak texts", "wrong gear warning",
                "pet drop", "shards", "other rare catch", "variant catch", "inventory almost full")) {
            assertFalse(rows.contains(gone), gone);
        }
        for (String kept : List.of("bobber timer", "presets screen", "item search", "command buttons", "hide foe+ buttons")) {
            assertTrue(rows.contains(kept), kept);
        }
    }

    @Test
    void everyListedMixinExists() throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(Path.of("src/main/resources/tacklebox.mixins.json"))).getAsJsonObject();
        json.getAsJsonArray("client").forEach(m -> assertTrue(
                Files.exists(Path.of("src/main/java/dev/landofif/tacklebox/mixin/" + m.getAsString() + ".java")), m.getAsString()));
    }
}
