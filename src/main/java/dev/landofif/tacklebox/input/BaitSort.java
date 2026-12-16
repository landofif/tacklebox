package dev.landofif.tacklebox.input;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * The bait sort key: the baits and lures (custom_data {@code type} "bait" or "lure", one group) of the open container,
 * or of your main inventory and hotbar in your own inventory, are put in rarity order, common first, legendary last.
 * Empty slots between the first and the last bait are filled, so the bait ends up in one block; other items stay where
 * they are. Copies of the same bait (or lure) are merged first: the server adds them up when one is put on the other,
 * so a swap chain that drops a bait on its copy would empty the cursor early and scramble every later click. Merging
 * then sorting are two steps with a pause between them for the server to send the real slots back. Moves are pickup
 * clicks, {@link #PER_TICK} a tick; it stops if the screen closes.
 */
public final class BaitSort {
    static final List<String> ORDER = List.of("common", "rare", "epic", "legendary", "mythical", "special");
    /** Ranks for slots that are not bait: another item (never moved), or an empty slot (can be filled). */
    static final int OTHER = -1, EMPTY = -2;
    /** Clicks sent per tick, and ticks to wait after merging before the slots are read again for sorting. */
    static final int PER_TICK = 8, PAUSE = 6;

    private static final Deque<Integer> clicks = new ArrayDeque<>();
    private static int syncId = -1;
    private static boolean own;
    /** Set while the merge clicks run: the sort is planned from the slots the server sent back after them. */
    private static boolean sortNext;
    private static boolean sorting;
    private static int wait;

    private BaitSort() {}

    /** Where a bait's or lure's rarity goes in the order; unknown rarities last. -1 for anything else. */
    static int rank(NbtCompound data) {
        String type = data == null ? "" : data.getString("type").orElse("");
        if (!type.equals("bait") && !type.equals("lure")) {
            return OTHER;
        }
        int i = ORDER.indexOf(data.getString("rarity").orElse(""));
        return i < 0 ? ORDER.size() : i;
    }

    /**
     * What makes two baits copies the server merges: the same name for bait, the same name, colour and size for lures.
     * Null for anything that is not bait or a lure.
     */
    static String key(NbtCompound data) {
        if (rank(data) < 0) {
            return null;
        }
        String type = data.getString("type").orElse("");
        String k = type + "|" + data.getString("name").orElse("");
        if (type.equals("lure")) {
            k += "|" + data.get("color") + "|" + data.get("size");
        }
        return k;
    }

    /** The slot ids to pickup-click to merge copies: each later copy is picked up and put on the first one. */
    static List<Integer> merges(List<Integer> slots, List<String> keys) {
        java.util.Map<String, Integer> first = new java.util.HashMap<>();
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            String k = keys.get(i);
            if (k == null) {
                continue;
            }
            Integer f = first.putIfAbsent(k, slots.get(i));
            if (f != null) {
                out.add(slots.get(i));
                out.add(f);
            }
        }
        return out;
    }

    /**
     * The slot ids to pickup-click, in order. {@code slots} are the slot ids in the order they are filled, {@code ranks}
     * the rank of each ({@link #OTHER}, {@link #EMPTY} or a bait's rank). Every bait goes straight to its final slot:
     * a click picks it up, the click on its slot puts it down and picks up what was there, which goes to its own
     * slot next, until a click lands on an empty slot. Equal ranks keep their order.
     */
    static List<Integer> clicks(List<Integer> slots, List<Integer> ranks) {
        int first = -1, last = -1;
        for (int i = 0; i < ranks.size(); i++) {
            if (ranks.get(i) >= 0) {
                if (first < 0) {
                    first = i;
                }
                last = i;
            }
        }
        List<Integer> out = new ArrayList<>();
        if (first < 0) {
            return out;
        }
        // the slots bait may end up in: bait and empty slots from the first bait to the last
        List<Integer> places = new ArrayList<>();
        List<Integer> items = new ArrayList<>(); // place index of each bait, in slot order
        for (int i = first; i <= last; i++) {
            int r = ranks.get(i);
            if (r == OTHER) {
                continue;
            }
            if (r >= 0) {
                items.add(places.size());
            }
            places.add(i);
        }
        int[] at = new int[places.size()]; // which bait (index in items) is in each place, -1 for none
        Arrays.fill(at, -1);
        for (int b = 0; b < items.size(); b++) {
            at[items.get(b)] = b;
        }
        List<Integer> sorted = new ArrayList<>();
        for (int b = 0; b < items.size(); b++) {
            sorted.add(b);
        }
        sorted.sort(Comparator.comparingInt(b -> ranks.get(places.get(items.get(b))))); // stable
        int[] target = new int[items.size()];
        int[] where = new int[items.size()];
        for (int k = 0; k < sorted.size(); k++) {
            target[sorted.get(k)] = k;
        }
        for (int b = 0; b < items.size(); b++) {
            where[b] = items.get(b);
        }
        for (int k = 0; k < sorted.size(); k++) {
            int b = sorted.get(k);
            if (where[b] == k) {
                continue;
            }
            // pick b up and carry the chain until it ends on an empty place
            out.add(slots.get(places.get(where[b])));
            at[where[b]] = -1;
            int held = b;
            while (held >= 0) {
                int to = target[held];
                out.add(slots.get(places.get(to)));
                int was = at[to];
                at[to] = held;
                where[held] = to;
                held = was;
            }
        }
        return out;
    }

    /** The pressed key in {@code screen}: merges copies, then sorts, in your inventory or the open container. */
    public static void start(Screen screen) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(screen instanceof HandledScreen<?> hs) || screen instanceof CreativeInventoryScreen
                || mc.player == null || !clicks.isEmpty() || sortNext) {
            return;
        }
        ScreenHandler handler = hs.getScreenHandler();
        if (!handler.getCursorStack().isEmpty()) {
            return;
        }
        own = screen instanceof InventoryScreen;
        syncId = handler.syncId;
        wait = 0;
        List<Slot> region = region(handler);
        List<Integer> merge = merges(region.stream().map(sl -> sl.id).toList(),
                region.stream().map(sl -> sl.getStack().isEmpty() ? null : key(data(sl.getStack()))).toList());
        if (merge.isEmpty()) {
            planSort(handler);
        } else {
            clicks.addAll(merge);
            sorting = false;
            sortNext = true;
        }
    }

    /** The slots that are sorted: the container's own, or your main inventory then the hotbar in your inventory. */
    private static List<Slot> region(ScreenHandler handler) {
        List<Slot> out = new ArrayList<>();
        for (Slot slot : handler.slots) {
            boolean player = slot.inventory instanceof PlayerInventory;
            if (own ? player && slot.getIndex() < 36 : !player) { // slot ids: main inventory, then the hotbar
                out.add(slot);
            }
        }
        return out;
    }

    private static void planSort(ScreenHandler handler) {
        List<Slot> region = region(handler);
        clicks.addAll(clicks(region.stream().map(sl -> sl.id).toList(),
                region.stream().map(sl -> sl.getStack().isEmpty() ? EMPTY : rank(data(sl.getStack()))).toList()));
        sorting = true;
    }

    public static void tick(MinecraftClient mc) {
        if (clicks.isEmpty() && !sortNext) {
            return;
        }
        if (mc.player == null || mc.interactionManager == null || !(mc.currentScreen instanceof HandledScreen<?> hs)
                || hs.getScreenHandler().syncId != syncId) {
            clicks.clear();
            sortNext = false;
            return;
        }
        ScreenHandler handler = hs.getScreenHandler();
        if (clicks.isEmpty()) { // merging done: wait for the server's slots, then sort them
            if (++wait < PAUSE) {
                return;
            }
            sortNext = false;
            if (handler.getCursorStack().isEmpty()) {
                planSort(handler);
            }
            return;
        }
        for (int n = 0; n < PER_TICK && !clicks.isEmpty(); n++) {
            int id = clicks.poll();
            ItemStack cursor = handler.getCursorStack();
            if (id < 0 || id >= handler.slots.size() || (sorting && !cursor.isEmpty() && copies(cursor, handler.slots.get(id).getStack()))) {
                clicks.clear(); // the server would merge the two instead of trading places: stop rather than mix things up
                return;
            }
            mc.interactionManager.clickSlot(syncId, id, 0, SlotActionType.PICKUP, mc.player);
        }
        wait = 0;
    }

    private static boolean copies(ItemStack a, ItemStack b) {
        String k = b.isEmpty() ? null : key(data(b));
        return k != null && k.equals(key(data(a)));
    }

    private static NbtCompound data(ItemStack stack) {
        NbtComponent c = stack.isEmpty() ? null : stack.get(DataComponentTypes.CUSTOM_DATA);
        return c == null ? null : c.copyNbt();
    }
}
