package dev.landofif.tacklebox.hud;

import dev.landofif.tacklebox.TackleboxSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Every hud heading is off unless it is switched on (luna, 2026-11-17: "remove those titles by default"). */
class HudHeadingsTest {
    @Test
    void newSettingsHaveEveryHeadingOff() {
        TackleboxSettings s = new TackleboxSettings();
        assertFalse(s.nowPlayingHeading, "now playing");
        assertFalse(s.questsHeading, "quests left");
        assertFalse(s.boostsHeading, "active");
        assertFalse(s.cryptidHeading, "cryptids");
        assertFalse(s.slotsLeftHud.heading, "inventory");
    }

    @Test
    void aSpotStartsWithoutItsHeading() {
        assertFalse(new HudSpot().heading);
        assertFalse(new HudSpot(4, 4).heading);
    }
}
