package dev.landofif.tacklebox.display;

import net.minecraft.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmorHidingTest {
    @Test
    void hidesChestLegsAndFeetOfPlayers() {
        assertTrue(ArmorHiding.hides(true, true, EquipmentSlot.CHEST));
        assertTrue(ArmorHiding.hides(true, true, EquipmentSlot.LEGS));
        assertTrue(ArmorHiding.hides(true, true, EquipmentSlot.FEET));
    }

    @Test
    void helmetStays() {
        assertFalse(ArmorHiding.hides(true, true, EquipmentSlot.HEAD));
    }

    @Test
    void offHidesNothing() {
        for (EquipmentSlot slot : EquipmentSlot.values()) assertFalse(ArmorHiding.hides(false, true, slot));
    }

    @Test
    void mobsAndArmorStandsKeepTheirArmor() {
        for (EquipmentSlot slot : EquipmentSlot.values()) assertFalse(ArmorHiding.hides(true, false, slot));
    }
}
