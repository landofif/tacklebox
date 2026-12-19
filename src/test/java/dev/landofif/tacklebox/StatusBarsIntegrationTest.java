package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.display.StatusBars;
import dev.landofif.tacklebox.display.StatusBars.Bar;
import dev.landofif.tacklebox.screen.SettingsPages;
import dev.landofif.tacklebox.screen.SettingsPages.Page;
import dev.landofif.tacklebox.screen.SettingsPages.Row;
import dev.landofif.tacklebox.screen.SettingsPages.Tile;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Old settings keep every bar; each switch under look > hotbar saves and hides only its own bar. */
class StatusBarsIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    private static Row row(String name) {
        Page look = SettingsPages.build().stream().filter(p -> p.name().equals("look")).findFirst().orElseThrow();
        Tile hotbar = look.tiles().stream().filter(t -> t.title().equals("hotbar")).findFirst().orElseThrow();
        return hotbar.rows().stream().filter(r -> r.name.equals(name)).findFirst().orElseThrow();
    }

    @Test
    void oldSettingsKeepEveryBar() {
        TackleboxSettings s = load("{\"hotbarWheel\": false}");
        for (Bar bar : Bar.values()) {
            assertTrue(bar.shown(s), bar.name());
        }
    }

    @Test
    void offSurvivesASave() {
        TackleboxSettings s = load("{\"healthBar\": false, \"hungerBar\": false, \"armorBar\": false, \"airBar\": false}");
        TackleboxSettings again = load(new Gson().toJson(s));
        for (Bar bar : Bar.values()) {
            assertFalse(bar.shown(again), bar.name());
        }
    }

    @Test
    void eachSwitchHidesOnlyItsBar() {
        String[] names = {"health bar", "hunger bar", "armor bar", "air bar"};
        Bar[] bars = {Bar.HEALTH, Bar.HUNGER, Bar.ARMOR, Bar.AIR};
        TackleboxSettings s = TackleboxSettings.get();
        boolean[] was = {s.healthBar, s.hungerBar, s.armorBar, s.airBar};
        try {
            for (int i = 0; i < bars.length; i++) {
                s.healthBar = s.hungerBar = s.armorBar = s.airBar = true;
                AtomicInteger[] drawn = new AtomicInteger[bars.length];
                HudElement[] wrapped = new HudElement[bars.length];
                for (int j = 0; j < bars.length; j++) {
                    AtomicInteger n = drawn[j] = new AtomicInteger();
                    wrapped[j] = StatusBars.wrap(bars[j], (ctx, tick) -> n.incrementAndGet());
                }
                row(names[i]).click(0, 0);
                for (HudElement w : wrapped) {
                    w.render(null, null);
                }
                for (int j = 0; j < bars.length; j++) {
                    assertEquals(i == j ? 0 : 1, drawn[j].get(), names[i] + " -> " + bars[j]);
                }
                row(names[i]).click(0, 0);
                assertTrue(bars[i].shown(s));
            }
        } finally {
            s.healthBar = was[0];
            s.hungerBar = was[1];
            s.armorBar = was[2];
            s.airBar = was[3];
        }
    }
}
