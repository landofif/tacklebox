package dev.landofif.tacklebox;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Settings saved before the heading switches, through a load and a save: the new headings come up off, saved ones are kept. */
class HudHeadingsIntegrationTest {
    @Test
    void oldSettingsGetTheNewHeadingsOffAndKeepTheirOwn() {
        // the shape of luna's settings.json of 2026-11-17 (no heading in a hud's spot, the cryptids heading saved off),
        // with a now playing heading saved on, as someone who never switched it off has it
        String old = "{\"cryptidHeading\":false,\"nowPlayingHeading\":true,\"boostsHud\":true,"
                + "\"slotsLeftHud\":{\"on\":true,\"pos\":{\"x\":0,\"y\":168,\"right\":true,\"bottom\":false,\"pinned\":true},\"scale\":105,\"align\":\"RIGHT\"}}";
        TackleboxSettings s = new Gson().fromJson(old, TackleboxSettings.class);
        s.sanitize();
        assertFalse(s.slotsLeftHud.heading, "the slots left heading is new, so off");
        assertFalse(s.questsHeading, "a heading the file did not have");
        assertFalse(s.boostsHeading);
        assertFalse(s.cryptidHeading);
        assertTrue(s.nowPlayingHeading, "a saved heading keeps its value; the new default only reaches new settings");
        assertEquals(105, s.slotsLeftHud.scale, "the rest of the spot is kept");

        s.slotsLeftHud.heading = true;
        s.boostsHeading = true;
        TackleboxSettings back = new Gson().fromJson(new Gson().toJson(s), TackleboxSettings.class);
        back.sanitize();
        assertTrue(back.slotsLeftHud.heading, "switched on survives a save");
        assertTrue(back.boostsHeading);
        assertFalse(back.questsHeading);
    }
}
