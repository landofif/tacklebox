package dev.landofif.tacklebox.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HotbarWheelTest {
    @Test
    void onLeavesTheWheelAlone() {
        assertFalse(HotbarWheel.blocked(true, false));
        assertFalse(HotbarWheel.blocked(true, true));
    }

    @Test
    void offBlocksTheWheel() {
        assertTrue(HotbarWheel.blocked(false, false));
    }

    @Test
    void spectatorsKeepTheirFlySpeedWheel() {
        assertFalse(HotbarWheel.blocked(false, true));
    }
}
