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

    /** The vault (slots 0-53, bottom row panes) and inventory (54-89) as the server keeps them, with a cursor. */
    static final class Server {
        final Map<Integer, NbtCompound> slots = new HashMap<>();
        NbtCompound cursor;

        static boolean inventory(int id) {
            return id >= 54;
        }

        /** Pickup: a bait put on a copy of itself in the inventory merges (uses add up); otherwise they trade places. */
        void pick(int id) {
            NbtCompound there = slots.get(id);
            String k = cursor == null || there == null ? null : BaitSort.key(cursor);
            if (inventory(id) && k != null && k.equals(BaitSort.key(there))) {
                there.putInt("counter", there.getInt("counter").orElse(0) + cursor.getInt("counter").orElse(0));
                cursor = null;
                return;
            }
            slots.remove(id);
            if (cursor != null) {
                slots.put(id, cursor);
            }
            cursor = there;
        }

        /** Shift-click from the inventory: to the first empty vault slot. */
        void shift(int id) {
            for (int to = 0; to < 45; to++) {
                if (!slots.containsKey(to)) {
                    slots.put(to, slots.remove(id));
                    return;
                }
            }
        }

        void play(List<BaitSort.Click> clicks) {
            for (BaitSort.Click c : clicks) {
                if (c.shift()) {
                    shift(c.slot());
                } else {
                    pick(c.slot());
                }
            }
            assertNull(cursor, "nothing left on the cursor");
        }

        List<Integer> ids(int from, int to) {
            List<Integer> out = new ArrayList<>();
            for (int id = from; id < to; id++) {
                out.add(id);
            }
            return out;
        }

        List<String> keys(List<Integer> ids) {
            return ids.stream().map(id -> slots.containsKey(id) ? BaitSort.key(slots.get(id)) : null).toList();
        }

        List<Boolean> empty(List<Integer> ids) {
            return ids.stream().map(id -> !slots.containsKey(id)).toList();
        }

        List<Integer> ranks(List<Integer> ids) {
            return BaitSort.ranks(ids.stream().map(slots::get).toList(), empty(ids));
        }
    }

    @Test
    void inventoryAndVaultCopiesAreStackedIntoTheVaultThenSorted() {
        // luna 2026-12-16: "it doesnt stack similar baits": bread bought into the inventory and two breads in the vault
        // end up as one bread in the vault, put together in the inventory, where the server merges them
        Server s = new Server();
        s.slots.put(0, BaitSortTest.bait("worm", "common"));
        s.slots.put(1, BaitSortTest.bait("bread", "common"));
        s.slots.put(2, BaitSortTest.bait("squid", "legendary"));
        s.slots.put(4, BaitSortTest.bait("bread", "common"));
        s.slots.put(5, BaitSortTest.bait("minnow", "rare"));
        s.slots.put(6, BaitSortTest.bait("minnow", "rare"));
        for (NbtCompound b : s.slots.values()) {
            b.putInt("counter", 10);
        }
        for (int id = 45; id < 54; id++) {
            s.slots.put(id, BaitSortTest.item("pane", ""));
        }
        s.slots.put(60, BaitSortTest.bait("bread", "common"));
        s.slots.get(60).putInt("counter", 5);
        s.slots.put(61, BaitSortTest.item("fishing_rod", "rare"));
        List<Integer> box = s.ids(0, 54), inv = s.ids(54, 90);

        s.play(BaitSort.merges(inv, s.keys(inv)));
        s.play(BaitSort.pulls(box, s.keys(box), inv, s.keys(inv), s.empty(inv)));
        s.play(BaitSort.clicks(box, s.ranks(box)).stream().map(id -> new BaitSort.Click(id, false)).toList());
        s.play(BaitSort.clicks(inv, s.ranks(inv)).stream().map(id -> new BaitSort.Click(id, false)).toList());

        assertEquals("bread", s.slots.get(0).getString("name").orElse(""));
        assertEquals(25, s.slots.get(0).getInt("counter").orElse(0), "both vault breads and the bought one are one stack");
        assertEquals("worm", s.slots.get(1).getString("name").orElse(""));
        assertEquals("minnow", s.slots.get(2).getString("name").orElse(""));
        assertEquals(20, s.slots.get(2).getInt("counter").orElse(0));
        assertEquals("squid", s.slots.get(3).getString("name").orElse(""));
        for (int id = 4; id < 45; id++) {
            assertFalse(s.slots.containsKey(id), "slot " + id + " is empty");
        }
        assertEquals("pane", s.slots.get(45).getString("type").orElse(""));
        assertFalse(s.slots.containsKey(60), "the bought bread went into the vault");
        assertEquals("fishing_rod", s.slots.get(61).getString("type").orElse(""));
    }
}
