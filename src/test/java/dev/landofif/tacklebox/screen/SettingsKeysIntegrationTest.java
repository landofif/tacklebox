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
        boolean before = s.stillBobber;
        try {
            Row still = row("still bobber");
            still.key(0);
            assertEquals(!before, s.stillBobber);
            still.key(-1);
            assertFalse(s.stillBobber);
            still.key(1);
            assertTrue(s.stillBobber);
        } finally {
            s.stillBobber = before;
        }
    }

    @Test
    void arrowsStepASliderAndStopAtItsEnds() {
        TackleboxSettings s = TackleboxSettings.get();
        int before = s.menuBgOpacity;
        try {
            Row strength = row("menu background opacity"); // 0 to 100 in steps of 5
            s.menuBgOpacity = 35;
            strength.key(1);
            assertEquals(40, s.menuBgOpacity);
            strength.key(-1);
            strength.key(-1);
            assertEquals(30, s.menuBgOpacity);
            s.menuBgOpacity = 100;
            strength.key(1);
            assertEquals(100, s.menuBgOpacity);
            strength.key(0);
            assertEquals(100, s.menuBgOpacity, "enter does not move a slider");
        } finally {
            s.menuBgOpacity = before;
        }
    }

    @Test
    void arrowsWalkACycleBothWays() {
        TackleboxSettings s = TackleboxSettings.get();
        TackleboxSettings.HudAlign before = s.questsAlign;
        try {
            Row align = row("quests left align");
            s.questsAlign = TackleboxSettings.HudAlign.LEFT;
            align.key(1);
            assertEquals(TackleboxSettings.HudAlign.CENTRE, s.questsAlign);
            align.key(-1);
            align.key(-1);
            assertEquals(TackleboxSettings.HudAlign.RIGHT, s.questsAlign);
            align.key(0);
            assertEquals(TackleboxSettings.HudAlign.LEFT, s.questsAlign, "enter moves forward like a click");
        } finally {
            s.questsAlign = before;
        }
    }
}
