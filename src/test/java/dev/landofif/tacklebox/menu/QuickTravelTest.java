package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.menu.QuickTravel.Item;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuickTravelTest {
    private static String id(String typed) {
        Locations.Location l = QuickTravel.find(typed);
        return l == null ? null : l.id();
    }

    @Test
    void shortNamesIdsAndFullNamesFindTheirPlace() {
        assertEquals("cypress", id("cypress"));
        assertEquals("biwa", id("Biwa"));
        assertEquals("keywest", id("key"));
        assertEquals("keywest", id("key west"));
        assertEquals("greatlakes", id("great lakes"));
        assertEquals("greatlakes", id("greatlakes"));
        assertEquals("oilrig", id("rig"));
        assertEquals("mediterranean", id("med"));
        assertEquals("toledobend", id("Toledo Bend Reservoir"));
        assertEquals("biwa", id("lake biwa"));
    }

    @Test
    void theStartOfOnePlacesNameIsEnough() {
        assertEquals("cypress", id("cyp"));
        assertEquals("lofoten", id("lof"));
        assertEquals("everglades", id("ever"));
        assertNull(id("c")); // cypress, cape and cairns
        assertNull(id("ca"));
        assertNull(id(""));
        assertNull(id("   "));
        assertNull(id("atlantis"));
    }

    @Test
    void cypressTakesItsSecondTeleportEveryOtherPlaceItsFirst() {
        for (Locations.Location l : Locations.ALL) {
            assertEquals(l.id().equals("cypress") ? 1 : 0, QuickTravel.spot(l), l.id());
        }
    }

    @Test
    void everyPlaceHasACommandAndCypHasOneToo() {
        assertEquals(Locations.ALL.size() + 1, QuickTravel.COMMANDS.size());
        assertTrue(QuickTravel.COMMANDS.containsAll(List.of("cyp", "cypress", "biwa", "kenai", "greatlakes", "key", "rig", "med")));
        for (String c : QuickTravel.COMMANDS) {
            assertNotNull(QuickTravel.find(c), c);
            assertTrue(c.matches("[a-z]+"), c);
        }
        assertFalse(QuickTravel.COMMANDS.contains("travel"));
        assertFalse(QuickTravel.COMMANDS.contains("tt"));
    }

    @Test
    void thePlaceIsFoundByNameNotBySlot() {
        Locations.Location cape = QuickTravel.find("cape");
        List<Item> menu = List.of(new Item(1, "Cypress Lake", true, false), new Item(15, "Cape Cod *FRENZY!*", true, false),
                new Item(46, "Return", false, false));
        assertTrue(QuickTravel.isTravelMenu(menu));
        assertEquals(15, QuickTravel.placeSlot(menu, cape));
        assertEquals(-1, QuickTravel.placeSlot(menu, QuickTravel.find("nile")));
        // a name without fastTravel is no place to click
        assertEquals(-1, QuickTravel.placeSlot(List.of(new Item(3, "Cape Cod", false, false)), cape));
    }

    @Test
    void theTeleportIsTakenInSlotOrderAndTheLastOneWhenThereAreFewer() {
        Locations.Location cypress = QuickTravel.find("cyp"), biwa = QuickTravel.find("biwa");
        List<Item> spots = List.of(new Item(15, "C", false, true), new Item(11, "A", false, true), new Item(28, "Return", false, false),
                new Item(13, "B", false, true));
        assertFalse(QuickTravel.isTravelMenu(spots));
        assertEquals(11, QuickTravel.spotSlot(spots, biwa, QuickTravel.DEFAULT));
        assertEquals(13, QuickTravel.spotSlot(spots, cypress, QuickTravel.DEFAULT));
        assertEquals(11, QuickTravel.spotSlot(List.of(new Item(11, "A", false, true)), cypress, QuickTravel.DEFAULT));
        assertEquals(-1, QuickTravel.spotSlot(List.of(new Item(28, "Return", false, false)), biwa, QuickTravel.DEFAULT)); // not in yet
    }

    @Test
    void aTypedNumberTakesExactlyThatTeleport() {
        Locations.Location cypress = QuickTravel.find("cyp"), murray = QuickTravel.find("murray");
        List<Item> spots = List.of(new Item(15, "C", false, true), new Item(11, "A", false, true), new Item(28, "Return", false, false),
                new Item(13, "B", false, true));
        assertEquals(3, QuickTravel.spots(spots));
        assertEquals(11, QuickTravel.spotSlot(spots, cypress, 1)); // not the usual second one
        assertEquals(13, QuickTravel.spotSlot(spots, murray, 2));
        assertEquals(15, QuickTravel.spotSlot(spots, murray, 3));
        assertEquals(-1, QuickTravel.spotSlot(spots, murray, 4)); // too high is no teleport, not the last one
        assertEquals(-1, QuickTravel.spotSlot(spots, murray, 0));
    }

    @Test
    void theNumberIsReadOffTheEndOfWhatWasTyped() {
        assertEquals(new QuickTravel.Typed("murray", 2), QuickTravel.parse("murray 2"));
        assertEquals(new QuickTravel.Typed("great lakes", 3), QuickTravel.parse(" great lakes  3 "));
        assertEquals(new QuickTravel.Typed("murray", 2), QuickTravel.parse("murray2"));
        assertEquals(new QuickTravel.Typed("great lakes", QuickTravel.DEFAULT), QuickTravel.parse("great lakes"));
        assertEquals(new QuickTravel.Typed("murray", 0), QuickTravel.parse("murray 0"));
        assertEquals(new QuickTravel.Typed("murray", 999_999), QuickTravel.parse("murray 99999999999"));
    }
}
