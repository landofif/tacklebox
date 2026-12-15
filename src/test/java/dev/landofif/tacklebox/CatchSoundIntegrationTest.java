package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.display.CatchSound;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Saved setting to the sound packets a catch brings: the challenge complete one is dropped, the rest play. */
class CatchSoundIntegrationTest {
    private final boolean saved = TackleboxSettings.get().muteCatchSound;

    @AfterEach
    void restore() {
        TackleboxSettings.get().muteCatchSound = saved;
    }

    private static PlaySoundS2CPacket packet(String path) {
        RegistryEntry<SoundEvent> sound = RegistryEntry.of(SoundEvent.of(Identifier.ofVanilla(path)));
        return new PlaySoundS2CPacket(sound, SoundCategory.MASTER, 0, 64, 0, 1f, 1f, 0L);
    }

    @Test
    void savedSettingMutesTheCatchSound() {
        TackleboxSettings read = new Gson().fromJson("{\"muteCatchSound\": true}", TackleboxSettings.class);
        TackleboxSettings.get().muteCatchSound = read.muteCatchSound;

        assertTrue(CatchSound.mute(packet("ui.toast.challenge_complete").getSound()));
        assertFalse(CatchSound.mute(packet("entity.experience_orb.pickup").getSound()));

        TackleboxSettings.get().muteCatchSound = new Gson().fromJson("{}", TackleboxSettings.class).muteCatchSound;
        assertFalse(CatchSound.mute(packet("ui.toast.challenge_complete").getSound()));
    }
}
