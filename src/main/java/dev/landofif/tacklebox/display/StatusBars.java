package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;

import java.util.function.Predicate;

/**
 * Hides the vanilla health, hunger, armor and air bars (settings {@code healthBar}, {@code hungerBar}, {@code armorBar},
 * {@code airBar}), so players can show them with their own resource pack or hud. Each bar's hud element is wrapped
 * through Fabric's registry, not patched, so other mods that replace or attach elements keep working.
 */
public final class StatusBars {
    private StatusBars() {}

    public enum Bar {
        HEALTH(VanillaHudElements.HEALTH_BAR, s -> s.healthBar),
        HUNGER(VanillaHudElements.FOOD_BAR, s -> s.hungerBar),
        ARMOR(VanillaHudElements.ARMOR_BAR, s -> s.armorBar),
        AIR(VanillaHudElements.AIR_BAR, s -> s.airBar);

        public final Identifier element;
        private final Predicate<TackleboxSettings> on;

        Bar(Identifier element, Predicate<TackleboxSettings> on) {
            this.element = element;
            this.on = on;
        }

        public boolean shown(TackleboxSettings s) {
            return on.test(s);
        }
    }

    /** The bar's element, drawn only while its setting is on (asked every frame, so a switch applies live). */
    public static HudElement wrap(Bar bar, HudElement original) {
        return (ctx, tick) -> {
            if (bar.shown(TackleboxSettings.get())) {
                original.render(ctx, tick);
            }
        };
    }

    public static void register() {
        for (Bar bar : Bar.values()) {
            HudElementRegistry.replaceElement(bar.element, original -> wrap(bar, original));
        }
    }
}
