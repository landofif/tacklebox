package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.function.Consumer;

/**
 * Scales the pling fishonmc sends on a bite (setting biteVolume, percent). The game caps one sound at full volume,
 * so louder means the same sound a few times at once.
 */
public final class BiteSound {
    public static final Identifier ID = Identifier.ofVanilla("block.note_block.pling");
    public static final int MAX = 300;

    /** Category, volume and pitch of the last bite, so the test button sounds like it. */
    private static SoundCategory category = SoundCategory.MASTER;
    private static float volume = 1, pitch = 1;

    private BiteSound() {}

    public static int clamp(int percent) {
        return Math.max(0, Math.min(MAX, percent));
    }

    /** The volume of each copy to play; empty for silent. */
    public static float[] layers(float volume, int percent) {
        float total = Math.max(0, Math.min(1, volume)) * clamp(percent) / 100f;
        int n = (int) Math.ceil(total - 0.001f);
        float[] out = new float[n];
        java.util.Arrays.fill(out, n == 0 ? 0 : total / n);
        return out;
    }

    /** The server plings for other things too: only while your bobber waits for a bite does it mean one. */
    public static boolean isBite(RegistryEntry<SoundEvent> sound, boolean waiting) {
        return waiting && sound != null && ID.equals(sound.value().id());
    }

    /** A sound packet: hands {@code play} the volume of every copy to play. */
    public static void onSound(RegistryEntry<SoundEvent> sound, SoundCategory category, float volume, float pitch, Consumer<Float> play) {
        onSound(sound, category, volume, pitch, TriggerEngine.isOnFishOnMc() && BobberTimer.waiting(), play);
    }

    static void onSound(RegistryEntry<SoundEvent> sound, SoundCategory category, float volume, float pitch, boolean waiting, Consumer<Float> play) {
        if (!isBite(sound, waiting)) {
            play.accept(volume);
            return;
        }
        BiteSound.category = category;
        BiteSound.volume = volume;
        BiteSound.pitch = pitch;
        int percent = TackleboxSettings.get().biteVolume;
        if (percent == 100) {
            play.accept(volume);
            return;
        }
        for (float v : layers(volume, percent)) {
            play.accept(v);
        }
    }

    /** The bobber screen's test button. */
    public static void test() {
        MinecraftClient client = MinecraftClient.getInstance();
        for (float v : layers(volume, TackleboxSettings.get().biteVolume)) {
            client.getSoundManager().play(new PositionedSoundInstance(ID, category, v, pitch, SoundInstance.createRandom(),
                    false, 0, SoundInstance.AttenuationType.NONE, 0, 0, 0, true));
        }
    }
}
