package dev.landofif.tacklebox.hud;

import dev.landofif.tacklebox.display.SoundQueue;
import dev.landofif.tacklebox.display.TitleOverlay;
import dev.landofif.tacklebox.trigger.Trigger;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import net.minecraft.client.MinecraftClient;

/**
 * The titles for a tackle shop restock and a cosmetic store reset ({@link Timers} decides when). They always show.
 */
public final class TimersHud {
    private static int ticks;

    private TimersHud() {}

    /** A restock line gives its title. {@code s} is the normalized line. */
    public static void onChat(String s) {
        if (Timers.restockLine(s)) {
            show(Timers.restocked());
        }
    }

    /** Twice a second: the title when the cosmetic store resets. */
    public static void tick(MinecraftClient client) {
        if (ticks++ % 10 != 0) {
            return;
        }
        if (client.world == null || !TriggerEngine.isOnFishOnMc()) {
            Timers.reset();
            return;
        }
        Timers.Popup p = Timers.cosmeticReset(System.currentTimeMillis());
        if (p != null) {
            show(p);
        }
    }

    static void show(Timers.Popup p) {
        Trigger.TitleSettings t = new Trigger.TitleSettings();
        t.scale = 2.5;
        t.staySeconds = 4;
        t.animation = Trigger.Animation.SLIDE;
        TitleOverlay.show("timers", t, "&l" + p.title(), p.subtitle());
        Trigger.SoundSettings sound = new Trigger.SoundSettings();
        sound.soundId = "minecraft:block.note_block.chime";
        SoundQueue.play(sound);
    }
}
