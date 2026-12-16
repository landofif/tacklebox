package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.hud.FishStats;
import dev.landofif.tacklebox.hud.FishStatsHud;
import dev.landofif.tacklebox.hud.TextHud;
import dev.landofif.tacklebox.trigger.Matcher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FOECollab's saved stats in the shape of luna's file (2026-12-15) imported once, then catches and real drop lines on top, the
 * rows of the hud, and the whole through a save.
 */
class FishStatsIntegrationTest {
    private static final UUID ME = UUID.fromString("4bb09b56-b73a-4dfe-b0ad-0bb4fe9621ed");

    private static final String LUNAS_FILE = """
            {
              "fishCaughtCount": 44135, "totalXP": 1.9312526E7, "totalValue": 3.278421E7,
              "variantCounts": {"alternate": 0, "normal": 44114, "albino": 12, "trophy": 3, "melanistic": 6},
              "rarityCounts": {"common": 13506, "epic": 9383, "rare": 13543, "mythical": 4673, "legendary": 3030},
              "fishSizeCounts": {"juvenile": 12486, "adult": 16750, "large": 12507, "baby": 1909, "gigantic": 483},
              "petCaughtCount": 121, "shardCaughtCount": 1365, "activeTime": 662870201, "timerPaused": false,
              "allFishCaughtCount": 225577, "allTotalXP": 1.9312526E7,
              "allRarityCounts": {"mythical": 12084, "epic": 46830, "legendary": 12667, "common": 75189, "rare": 77890},
              "allVariantCounts": {"trophy": 12, "melanistic": 29, "fabled": 3, "albino": 72, "normal": 44114},
              "allFishSizeCounts": {"large": 56994, "gigantic": 1952, "baby": 13016, "juvenile": 69842, "adult": 83050},
              "allPetCaughtCount": 121, "allShardCaughtCount": 1365, "allLightningBottleCount": 2, "allInfusionCapsuleCount": 1,
              "petDryStreak": 225396, "equippedPet": {"pet": "FOX", "lvl": 100}, "crewMembers": [], "activeQuests": {}
            }
            """;

    @Test
    void lunasFoecollabStatsImportOnceAndCountOn(@TempDir Path config) throws IOException {
        Path file = config.resolve("foe/stats/" + ME + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, LUNAS_FILE);
        TackleboxSettings s = new TackleboxSettings();
        s.sanitize();
        FishStats.onCatch(s.fishStats, "rare", "adult", "normal", 1_000); // counted before the import: kept

        assertEquals(0, FishStatsHud.importFrom(s, config, UUID.randomUUID()), "no file for another player");
        assertEquals(225_577, FishStatsHud.importFrom(s, config, ME));
        assertTrue(s.fishStatsImported);
        assertEquals(0, FishStatsHud.importFrom(s, config, ME), "never twice");
        assertEquals(225_578, s.fishStats.fish);
        assertEquals(77_891L, s.fishStats.rarity.get("rare"));
        assertEquals(72L, s.fishStats.variant.get("albino"));
        assertEquals(1L, s.fishStats.variant.get("normal"), "only the catch counted here: foecollab's normal count is left out");

        TackleboxSettings.get().fishStats = s.fishStats;
        assertTrue(FishStatsHud.onChat(Matcher.normalize("RARE CATCH! You pulled a 2x Subtropical Shard")));
        assertTrue(FishStatsHud.onChat(Matcher.normalize("PET DROP! You pulled a [COMMON] Eagle Pet")));
        assertFalse(FishStatsHud.onChat(Matcher.normalize("[93]  Wungle44 » RARE CATCH! You pulled a 3x Arid Shard")));
        FishStats.onCatch(s.fishStats, "mythical", "gigantic", "albino", 31_000);

        assertEquals(java.util.List.of(new TextHud.Row("fish caught", "225.58k"), new TextHud.Row("time", "184h 08m"),
                        new TextHud.Row("pets", "122"), new TextHud.Row("shards", "1,367"), new TextHud.Row("gigantic", "1,953"),
                        new TextHud.Row("albino", "73")),
                FishStats.rows(s.fishStats, Set.of("fish", "time", "pets", "shards", "gigantic", "albino"), 31_000));

        TackleboxSettings back = new Gson().fromJson(new Gson().toJson(s), TackleboxSettings.class);
        back.sanitize();
        assertEquals(225_579, back.fishStats.fish);
        assertEquals(1953L, back.fishStats.size.get("gigantic"));
        assertEquals(662_870_201 + 30_000, back.fishStats.activeMillis);
        assertTrue(back.fishStatsImported);
        assertEquals(0, back.fishStats.lastCatchAt, "the running stretch is not saved");
    }

    @Test
    void statsImportedBeforeTheTimeCameOverGetOnlyTheTime(@TempDir Path config) throws IOException {
        Path file = config.resolve("foe/stats/" + ME + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, LUNAS_FILE);
        // luna's settings after the first install (2026-12-15): counts imported, the hud's time 4 minutes
        TackleboxSettings s = new Gson().fromJson("{\"fishStatsImported\":true,\"fishStats\":{\"fish\":225600,\"activeMillis\":240000,\"timedFish\":20}}",
                TackleboxSettings.class);
        s.sanitize();
        assertFalse(s.fishStatsTimeImported);
        assertEquals(0, FishStatsHud.importFrom(s, config, ME), "no fish are added twice");
        assertTrue(s.fishStatsTimeImported);
        assertEquals(225_600, s.fishStats.fish);
        assertEquals(662_870_201 + 240_000, s.fishStats.activeMillis);
        assertEquals(44_155, s.fishStats.timedFish);
        assertEquals("184h 11m", FishStats.time(s.fishStats.activeMillis));
        long before = s.fishStats.activeMillis;
        FishStatsHud.importFrom(s, config, ME);
        assertEquals(before, s.fishStats.activeMillis, "the time comes over once");
    }

    @Test
    void oldSettingsGetTheHudOffWithFoecollabsRows() {
        TackleboxSettings old = new Gson().fromJson("{\"fishStatsHud\":null,\"fishStats\":null,\"fishStatsRows\":null}", TackleboxSettings.class);
        old.sanitize();
        assertFalse(old.fishStatsHud.on);
        assertFalse(old.fishStatsHud.heading);
        assertEquals(0, old.fishStats.fish);
        assertEquals(FishStats.DEFAULT_ROWS, old.fishStatsRows);
        assertFalse(old.fishStatsImported);
    }
}
