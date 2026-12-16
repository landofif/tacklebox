package dev.landofif.tacklebox.input;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * A personal vault (45 item slots, then a row of panes and buttons) with gaps between the bait: the planned pickup
 * clicks, played with a cursor, leave the bait and lures common to legendary in one block and everything else in place.
 */
class BaitSortIntegrationTest {
    @Test
    void vaultBaitIsSortedWithoutGaps() {
        Map<Integer, NbtCompound> vault = new HashMap<>();
        vault.put(0, BaitSortTest.item("bait", "legendary"));
        vault.put(1, BaitSortTest.item("fishing_rod", "rare")); // not bait: stays
        vault.put(5, BaitSortTest.item("lure", "common")); // lures sort with the baits
        vault.put(12, BaitSortTest.item("bait", "epic"));
        vault.put(30, BaitSortTest.item("bait", "rare"));
        vault.put(31, BaitSortTest.item("bait", "rare"));
        for (int id = 45; id < 54; id++) {
            vault.put(id, BaitSortTest.item("pane", "")); // the bottom row
        }
        List<Integer> slots = new ArrayList<>();
        List<Integer> ranks = new ArrayList<>();
        for (int id = 0; id < 54; id++) {
            slots.add(id);
            ranks.add(vault.containsKey(id) ? BaitSort.rank(vault.get(id)) : BaitSort.EMPTY);
        }
        NbtCompound cursor = null;
        for (int id : BaitSort.clicks(slots, ranks)) { // vanilla pickup with different items: cursor and slot trade places
            NbtCompound was = vault.remove(id);
            if (cursor != null) {
                vault.put(id, cursor);
            }
            cursor = was;
        }
        assertNull(cursor);
        assertEquals("lure", vault.get(0).getString("type").orElse(""));
        assertEquals("fishing_rod", vault.get(1).getString("type").orElse(""));
        assertEquals("rare", vault.get(2).getString("rarity").orElse(""));
        assertEquals("rare", vault.get(3).getString("rarity").orElse(""));
        assertEquals("epic", vault.get(4).getString("rarity").orElse(""));
        assertEquals("legendary", vault.get(5).getString("rarity").orElse(""));
        for (int id = 6; id < 45; id++) {
            assertFalse(vault.containsKey(id), "slot " + id + " is empty");
        }
        for (int id = 45; id < 54; id++) {
            assertEquals("pane", vault.get(id).getString("type").orElse(""));
        }
    }
}
