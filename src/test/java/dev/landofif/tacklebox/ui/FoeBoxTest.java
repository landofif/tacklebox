package dev.landofif.tacklebox.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FoeBoxTest {
    @Test
    void plainBoxKeepsTheButtonDarkAndScalesItsAlpha() {
        assertEquals(0xAA111113, Foe.plainBox(100));
        assertEquals(0x55111113, Foe.plainBox(50));
        assertEquals(0x00111113, Foe.plainBox(0));
        assertEquals(0xAA111113, Foe.plainBox(150));
    }
}
