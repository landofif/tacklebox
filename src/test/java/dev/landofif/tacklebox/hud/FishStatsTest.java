package dev.landofif.tacklebox.hud;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FishStatsTest {
    private static final long T = 1_800_000_000_000L;

    @Test
    void aCatchCountsItsRaritySizeAndVariant() {
        FishStats.Data d = new FishStats.Data();
        FishStats.onCatch(d, "mythical", "gigantic", "albino", T);
        FishStats.onCatch(d, "common", "adult", "normal", T + 10_000);
        FishStats.onCatch(d, "", "", "", T + 20_000);
        assertEquals(3, d.fish);
        assertEquals(1L, d.rarity.get("mythical"));
        assertEquals(1L, d.size.get("gigantic"));
        assertEquals(1L, d.variant.get("albino"));
        assertFalse(d.rarity.containsKey(""), "an unknown rarity is only a fish");
    }

    @Test
    void theClockRunsBetweenCatchesAndPausesAfterAMinute() {
        FishStats.Data d = new FishStats.Data();
        FishStats.onCatch(d, "rare", "adult", "normal", T);
        assertEquals(0, d.activeMillis, "the first catch only starts the clock");
        FishStats.onCatch(d, "rare", "adult", "normal", T + 30_000);
        assertEquals(30_000, d.activeMillis);
        assertEquals(40_000, FishStats.active(d, T + 40_000), "the running stretch shows while it is not paused");
        assertEquals(30_000, FishStats.active(d, T + 30_000 + FishStats.PAUSE_MS + 1), "paused after a minute without a catch");
        FishStats.onCatch(d, "rare", "adult", "normal", T + 5 * 60_000);
        assertEquals(30_000, d.activeMillis, "the gap of a pause is not counted");
        assertEquals(1, d.timedFish);
    }

    @Test
    void fishPerHourIsTheCatchesInsideTheCountedTime() {
        FishStats.Data d = new FishStats.Data();
        for (int i = 0; i <= 30; i++) {
            FishStats.onCatch(d, "rare", "adult", "normal", T + i * 12_000L); // one every 12 s
        }
        assertEquals(300, FishStats.perHour(d));
        assertEquals(-1, FishStats.perHour(new FishStats.Data()), "nothing to say before a minute was counted");
    }

    @Test
    void dropLinesCountPetsShardsBottlesAndCapsules() {
        FishStats.Data d = new FishStats.Data();
        assertTrue(FishStats.onChat(d, "PET DROP! You pulled a [COMMON] Eagle Pet"));
        assertTrue(FishStats.onChat(d, "RARE CATCH! You pulled a 3x Subtropical Shard"));
        assertTrue(FishStats.onChat(d, "RARE CATCH! You pulled a Lightning in a Bottle!"));
        assertTrue(FishStats.onChat(d, "RARE CATCH! You pulled 1x Infusion Capsule"));
        assertFalse(FishStats.onChat(d, "PET DROP! Wolfpack5200 caught a Duck Pet"), "someone else's drop");
        assertFalse(FishStats.onChat(d, "RARE CATCH! You pulled 1x Prospecting Amulet"));
        assertEquals(1, d.pets);
        assertEquals(3, d.shards);
        assertEquals(1, d.bottles);
        assertEquals(1, d.capsules);
    }

    @Test
    void rowsFollowTheSwitchesInAFixedOrder() {
        FishStats.Data d = new FishStats.Data();
        d.fish = 225_577;
        d.size.put("gigantic", 1952L);
        d.variant.put("albino", 72L);
        List<TextHud.Row> rows = FishStats.rows(d, Set.of("albino", "fish", "gigantic", "rate"), T);
        assertEquals(List.of(new TextHud.Row("fish caught", "225.58k"), new TextHud.Row("fish per hour", "-"),
                new TextHud.Row("gigantic", "1,952"), new TextHud.Row("albino", "72")), rows);
        assertTrue(FishStats.rows(d, Set.of(), T).isEmpty());
    }

    @Test
    void theDefaultsAreTheRowsOfFoecollabsTracker() {
        assertEquals(Set.of("time", "rate", "shards", "gigantic", "albino", "melanistic", "trophy"), FishStats.DEFAULT_ROWS);
        for (String k : FishStats.DEFAULT_ROWS) {
            assertTrue(FishStats.ROWS.stream().anyMatch(r -> r.key().equals(k)), k);
        }
    }

    @Test
    void numbersAndTimeReadShort() {
        assertEquals("9,999", FishStats.number(9999));
        assertEquals("10k", FishStats.number(10_000));
        assertEquals("1.55m", FishStats.number(1_547_700));
        assertEquals("0m", FishStats.time(59_000));
        assertEquals("184h 07m", FishStats.time(662_870_201));
    }

    @Test
    void foecollabsAllTimeSetIsImportedWithoutItsNormalCount() {
        FishStats.Data d = FishStats.fromFoeCollab(JsonParser.parseString("""
                {"fishCaughtCount": 44135, "timerFishCaughtCount": 44135, "allFishCaughtCount": 225577, "activeTime": 662870201,
                 "allRarityCounts": {"mythical": 12084, "common": 75189},
                 "allVariantCounts": {"trophy": 12, "fabled": 3, "normal": 44114},
                 "allFishSizeCounts": {"gigantic": 1952},
                 "allPetCaughtCount": 121, "allShardCaughtCount": 1365, "allLightningBottleCount": 2, "allInfusionCapsuleCount": 1}
                """).getAsJsonObject());
        assertNotNull(d);
        assertEquals(225_577, d.fish);
        assertEquals(12_084L, d.rarity.get("mythical"));
        assertEquals(3L, d.variant.get("fabled"));
        assertFalse(d.variant.containsKey("normal"));
        assertEquals(1952L, d.size.get("gigantic"));
        assertEquals(121, d.pets);
        assertEquals(1365, d.shards);
        assertEquals(662_870_201, d.activeMillis, "luna's 184 hours come over (2026-12-16: the hud said 4 minutes)");
        assertEquals(44_135, d.timedFish, "the time's own catches, so fish per hour stays the tracker's");
        assertEquals(240, FishStats.perHour(d));
    }

    @Test
    void anOlderFileWithOnlyTheTrackerSetStillImports() {
        FishStats.Data d = FishStats.fromFoeCollab(JsonParser.parseString(
                "{\"fishCaughtCount\": 250, \"rarityCounts\": {\"epic\": 42, \"rare\": \"x\"}}").getAsJsonObject());
        assertEquals(250, d.fish);
        assertEquals(42L, d.rarity.get("epic"));
        assertFalse(d.rarity.containsKey("rare"), "a count that is not a number is left out");
        assertNull(FishStats.fromFoeCollab(JsonParser.parseString("{\"fishCaughtCount\": 0}").getAsJsonObject()));
    }
}
