package dev.landofif.tacklebox;

import dev.landofif.tacklebox.menu.Locations;
import dev.landofif.tacklebox.menu.QuickTravel;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** /travel and the place commands through luna's /tt dump (2026-10-29) and cypress's teleport menu (2026-12-15). */
class QuickTravelIntegrationTest {
    /** The chest items of an F8 dump: slot, plain name, and the custom_data keys the picker reads. */
    private static List<QuickTravel.Item> items(String file) throws Exception {
        String dump = new String(QuickTravelIntegrationTest.class.getResourceAsStream(file).readAllBytes(), StandardCharsets.UTF_8);
        List<QuickTravel.Item> out = new ArrayList<>();
        int slot = -1;
        String name = "", data = "";
        for (String line : (dump + "\nslot -1 end").split("\n")) {
            if (line.startsWith("slot ")) {
                if (slot >= 0) {
                    out.add(new QuickTravel.Item(slot, Glyphs.plain(Text.literal(name)), data.contains("fastTravel:"), data.startsWith("{tp:")));
                }
                slot = Integer.parseInt(line.split(" ")[1]);
                name = "";
                data = "";
            } else if (line.startsWith("  name=\"")) {
                name = line.substring(8, line.length() - 1);
            } else if (line.startsWith("  custom_data=")) {
                data = line.substring(14);
            }
        }
        return out;
    }

    @Test
    void cypTakesCypressLakeThenBigBearDock() throws Exception {
        List<QuickTravel.Item> menu = items("/dumps/travel-20261029.txt");
        List<QuickTravel.Item> spots = items("/dumps/travel-spots-20261215.txt");
        Locations.Location cypress = QuickTravel.find("cyp");
        assertTrue(QuickTravel.isTravelMenu(menu));
        assertFalse(QuickTravel.isTravelMenu(spots)); // so the place's menu is told apart from /tt
        assertEquals(1, QuickTravel.placeSlot(menu, cypress));
        int spot = QuickTravel.spotSlot(spots, cypress, QuickTravel.DEFAULT);
        assertEquals(13, spot);
        assertEquals("big bear dock", spots.stream().filter(i -> i.slot() == spot).findFirst().orElseThrow().name());
    }

    @Test
    void everyCommandFindsItsPlaceInTheTravelMenu() throws Exception {
        List<QuickTravel.Item> menu = items("/dumps/travel-20261029.txt");
        List<Integer> slots = new ArrayList<>();
        for (String command : QuickTravel.COMMANDS) {
            int slot = QuickTravel.placeSlot(menu, QuickTravel.find(command));
            assertTrue(slot >= 0, command);
            if (!command.equals("cyp")) {
                slots.add(slot);
            }
        }
        assertEquals(17, slots.stream().distinct().count()); // every place its own item, toledo with its frenzy tag too
        assertFalse(slots.contains(46)); // never Return or Close
        assertFalse(slots.contains(49));
    }

    @Test
    void otherPlacesTakeTheFirstTeleport() throws Exception {
        List<QuickTravel.Item> spots = items("/dumps/travel-spots-20261215.txt");
        assertEquals(11, QuickTravel.spotSlot(spots, QuickTravel.find("biwa"), QuickTravel.DEFAULT));
        assertEquals(11, QuickTravel.spotSlot(spots, QuickTravel.find("murray"), QuickTravel.DEFAULT));
    }

    @Test
    void aNumberPicksThatTeleportOfTheMenu() throws Exception {
        List<QuickTravel.Item> spots = items("/dumps/travel-spots-20261215.txt");
        QuickTravel.Typed typed = QuickTravel.parse("cypress 3");
        assertEquals(15, QuickTravel.spotSlot(spots, QuickTravel.find(typed.place()), typed.number())); // Thunderwood Marina
        assertEquals(11, QuickTravel.spotSlot(spots, QuickTravel.find("cyp"), 1)); // Town Square
        assertEquals(13, QuickTravel.spotSlot(spots, QuickTravel.find("murray"), 2));
        assertEquals(3, QuickTravel.spots(spots)); // Return and Close don't count
        assertEquals(-1, QuickTravel.spotSlot(spots, QuickTravel.find("murray"), 4));
    }
}
