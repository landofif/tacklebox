package dev.landofif.tacklebox.menu;

import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CompendiumLevelsTest {
    private static CompendiumLevels.Level level(String name, String line) {
        return CompendiumLevels.of(Text.literal(name), List.of(Text.literal(" 퀃    " + line)));
    }

    @Test
    void totalsMatchTheWikisTable() {
        assertEquals(250, CompendiumLevels.total(1));
        assertEquals(756_250, CompendiumLevels.total(10));
        assertEquals(9_025_000, CompendiumLevels.total(19));
        assertEquals(11_025_000, CompendiumLevels.TOTAL);
    }

    @Test
    void amountAddsTheLevelsBelow() {
        assertEquals("1.09m/11.03m (9%)", CompendiumLevels.amount(level("Key West", "Level: [11] (929.25/432K)")));
        assertEquals("6.21m/11.03m (56%)", CompendiumLevels.amount(level("Cypress Lake", "Level: [17] (354.17K/1.46M)")));
        assertEquals("0/11.03m (0%)", CompendiumLevels.amount(level("Nile River", "Level: [0] (0/250)")));
        assertEquals("250/11.03m (0%)", CompendiumLevels.amount(new CompendiumLevels.Level(1, 0)));
        assertEquals("1m/11.03m (9%)", CompendiumLevels.amount(new CompendiumLevels.Level(10, 243_720)));
        assertEquals("11.02m/11.03m (99%)", CompendiumLevels.amount(new CompendiumLevels.Level(19, 1_999_000)));
    }

    @Test
    void theTopIsMaxAndIgnoresTheXpPastIt() {
        assertEquals("11.03m/11.03m (max)", CompendiumLevels.amount(level("Lake Biwa", "Level: [20] (14.42M/2.32M)")));
    }

    @Test
    void otherItemsHaveNoLevel() {
        assertNull(level("Location Leveling Data", "Level: [20] (11.85M/2.32M)"));
        assertNull(level("Key West", "Climate: Subtropical")); // a /travel place
        assertNull(CompendiumLevels.of(Text.literal("Key West"), List.of()));
    }
}
