package dev.landofif.tacklebox.display;

import com.google.gson.Gson;
import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Saved setting to the sound packets around a bite: the volumes that get played. */
class BiteSoundIntegrationTest {
    private final int saved = TackleboxSettings.get().biteVolume;

    @AfterEach
    void restore() {
        TackleboxSettings.get().biteVolume = saved;
    }

    private static List<Float> played(String settings, String path, boolean waiting) {
        TackleboxSettings.get().biteVolume = new Gson().fromJson(settings, TackleboxSettings.class).biteVolume;
        RegistryEntry<SoundEvent> sound = RegistryEntry.of(SoundEvent.of(Identifier.ofVanilla(path)));
        PlaySoundS2CPacket p = new PlaySoundS2CPacket(sound, SoundCategory.MASTER, 0, 64, 0, 1f, 1f, 0L);
        List<Float> out = new ArrayList<>();
        BiteSound.onSound(p.getSound(), p.getCategory(), p.getVolume(), p.getPitch(), waiting, out::add);
        return out;
    }

    @Test
    void biteFollowsTheSetting() {
        String pling = "block.note_block.pling";
        assertEquals(List.of(1f), played("{}", pling, true));
        assertEquals(List.of(), played("{\"biteVolume\": 0}", pling, true));
        assertEquals(List.of(0.5f), played("{\"biteVolume\": 50}", pling, true));
        assertEquals(List.of(1f, 1f, 1f), played("{\"biteVolume\": 300}", pling, true));
    }

    @Test
    void everythingElsePlaysAsSent() {
        assertEquals(List.of(1f), played("{\"biteVolume\": 0}", "block.note_block.pling", false));
        assertEquals(List.of(1f), played("{\"biteVolume\": 0}", "entity.fishing_bobber.splash", true));
    }
}
