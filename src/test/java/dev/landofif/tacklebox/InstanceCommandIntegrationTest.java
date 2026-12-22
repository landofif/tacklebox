package dev.landofif.tacklebox;

import dev.landofif.tacklebox.menu.FishMenu;
import dev.landofif.tacklebox.menu.Instances;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** /i1 to /i5 through luna's /instances dump (2026-12-22), taken while in instance 5. */
class InstanceCommandIntegrationTest {
    private static List<Instances.Item> items() throws Exception {
        String dump = new String(InstanceCommandIntegrationTest.class.getResourceAsStream("/dumps/instances-20261222.txt")
                .readAllBytes(), StandardCharsets.UTF_8);
        List<Instances.Item> out = new ArrayList<>();
        int slot = -1;
        for (String line : dump.split("\n")) {
            if (line.startsWith("slot ")) {
                slot = Integer.parseInt(line.split(" ")[1]);
            } else if (line.startsWith("  name=\"")) {
                out.add(new Instances.Item(slot, plain(line.substring(8, line.length() - 1)), new ArrayList<>()));
            } else if (line.startsWith("  lore=\"")) {
                out.getLast().lore().add(plain(line.substring(8, line.length() - 1)));
            }
        }
        return out;
    }

    private static String plain(String s) {
        return Glyphs.plain(Text.literal(s));
    }

    @Test
    void everyCommandFindsItsInstance() throws Exception {
        List<Instances.Item> items = items();
        assertTrue(FishMenu.isInstanceList(items.stream().map(Instances.Item::name).toList()));
        for (int n = 1; n <= Instances.COUNT; n++) {
            assertEquals(10 + n, Instances.find(items, n).slot());
        }
    }

    @Test
    void onlyInstanceFiveIsConnected() throws Exception {
        List<Instances.Item> items = items();
        for (int n = 1; n <= Instances.COUNT; n++) {
            assertEquals(n == 5, Instances.connected(Instances.find(items, n)), "instance " + n);
        }
    }
}
