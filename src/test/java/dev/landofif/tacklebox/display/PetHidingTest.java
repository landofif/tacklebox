package dev.landofif.tacklebox.display;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PetHidingTest {
    @Test
    void hidesAnInvisibleStandHoldingAPet() {
        assertTrue(PetHiding.hides(true, true, true, true));
    }

    @Test
    void offShowsPets() {
        assertFalse(PetHiding.hides(false, true, true, true));
    }

    @Test
    void hologramStandsHoldNothingAndStay() {
        assertFalse(PetHiding.hides(true, true, true, false));
    }

    @Test
    void visibleStandsStay() {
        assertFalse(PetHiding.hides(true, true, false, true));
    }

    @Test
    void otherEntitiesStay() {
        assertFalse(PetHiding.hides(true, false, true, true));
    }
}
