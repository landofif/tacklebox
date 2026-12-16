package dev.landofif.tacklebox.input;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaitSortTest {
    static final int O = BaitSort.OTHER, E = BaitSort.EMPTY;

    static NbtCompound item(String type, String rarity) {
        NbtCompound n = new NbtCompound();
        n.putString("type", type);
        n.putString("rarity", rarity);
        return n;
    }

    /** Plays the clicks on a row of tags (slot id = position): pickup trades cursor and slot. Null is empty. */
    static List<String> play(List<String> row, List<Integer> clicks) {
        List<String> r = new ArrayList<>(row);
        String cursor = null;
        for (int id : clicks) {
            String was = r.get(id);
            r.set(id, cursor);
            cursor = was;
        }
        assertEquals(null, cursor, "nothing left on the cursor");
        return r;
    }

    static List<Integer> ids(int n) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(i);
        }
        return out;
    }

    @Test
    void onlyBaitHasARankCommonFirst() {
        assertEquals(0, BaitSort.rank(item("bait", "common")));
        assertEquals(3, BaitSort.rank(item("bait", "legendary")));
        assertEquals(BaitSort.ORDER.size(), BaitSort.rank(item("bait", "weird")));
        assertEquals(0, BaitSort.rank(item("lure", "common")));
        assertEquals(2, BaitSort.rank(item("lure", "epic")));
        assertEquals(O, BaitSort.rank(item("line", "common")));
        assertEquals(O, BaitSort.rank(new NbtCompound()));
        assertEquals(O, BaitSort.rank(null));
    }

    @Test
    void sortsLowToHigh() {
        List<Integer> ranks = List.of(3, 0, 2, 0, 1, 3);
        List<String> row = List.of("3a", "0a", "2a", "0b", "1a", "3b");
        assertEquals(List.of("0a", "0b", "1a", "2a", "3a", "3b"), play(row, BaitSort.clicks(ids(6), ranks)));
    }

    @Test
    void alreadySortedNeedsNoClicks() {
        assertTrue(BaitSort.clicks(ids(4), List.of(0, 1, 1, 2)).isEmpty());
        assertTrue(BaitSort.clicks(ids(4), List.of(0, O, 1, E)).isEmpty(), "an empty slot after the last bait stays empty");
        assertTrue(BaitSort.clicks(List.of(), List.of()).isEmpty());
        assertTrue(BaitSort.clicks(ids(3), List.of(E, O, E)).isEmpty());
    }

    @Test
    void emptySlotsBetweenBaitAreFilled() {
        // luna 2026-12-15: an empty slot should move all the bait after it back by one
        List<Integer> ranks = List.of(E, 0, E, 1, E, E, 2);
        List<String> row = new ArrayList<>(List.of("", "c", "", "r", "", "", "e"));
        row.replaceAll(s -> s.isEmpty() ? null : s);
        List<String> after = play(row, BaitSort.clicks(ids(7), ranks));
        assertEquals(java.util.Arrays.asList(null, "c", "r", "e", null, null, null), after,
                "the slot before the first bait stays as it was, the gaps after it close");
    }

    @Test
    void otherItemsStayAndAreSkipped() {
        List<Integer> ranks = List.of(2, O, E, 0, O, 1);
        List<String> row = java.util.Arrays.asList("e", "rod", null, "c", "pet", "r");
        assertEquals(java.util.Arrays.asList("c", "rod", "r", "e", "pet", null), play(row, BaitSort.clicks(ids(6), ranks)));
    }

    @Test
    void equalRanksKeepTheirOrder() {
        List<Integer> ranks = List.of(1, 0, 1, E, 0, 2);
        List<String> row = java.util.Arrays.asList("r1", "c1", "r2", null, "c2", "e1");
        assertEquals(java.util.Arrays.asList("c1", "c2", "r1", "r2", "e1", null), play(row, BaitSort.clicks(ids(6), ranks)));
    }

    static NbtCompound bait(String name, String rarity) {
        NbtCompound n = item("bait", rarity);
        n.putString("name", name);
        return n;
    }

    static NbtCompound lure(String name, String color, String size) {
        NbtCompound n = item("lure", "rare");
        n.putString("name", name);
        n.putString("color", color);
        n.putString("size", size);
        return n;
    }

    @Test
    void copiesShareAKey() {
        assertEquals(BaitSort.key(bait("bread", "common")), BaitSort.key(bait("bread", "common")));
        assertTrue(!BaitSort.key(bait("bread", "common")).equals(BaitSort.key(bait("minnow", "common"))));
        assertEquals(BaitSort.key(lure("crankbait", "shad", "small")), BaitSort.key(lure("crankbait", "shad", "small")));
        assertTrue(!BaitSort.key(lure("crankbait", "shad", "small")).equals(BaitSort.key(lure("crankbait", "tigercraw", "small"))),
                "a lure of another colour is not a copy");
        assertEquals(null, BaitSort.key(item("line", "common")));
        NbtCompound plain = item("lure", "rare");
        plain.putString("name", "crankbait");
        assertEquals(null, BaitSort.key(plain), "a lure without colour and size never merges");
        assertEquals(null, BaitSort.key(null));
    }

    @Test
    void laterCopiesArePutOnTheFirst() {
        List<String> keys = java.util.Arrays.asList("a", null, "b", "a", "b", "a");
        assertEquals(List.of(3, 0, 4, 2, 5, 0), BaitSort.merges(ids(6), keys).stream().map(BaitSort.Click::slot).toList());
        assertTrue(BaitSort.merges(ids(6), keys).stream().noneMatch(BaitSort.Click::shift));
        assertTrue(BaitSort.merges(ids(3), java.util.Arrays.asList("a", "b", null)).isEmpty());
    }

    @Test
    void usesTheGivenSlotIds() {
        List<Integer> clicks = BaitSort.clicks(List.of(9, 10, 36), List.of(1, E, 0));
        assertTrue(clicks.stream().allMatch(id -> id == 9 || id == 10 || id == 36));
        assertEquals(List.of(36, 9, 10), clicks, "the common goes to 9, the rare that was there to the empty 10");
    }

    static BaitSort.Click p(int slot) {
        return new BaitSort.Click(slot, false);
    }

    @Test
    void containerCopiesArePulledOntoTheInventoryCopyAndSentBack() {
        // container slots 0-2, inventory slots 10-12: bread in the vault twice and once in the inventory
        List<BaitSort.Click> c = BaitSort.pulls(List.of(0, 1, 2), java.util.Arrays.asList("bread", "worm", "bread"),
                List.of(10, 11, 12), java.util.Arrays.asList(null, "bread", null), List.of(true, false, true));
        assertEquals(List.of(p(0), p(11), p(2), p(11), new BaitSort.Click(11, true)), c);
    }

    @Test
    void withoutAnInventoryCopyOneIsPutOnAnEmptySlotFirst() {
        List<BaitSort.Click> c = BaitSort.pulls(List.of(0, 1), java.util.Arrays.asList("bread", "bread"),
                List.of(10, 11), java.util.Arrays.asList("rod", null), List.of(false, true));
        assertEquals(List.of(p(1), p(11), p(0), p(11), new BaitSort.Click(11, true)), c);
    }

    @Test
    void singleCopiesAndFullInventoriesAreLeftAlone() {
        assertTrue(BaitSort.pulls(List.of(0, 1), java.util.Arrays.asList("bread", "worm"),
                List.of(10), java.util.Arrays.asList((String) null), List.of(true)).isEmpty(), "no copies: nothing to stack");
        assertTrue(BaitSort.pulls(List.of(0, 1), java.util.Arrays.asList("bread", "bread"),
                List.of(10), java.util.Arrays.asList("rod"), List.of(false)).isEmpty(), "no free inventory slot");
        assertEquals(3, BaitSort.pulls(List.of(0), java.util.Arrays.asList("bread"),
                List.of(10), java.util.Arrays.asList("bread"), List.of(false)).size(), "one in each: the vault's goes onto the inventory's and back");
    }

    @Test
    void ranksAreRarityThenBaitBeforeLuresThenName() {
        NbtCompound worm = bait("worm", "common"), bread = bait("bread", "common"), squid = bait("squid", "rare");
        NbtCompound frog = lure("frog", "green", "small"); // a rare lure
        List<Integer> r = BaitSort.ranks(java.util.Arrays.asList(squid, frog, null, worm, item("line", "common"), bread),
                List.of(false, false, true, false, false, false));
        assertEquals(List.of(2, 3, E, 1, O, 0), r);
        assertEquals(List.of(0, 0), BaitSort.ranks(List.of(bait("bread", "common"), bait("bread", "common")), List.of(false, false)),
                "copies share a rank");
    }
}
