package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatchSoundTest {
    private final boolean saved = TackleboxSettings.get().muteCatchSound;

    @AfterEach
    void restore() {
        TackleboxSettings.get().muteCatchSound = saved;
    }

    private static RegistryEntry<SoundEvent> sound(String path) {
        return RegistryEntry.of(SoundEvent.of(Identifier.ofVanilla(path)));
    }

    @Test
    void offByDefault() {
        assertFalse(new TackleboxSettings().muteCatchSound);
    }

    @Test
    void offLetsItThrough() {
        TackleboxSettings.get().muteCatchSound = false;
        assertFalse(CatchSound.mute(sound("ui.toast.challenge_complete")));
    }

    @Test
    void onDropsOnlyChallengeComplete() {
        TackleboxSettings.get().muteCatchSound = true;
        assertTrue(CatchSound.mute(sound("ui.toast.challenge_complete")));
        assertFalse(CatchSound.mute(sound("entity.player.levelup")));
        assertFalse(CatchSound.mute(sound("ui.toast.in")));
        assertFalse(CatchSound.mute(RegistryEntry.of(SoundEvent.of(Identifier.of("fishonmc", "ui.toast.challenge_complete")))));
        assertFalse(CatchSound.mute(null));
    }
}
