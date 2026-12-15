package dev.landofif.tacklebox.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tab and the arrows walk the trigger rows and then the bar, wrapping at both ends. */
class TriggerListKeysTest {
    @Test
    void focusWrapsBothWays() {
        assertEquals(1, TriggerListScreen.wrap(0, 1, 7));
        assertEquals(0, TriggerListScreen.wrap(6, 1, 7), "past the last bar button back to the first row");
        assertEquals(6, TriggerListScreen.wrap(0, -1, 7));
        assertEquals(0, TriggerListScreen.wrap(2, 1, 0));
    }
}
