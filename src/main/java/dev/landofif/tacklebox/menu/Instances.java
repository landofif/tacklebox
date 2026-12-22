package dev.landofif.tacklebox.menu;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the /instances menu for /i1 to /i5. Pure, the tests run it; input/InstanceCommand does the click. */
public final class Instances {
    /** A chest slot: its plain name and its plain lore lines. */
    public record Item(int slot, String name, List<String> lore) {}

    /** /i1 up to this one. */
    public static final int COUNT = 5;

    private static final Pattern NAME = Pattern.compile("instance (\\d+)\\b.*");

    private Instances() {}

    /** The instance's item, found by its name ("instance 3 (8/75)"), or null when the list does not have it. */
    public static Item find(List<Item> items, int number) {
        for (Item i : items) {
            Matcher m = NAME.matcher(i.name().trim());
            if (m.matches() && m.group(1).equals(String.valueOf(number))) {
                return i;
            }
        }
        return null;
    }

    /** Whether this is the instance you are in ("Currently Connected."). */
    public static boolean connected(Item item) {
        return item.lore().stream().anyMatch(l -> l.contains("currently connected"));
    }
}
