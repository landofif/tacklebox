package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.input.HotbarWheel;
import dev.landofif.tacklebox.screen.SettingsPages;
import dev.landofif.tacklebox.screen.SettingsPages.Page;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import dev.landofif.tacklebox.screen.SettingsPages.Tile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Old settings keep the vanilla wheel; the switch under look > hotbar saves and is what the scroll hook asks. */
class HotbarWheelIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    private static Row row() {
        Page look = SettingsPages.build().stream().filter(p -> p.name().equals("look")).findFirst().orElseThrow();
        Tile hotbar = look.tiles().stream().filter(t -> t.title().equals("hotbar")).findFirst().orElseThrow();
        return hotbar.rows().stream().filter(r -> r.name.equals("scroll hotbar with wheel")).findFirst().orElseThrow();
    }

    @Test
    void oldSettingsKeepTheWheel() {
        TackleboxSettings s = load("{\"hotbarOffhand\": false}");
        assertTrue(s.hotbarWheel);
        assertFalse(HotbarWheel.blocked(s.hotbarWheel, false));
    }

    @Test
    void offSurvivesASave() {
        TackleboxSettings s = load("{\"hotbarWheel\": false}");
        assertFalse(load(new Gson().toJson(s)).hotbarWheel);
    }

    @Test
    void theSwitchBlocksTheWheel() {
        TackleboxSettings s = TackleboxSettings.get();
        boolean was = s.hotbarWheel;
        try {
            s.hotbarWheel = true;
            row().click(0, 0);
            assertFalse(s.hotbarWheel);
            assertTrue(HotbarWheel.blocked(s.hotbarWheel, false));
            row().click(0, 0);
            assertTrue(s.hotbarWheel);
        } finally {
            s.hotbarWheel = was;
        }
    }
}
