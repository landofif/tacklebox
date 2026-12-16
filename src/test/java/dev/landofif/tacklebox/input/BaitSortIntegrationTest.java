package dev.landofif.tacklebox.input;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

    /** The server's pickup click: a bait put on a copy of itself merges (uses add up, cursor empties), else they trade places. */
    static NbtCompound click(Map<Integer, NbtCompound> inv, int id, NbtCompound cursor) {
        NbtCompound there = inv.get(id);
        String k = cursor == null || there == null ? null : BaitSort.key(cursor);
        if (k != null && k.equals(BaitSort.key(there))) {
            there.putInt("counter", there.getInt("counter").orElse(0) + cursor.getInt("counter").orElse(0));
            return null;
        }
        inv.remove(id);
        if (cursor != null) {
            inv.put(id, cursor);
        }
        return there;
    }

    static List<Integer> slots() {
        List<Integer> out = new ArrayList<>();
        for (int id = 0; id < 54; id++) {
            out.add(id);
        }
        return out;
    }

    @Test
    void copiesAreMergedThenSorted() {
        // luna 2026-12-16: "the sorter doesnt sort baits". Two breads and two minnows: without merging first, the swap
        // chain drops a bread on the other bread, the server merges them and every later click picks up the wrong thing.
        Map<Integer, NbtCompound> vault = new HashMap<>();
        vault.put(0, BaitSortTest.bait("minnow", "rare"));
        vault.put(1, BaitSortTest.bait("bread", "common"));
        vault.put(3, BaitSortTest.bait("minnow", "rare"));
        vault.put(4, BaitSortTest.bait("bread", "common"));
        vault.put(6, BaitSortTest.bait("worm", "common"));
        vault.put(7, BaitSortTest.bait("squid", "legendary"));
        for (NbtCompound b : vault.values()) {
            b.putInt("counter", 10);
        }
        for (int id = 45; id < 54; id++) {
            vault.put(id, BaitSortTest.item("pane", ""));
        }
        NbtCompound cursor = null;
        List<String> keys = new ArrayList<>();
        for (int id : slots()) {
            keys.add(vault.containsKey(id) ? BaitSort.key(vault.get(id)) : null);
        }
        for (int id : BaitSort.merges(slots(), keys)) {
            cursor = click(vault, id, cursor);
        }
        assertNull(cursor);
        assertEquals(20, vault.get(0).getInt("counter").orElse(0), "the two minnows are one now");
        List<Integer> ranks = new ArrayList<>();
        for (int id : slots()) { // read again, as after the pause
            ranks.add(vault.containsKey(id) ? BaitSort.rank(vault.get(id)) : BaitSort.EMPTY);
        }
        for (int id : BaitSort.clicks(slots(), ranks)) {
            cursor = click(vault, id, cursor);
        }
        assertNull(cursor);
        assertEquals("bread", vault.get(0).getString("name").orElse(""));
        assertEquals(20, vault.get(0).getInt("counter").orElse(0));
        assertEquals("worm", vault.get(1).getString("name").orElse(""));
        assertEquals("minnow", vault.get(2).getString("name").orElse(""));
        assertEquals("squid", vault.get(3).getString("name").orElse(""));
        for (int id = 4; id < 45; id++) {
            assertFalse(vault.containsKey(id), "slot " + id + " is empty");
        }
        assertTrue(vault.get(45).getString("type").orElse("").equals("pane"));
    }
}
