package dev.landofif.tacklebox.display;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The rarity colours behind the items of the vault overview. */
class FoeRarityTest {
    @Test
    void rarityIdsGiveTheServersColours() {
        assertEquals(0xFFFFFF, Rarity.color("common"));
        assertEquals(0x2B85C4, Rarity.color("rare"));
        assertEquals(0xD98103, Rarity.color("legendary"));
        assertEquals(0xDD7ACF, Rarity.color("special"));
        assertEquals(-1, Rarity.color(""));
        assertEquals(-1, Rarity.color("default"));
    }
}
