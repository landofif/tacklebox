package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.menu.Instances.Item;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InstancesTest {
    private static Item item(int slot, String name, String lore) {
        return new Item(slot, name, List.of(lore));
    }

    @Test
    void findsByNameWhateverTheSlot() {
        List<Item> items = List.of(item(20, "instance 3 (8/75)", ""), item(11, "instance 1 (75/75)", ""));
        assertEquals(20, Instances.find(items, 3).slot());
        assertEquals(11, Instances.find(items, 1).slot());
    }

    @Test
    void onlyTheWholeNumberCounts() {
        List<Item> items = List.of(item(11, "instance 12 (1/75)", ""), item(49, "close", ""), item(4, "instances", ""));
        assertNull(Instances.find(items, 1));
        assertNull(Instances.find(items, 2));
        assertNull(Instances.find(List.of(), 1));
    }

    @Test
    void connectedIsReadFromTheLore() {
        assertTrue(Instances.connected(item(15, "instance 5 (8/75)", "currently connected.")));
        assertFalse(Instances.connected(item(11, "instance 1 (8/75)", "click to connect.")));
        assertFalse(Instances.connected(new Item(11, "instance 1 (8/75)", List.of())));
    }
}
