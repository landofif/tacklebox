package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Drops the challenge complete sound fishonmc sends with every catch (setting muteCatchSound).
 * Only sounds the server sends are checked, so triggers that use the same sound still play it.
 */
public final class CatchSound {
    public static final Identifier ID = Identifier.ofVanilla("ui.toast.challenge_complete");

    private CatchSound() {
    }

    public static boolean mute(RegistryEntry<SoundEvent> sound) {
        return TackleboxSettings.get().muteCatchSound && sound != null && ID.equals(sound.value().id());
    }
}
