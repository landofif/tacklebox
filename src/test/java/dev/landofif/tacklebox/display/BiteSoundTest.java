package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiteSoundTest {
    private static RegistryEntry<SoundEvent> sound(String path) {
        return RegistryEntry.of(SoundEvent.of(Identifier.ofVanilla(path)));
    }

    private static void layers(float volume, int percent, float... expected) {
        assertArrayEquals(expected, BiteSound.layers(volume, percent), 0.0001f, volume + " at " + percent + "%");
    }

    @Test
    void unchangedByDefault() {
        assertEquals(100, new TackleboxSettings().biteVolume);
        layers(1, 100, 1);
        layers(0.4f, 100, 0.4f);
    }

    @Test
    void quieterIsOneSoundAndZeroIsNone() {
        layers(1, 50, 0.5f);
        layers(1, 10, 0.1f);
        layers(1, 0);
        layers(0, 300);
    }

    @Test
    void louderSplitsOverCopiesTheGameDoesNotCap() {
        layers(1, 150, 0.75f, 0.75f);
        layers(1, 200, 1, 1);
        layers(1, 300, 1, 1, 1);
        layers(0.3f, 300, 0.9f);
        layers(4, 200, 1, 1);
    }

    @Test
    void everyStepOfTheSliderAddsUp() {
        for (int percent = 0; percent <= BiteSound.MAX; percent += 10) {
            float sum = 0;
            for (float v : BiteSound.layers(1, percent)) {
                assertTrue(v <= 1, percent + "%");
                sum += v;
            }
            assertEquals(percent / 100f, sum, 0.0001f);
        }
    }

    @Test
    void onlyThePlingWhileWaiting() {
        assertTrue(BiteSound.isBite(sound("block.note_block.pling"), true));
        assertFalse(BiteSound.isBite(sound("block.note_block.pling"), false));
        assertFalse(BiteSound.isBite(sound("entity.fishing_bobber.splash"), true));
        assertFalse(BiteSound.isBite(null, true));
    }

    @Test
    void savedValuesStayInRange() {
        TackleboxSettings s = new TackleboxSettings();
        s.biteVolume = 900;
        s.sanitize();
        assertEquals(300, s.biteVolume);
        s.biteVolume = -5;
        s.sanitize();
        assertEquals(0, s.biteVolume);
    }
}
