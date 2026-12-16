package dev.landofif.tacklebox;

import com.google.gson.Gson;
import dev.landofif.tacklebox.display.ArmorHiding;
import net.minecraft.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** From saved settings to the slots the armor renderer skips for a player. */
class HideArmorIntegrationTest {
    private static TackleboxSettings load(String json) {
        TackleboxSettings s = new Gson().fromJson(json, TackleboxSettings.class);
        s.sanitize();
        return s;
    }

    private static String hiddenSlots(TackleboxSettings s) {
        StringBuilder out = new StringBuilder();
        // the order ArmorFeatureRenderer.render draws them in
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD}) {
            if (ArmorHiding.hides(s.hideArmor, true, slot)) out.append(slot.getName()).append(' ');
        }
        return out.toString().trim();
    }

    @Test
    void oldSettingsShowAllArmor() {
        TackleboxSettings s = load("{\"swingSlowness\": 2.0}");
        assertFalse(s.hideArmor);
        assertEquals("", hiddenSlots(s));
    }

    @Test
    void savedChoiceRoundTripsAndKeepsTheHelmet() {
        TackleboxSettings s = load("{\"hideArmor\": true}");
        assertTrue(load(new Gson().toJson(s)).hideArmor);
        assertEquals("chest legs feet", hiddenSlots(s));
    }
}
