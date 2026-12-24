package dev.landofif.tacklebox.hud;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.SoundQueue;
import dev.landofif.tacklebox.display.TitleOverlay;
import dev.landofif.tacklebox.trigger.Alerts;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.trigger.TriggerStore;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What starts gives one line, once: events from chat lines, clocks, the inventory and the bait, and those lines as titles on screen. */
class AlertWatchTest {
    /** 02:00 UTC: an hour before a tackle shop restock, no moon seen lately. */
    private static final long NOW = Instant.parse("2026-12-20T02:00:00Z").toEpochMilli();
    private static final int EMPTY = 36;
    private final long savedRise = TackleboxSettings.get().moonRiseAt;

    @BeforeEach
    @AfterEach
    void clean() {
        AlertWatch.reset();
        ServerHud.reset();
        BoostsHud.onChat(Text.literal("FRENZY » The Fish Frenzy has ended at Kenai River"));
        ServerInfo.time = "";
        ServerInfo.ampm = "";
        TackleboxSettings.get().moonRiseAt = savedRise;
        TackleboxSettings.get().cryptidOff.clear();
        TriggerStore.all().clear();
        TitleOverlay.clear();
        Alerts.ALL.forEach(Alerts.Alert::reset);
        TriggerEngine.assumeFishOnMc = false;
    }

    private static List<String> look(long now) {
        AlertWatch.look(now, EMPTY, null);
        return AlertWatch.waiting();
    }

    private static void chat(String line) {
        ServerHud.onChat(Text.literal(line));
        BoostsHud.onChat(Text.literal(line));
    }

    @Test
    void nothingGoingOnSaysNothing() {
        assertEquals(List.of(), look(NOW));
    }

    @Test
    void anEventSaysSoOnceAndAgainWhenItComesBack() {
        chat("STORM » A Supercell has formed! (+150 Bite Speed)");
        assertEquals(List.of("TACKLEBOX » storm: supercell (anywhere lightning bottle 1/250)"), look(NOW));
        assertEquals(1, look(NOW + 500).size(), "still on: no second line");
        chat("STORM » The Supercell has dissipated!");
        look(NOW + 1000);
        chat("STORM » A Supercell has formed! (+150 Bite Speed)");
        assertEquals(2, look(NOW + 1500).size());
    }

    @Test
    void moonsAndWeatherSayWhatTheyGive() {
        chat("BLOOD MOON » A Blood Moon has risen! (+120 Bite Speed)");
        chat("RAINBOW » A Rainbow has appeared! (+500 Luck)");
        List<String> lines = look(NOW);
        assertTrue(lines.get(0).startsWith("TACKLEBOX » moon: Blood Moon (toledo rougarou 1/300"), lines.toString());
        assertTrue(lines.get(1).endsWith("(danube garaboncias 1/250)"), lines.toString());
    }

    @Test
    void theFabledFishIsGoneAndWhoGotIt() {
        for (String line : List.of("FABLED FISH EVENT", "Visit the Cypress Lake to")) {
            chat(line);
        }
        assertEquals(List.of("TACKLEBOX » fabled event at Cypress"), look(NOW));
        for (String line : List.of("FABLED FISH EVENT", "Caught by cnoble")) {
            chat(line);
        }
        assertEquals("TACKLEBOX » fabled caught by cnoble at Cypress", look(NOW + 500).get(1));
        assertEquals(2, look(NOW + 1000).size());
    }

    @Test
    void frenzyWithItsPlaceAndTime() throws ReflectiveOperationException {
        chat("FISH FRENZY » A Fish Frenzy is active at Kenai River (for 16m 56s)");
        List<String> lines = look(System.currentTimeMillis());
        var seen = BoostsHud.class.getDeclaredField("frenzySeen"); // stays for good in the game; FrenzyHudIntegrationTest counts on none
        seen.setAccessible(true);
        seen.setLong(null, 0);
        assertTrue(lines.contains("TACKLEBOX » fish frenzy at Kenai for 17m"), lines.toString());
    }

