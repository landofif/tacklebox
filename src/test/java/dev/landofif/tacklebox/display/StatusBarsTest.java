package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.StatusBars.Bar;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class StatusBarsTest {
    @Test
    void newSettingsShowEveryBar() {
        TackleboxSettings s = new TackleboxSettings();
        for (Bar bar : Bar.values()) {
            assertTrue(bar.shown(s), bar.name());
        }
    }

    @Test
    void eachBarFollowsItsOwnSetting() {
        TackleboxSettings s = new TackleboxSettings();
        s.hungerBar = false;
        assertTrue(Bar.HEALTH.shown(s));
        assertFalse(Bar.HUNGER.shown(s));
        assertTrue(Bar.ARMOR.shown(s));
        assertTrue(Bar.AIR.shown(s));
        s.hungerBar = true;
        s.healthBar = false;
        s.armorBar = false;
        s.airBar = false;
        assertFalse(Bar.HEALTH.shown(s));
        assertTrue(Bar.HUNGER.shown(s));
        assertFalse(Bar.ARMOR.shown(s));
        assertFalse(Bar.AIR.shown(s));
    }

    @Test
    void barsWrapTheRightVanillaElements() {
        assertEquals(VanillaHudElements.HEALTH_BAR, Bar.HEALTH.element);
        assertEquals(VanillaHudElements.FOOD_BAR, Bar.HUNGER.element);
        assertEquals(VanillaHudElements.ARMOR_BAR, Bar.ARMOR.element);
        assertEquals(VanillaHudElements.AIR_BAR, Bar.AIR.element);
    }

    @Test
    void wrappedElementDrawsOnlyWhileOn() {
        TackleboxSettings s = TackleboxSettings.get();
        boolean was = s.healthBar;
        AtomicInteger drawn = new AtomicInteger();
        HudElement wrapped = StatusBars.wrap(Bar.HEALTH, (ctx, tick) -> drawn.incrementAndGet());
        try {
            s.healthBar = true;
            wrapped.render(null, null);
            assertEquals(1, drawn.get());
            s.healthBar = false;
            wrapped.render(null, null);
            assertEquals(1, drawn.get());
        } finally {
            s.healthBar = was;
        }
    }
}
