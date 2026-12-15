package dev.landofif.tacklebox.screen;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.screen.SettingsPages.Page;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The real settings rows driven by keys, as the settings screen sends them: 0 for Enter or Space, -1 and 1 for the arrows. */
class SettingsKeysIntegrationTest {
    private static Row row(String name) {
        for (Page p : SettingsPages.build()) {
            for (var t : p.tiles()) {
                for (Row r : t.rows()) {
                    if (r.name.equals(name)) {
                        return r;
                    }
                }
            }
        }
        throw new AssertionError(name);
    }

    @Test
    void enterFlipsASwitchAndTheArrowsSetIt() {
        TackleboxSettings s = TackleboxSettings.get();
        boolean before = s.bigGlow;
        try {
            Row glow = row("edge glow");
            glow.key(0);
            assertEquals(!before, s.bigGlow);
            glow.key(-1);
            assertFalse(s.bigGlow);
            glow.key(1);
            assertTrue(s.bigGlow);
        } finally {
            s.bigGlow = before;
        }
    }

    @Test
    void arrowsStepASliderAndStopAtItsEnds() {
        TackleboxSettings s = TackleboxSettings.get();
        int before = s.bigGlowOpacity;
        try {
            Row strength = row("edge glow strength"); // 5 to 100 in steps of 5
            s.bigGlowOpacity = 35;
            strength.key(1);
            assertEquals(40, s.bigGlowOpacity);
            strength.key(-1);
            strength.key(-1);
            assertEquals(30, s.bigGlowOpacity);
            s.bigGlowOpacity = 100;
            strength.key(1);
            assertEquals(100, s.bigGlowOpacity);
            strength.key(0);
            assertEquals(100, s.bigGlowOpacity, "enter does not move a slider");
        } finally {
            s.bigGlowOpacity = before;
        }
    }

    @Test
    void arrowsWalkACycleBothWays() {
        TackleboxSettings s = TackleboxSettings.get();
        TackleboxSettings.BoxLook before = s.hotbarLook;
        try {
            Row look = row("hotbar look");
            s.hotbarLook = TackleboxSettings.BoxLook.OFF;
            look.key(1);
            assertEquals(TackleboxSettings.BoxLook.DEFAULT, s.hotbarLook);
            look.key(-1);
            look.key(-1);
            assertEquals(TackleboxSettings.BoxLook.HYPR, s.hotbarLook);
            look.key(0);
            assertEquals(TackleboxSettings.BoxLook.OFF, s.hotbarLook, "enter moves forward like a click");
        } finally {
            s.hotbarLook = before;
        }
    }
}
