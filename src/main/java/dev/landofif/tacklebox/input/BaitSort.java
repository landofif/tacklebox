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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The bait sort key, in steps like foecollab's sorter (its behaviour, not its code). Bait and lures are custom_data
 * {@code type} "bait" or "lure". Copies (see {@link #key}) only add up in your inventory: the server merges one put on
 * the other there, not in a vault or chest.
 * <ol>
 * <li>Copies in your inventory are merged.</li>
 * <li>In a vault or chest, bait that has copies there is pulled into your inventory, merged and shift-clicked back:
 * the container's copies are put on your inventory copy (or on one of them moved to an empty inventory slot first),
 * then the stack goes back.</li>
 * <li>The container (in a vault or chest) and your main inventory and hotbar are sorted: rarity, bait before lures,
 * then name. Empty slots between the first and the last bait are filled; other items stay where they are.</li>
 * </ol>
 * Each step reads the slots again after a pause of {@link #PAUSE} ticks (the client guesses a swap where the server
 * merges, so the real slots come back later). Clicks go {@link #PER_TICK} a tick; it stops if the screen closes.
 */
public final class BaitSort {
    static final List<String> ORDER = List.of("common", "rare", "epic", "legendary", "mythical", "special");
    /** Ranks for slots that are not bait: another item (never moved), or an empty slot (can be filled). */
    static final int OTHER = -1, EMPTY = -2;
    /** Clicks sent per tick, and ticks to wait before a step reads the slots again. */
    static final int PER_TICK = 8, PAUSE = 6;
    /** A click: slot id, and whether it is a shift-click. */
    record Click(int slot, boolean shift) {
        static Click pick(int slot) {
            return new Click(slot, false);
        }
    }

    private enum Step { MERGE, PULL, SORT_CONTAINER, SORT_INVENTORY }

    private static final Deque<Click> clicks = new ArrayDeque<>();
    private static final Deque<Step> steps = new ArrayDeque<>();
    private static int syncId = -1;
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
     * What makes two baits copies the server merges: the same custom_data name for bait, the same name, colour and size
     * for lures (a lure without a colour or size never merges). Null for anything that is not bait or a lure.
     */
    static String key(NbtCompound data) {
        if (rank(data) < 0) {
            return null;
        }
        String type = data.getString("type").orElse("");
        String name = data.getString("name").orElse("");
        if (name.isEmpty()) {
            return null;
        }
        if (type.equals("lure")) {
            if (!data.contains("color") || !data.contains("size")) {
                return null;
            }
            return type + "|" + name + "|" + data.get("color") + "|" + data.get("size");
        }
        return type + "|" + name;
    }

    /** The clicks that merge copies in your inventory: each later copy is picked up and put on the first one. */
    static List<Click> merges(List<Integer> slots, List<String> keys) {
        Map<String, Integer> first = new HashMap<>();
        List<Click> out = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            String k = keys.get(i);
            if (k == null) {
                continue;
            }
            Integer f = first.putIfAbsent(k, slots.get(i));
            if (f != null) {
                out.add(Click.pick(slots.get(i)));
                out.add(Click.pick(f));
            }
        }
        return out;
    }

    /**
     * The clicks that stack the container's copies. For each bait with more than one copy between the container and
     * your inventory, and at least one in the container: the inventory copy is the stack (or, with none, the
     * container's last copy is put on an empty inventory slot first), every container copy is picked up and put on it,
     * and a shift-click sends it back. {@code invKeys} null with {@code invEmpty} true is an empty inventory slot.
     * Keys with no free inventory slot to use are left alone.
     */
    static List<Click> pulls(List<Integer> boxSlots, List<String> boxKeys, List<Integer> invSlots, List<String> invKeys,
                             List<Boolean> invEmpty) {
        Map<String, List<Integer>> inBox = new java.util.LinkedHashMap<>();
        for (int i = 0; i < boxSlots.size(); i++) {
            if (boxKeys.get(i) != null) {
                inBox.computeIfAbsent(boxKeys.get(i), k -> new ArrayList<>()).add(boxSlots.get(i));
            }
        }
        Map<String, Integer> inInv = new HashMap<>();
        Deque<Integer> free = new ArrayDeque<>();
        for (int i = 0; i < invSlots.size(); i++) {
            if (invKeys.get(i) != null) {
                inInv.putIfAbsent(invKeys.get(i), invSlots.get(i));
            } else if (invEmpty.get(i)) {
                free.add(invSlots.get(i));
            }
        }
        List<Click> out = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> e : inBox.entrySet()) {
            List<Integer> copies = new ArrayList<>(e.getValue());
            Integer stack = inInv.get(e.getKey());
            if (stack == null) {
                if (copies.size() < 2 || free.isEmpty()) {
                    continue;
                }
                stack = free.poll();
                out.add(Click.pick(copies.remove(copies.size() - 1)));
                out.add(Click.pick(stack));
            }
            for (int c : copies) {
                out.add(Click.pick(c));
                out.add(Click.pick(stack));
            }
            out.add(new Click(stack, true));
        }
        return out;
    }

    /**
     * Sort ranks for a region: {@link #OTHER}, {@link #EMPTY}, or the place of the bait in the order rarity, bait before
     * lures, name (equal ones share a rank). {@code data} null with {@code empty} true is an empty slot.
     */
    static List<Integer> ranks(List<NbtCompound> data, List<Boolean> empty) {
        Comparator<NbtCompound> order = Comparator.<NbtCompound>comparingInt(BaitSort::rank)
                .thenComparing(d -> d.getString("type").orElse("").equals("lure"))
                .thenComparing(d -> d.getString("name").orElse(""));
        List<NbtCompound> baits = new ArrayList<>();
        for (NbtCompound d : data) {
            if (rank(d) >= 0) {
                baits.add(d);
            }
        }
        baits.sort(order);
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            NbtCompound d = data.get(i);
            if (empty.get(i)) {
                out.add(EMPTY);
            } else if (rank(d) < 0) {
                out.add(OTHER);
            } else {
                int r = 0;
                while (order.compare(baits.get(r), d) < 0) {
                    r++;
                }
                out.add(r);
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

    /** The pressed key in {@code screen}: stacks, then sorts, in your inventory or the open vault or chest. */
    public static void start(Screen screen) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(screen instanceof HandledScreen<?> hs) || screen instanceof CreativeInventoryScreen
                || mc.player == null || !clicks.isEmpty() || !steps.isEmpty()) {
            return;
        }
        ScreenHandler handler = hs.getScreenHandler();
        if (!handler.getCursorStack().isEmpty()) {
            return;
        }
        syncId = handler.syncId;
        steps.add(Step.MERGE);
        if (!(screen instanceof InventoryScreen)) {
            steps.add(Step.PULL);
            steps.add(Step.SORT_CONTAINER);
        }
        steps.add(Step.SORT_INVENTORY);
        wait = PAUSE; // the first step starts on the next tick
    }

    private static List<Slot> inventory(ScreenHandler handler) {
        List<Slot> out = new ArrayList<>();
        for (Slot slot : handler.slots) { // slot ids: main inventory, then the hotbar
            if (slot.inventory instanceof PlayerInventory && slot.getIndex() < 36) {
                out.add(slot);
            }
        }
        return out;
    }

    private static List<Slot> container(ScreenHandler handler) {
        List<Slot> out = new ArrayList<>();
        for (Slot slot : handler.slots) {
            if (!(slot.inventory instanceof PlayerInventory)) {
                out.add(slot);
            }
        }
        return out;
    }

    private static List<Integer> ids(List<Slot> slots) {
        return slots.stream().map(sl -> sl.id).toList();
    }

    private static List<String> keys(List<Slot> slots) {
        return slots.stream().map(sl -> sl.getStack().isEmpty() ? null : key(data(sl.getStack()))).toList();
    }

    private static List<Click> plan(Step step, ScreenHandler handler) {
        List<Slot> inv = inventory(handler);
        return switch (step) {
            case MERGE -> merges(ids(inv), keys(inv));
            case PULL -> {
                List<Slot> box = container(handler);
                yield pulls(ids(box), keys(box), ids(inv), keys(inv), inv.stream().map(sl -> sl.getStack().isEmpty()).toList());
            }
            case SORT_CONTAINER -> sortClicks(container(handler));
            case SORT_INVENTORY -> sortClicks(inv);
        };
    }

    private static List<Click> sortClicks(List<Slot> region) {
        List<Integer> ranks = ranks(region.stream().map(sl -> data(sl.getStack())).toList(),
                region.stream().map(sl -> sl.getStack().isEmpty()).toList());
        return clicks(ids(region), ranks).stream().map(Click::pick).toList();
    }

    public static void tick(MinecraftClient mc) {
        if (clicks.isEmpty() && steps.isEmpty()) {
            return;
        }
        if (mc.player == null || mc.interactionManager == null || !(mc.currentScreen instanceof HandledScreen<?> hs)
                || hs.getScreenHandler().syncId != syncId) {
            clicks.clear();
            steps.clear();
            return;
        }
        ScreenHandler handler = hs.getScreenHandler();
        if (clicks.isEmpty()) { // between steps: wait for the server's slots, then plan the next step from them
            if (++wait < PAUSE) {
                return;
            }
            wait = 0;
            if (!handler.getCursorStack().isEmpty()) {
                steps.clear(); // something is held that should not be: stop rather than mix things up
                return;
            }
            Step step = steps.poll();
            sorting = step == Step.SORT_CONTAINER || step == Step.SORT_INVENTORY;
            clicks.addAll(plan(step, handler));
            if (clicks.isEmpty()) {
                wait = PAUSE; // nothing to do in this step: go on at once
            }
            return;
        }
        for (int n = 0; n < PER_TICK && !clicks.isEmpty(); n++) {
            Click c = clicks.poll();
            ItemStack cursor = handler.getCursorStack();
            if (c.slot() < 0 || c.slot() >= handler.slots.size()
                    || (sorting && !cursor.isEmpty() && copies(cursor, handler.slots.get(c.slot()).getStack()))) {
                clicks.clear(); // the server would merge the two instead of trading places: stop
                steps.clear();
                return;
            }
            mc.interactionManager.clickSlot(syncId, c.slot(), 0, c.shift() ? SlotActionType.QUICK_MOVE : SlotActionType.PICKUP, mc.player);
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