    @Test
    void cryptidHoursFollowTheClockAndTheirSwitch() {
        ServerInfo.time = "1:30";
        ServerInfo.ampm = "AM";
        assertEquals(List.of("TACKLEBOX » hours: bigfoot (cypress bigfoot 1/300)"), look(NOW));
        AlertWatch.reset();
        TackleboxSettings.get().cryptidOff.add("bigfoot");
        assertEquals(List.of(), look(NOW));
    }

    @Test
    void theShopsAndTheMoonAhead() {
        long restock = NOW + Timers.tackleIn(NOW);
        assertEquals(List.of(), look(restock - AlertWatch.SOON - 1000));
        assertEquals(List.of("TACKLEBOX » tackle shop in 5m"), look(restock - AlertWatch.SOON + 500));
        assertEquals(1, look(restock - 60_000).size(), "said once");
        AlertWatch.reset();

        TackleboxSettings.get().moonRiseAt = NOW - Cryptids.CYCLE + AlertWatch.SOON;
        assertEquals(List.of("TACKLEBOX » moon in 5m"), look(NOW));
        AlertWatch.reset();
        TackleboxSettings.get().moonRiseAt = NOW - 10 * Cryptids.CYCLE + AlertWatch.SOON;
        assertEquals(List.of(), look(NOW), "a rise that long ago is no good to count from");
        AlertWatch.reset();

        long midnight = Instant.parse("2026-12-21T00:00:00Z").toEpochMilli();
        TackleboxSettings.get().moonRiseAt = savedRise;
        look(midnight - 1000);
        assertTrue(look(midnight + 100).contains("TACKLEBOX » cosmetic store reset"));
    }

    @Test
    void baitAndSlotsRunLow() {
        TackleboxSettings s = TackleboxSettings.get();
        AlertWatch.look(NOW, s.alertSlotsAt + 1, new AlertWatch.Bait("Worm", s.alertBaitAt + 1));
        assertEquals(List.of(), AlertWatch.waiting());
        AlertWatch.look(NOW, s.alertSlotsAt, new AlertWatch.Bait("Worm", s.alertBaitAt));
        AlertWatch.look(NOW, s.alertSlotsAt - 1, new AlertWatch.Bait("Worm", s.alertBaitAt - 1));
        assertEquals(List.of("TACKLEBOX » bait low: Worm, 20 left", "TACKLEBOX » 5 slots left"), AlertWatch.waiting());
    }

    @Test
    void baitIsReadFromTheRod() {
        NbtCompound item = new NbtCompound(), data = new NbtCompound(), rod = new NbtCompound();
        data.putInt("counter", 17);
        data.putString("name", "glow_worm");
        item.put("components", data);
        rod.put("activeBait", item);
        assertEquals(new AlertWatch.Bait("glow worm", 17), AlertWatch.bait(rod));
        assertNull(AlertWatch.bait(new NbtCompound()), "no bait on");
    }

    @Test
    void lengthsReadShort() {
        assertEquals("1h", AlertWatch.length(60 * 60_000));
        assertEquals("1h 5m", AlertWatch.length(65 * 60_000));
        assertEquals("33m", AlertWatch.length(32 * 60_000 + 5000));
    }

    /** The whole way: chat lines on join, through the huds and the watch to titles, one after the other. */
    @Test
    void joiningDuringTwoEventsShowsThemOneAfterTheOther() {
        TriggerEngine.assumeFishOnMc = true;
        try {
            chat("BLUE MOON » A Blue Moon is active! (+80 Bite Speed)");
            chat("STORM » A Thunderstorm is ongoing (+100 Bite Speed)");
            look(NOW);
            AlertWatch.next(NOW);
            assertEquals("blue moon", TitleOverlay.shown().get(0).title().getString());
            assertEquals("toledo rougarou 1/300 · great lakes bessie 1/500", TitleOverlay.shown().get(0).subtitle().getString());
            AlertWatch.next(NOW + 1000);
            assertEquals("blue moon", TitleOverlay.shown().get(0).title().getString(), "not yet");
            AlertWatch.next(NOW + AlertWatch.APART);
            assertEquals(List.of("⚡ thunderstorm"), TitleOverlay.shown().stream().map(s -> s.title().getString()).toList());
        } finally {
            SoundQueue.stopAll();
        }
    }
}
