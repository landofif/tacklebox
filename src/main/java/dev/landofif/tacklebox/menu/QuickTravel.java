package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.menu.Locations.Location;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What `/travel <place>` and the place commands (/cyp, /biwa, ...) pick: the place from what was typed, its item in the
 * /tt menu, and the teleport in the place's own menu. Pure, the tests run it; input/TravelCommand does the clicks.
 */
public final class QuickTravel {
    /** A chest slot as the picker needs it: the plain name, and whether its custom_data has fastTravel or tp. */
    public record Item(int slot, String name, boolean travel, boolean tp) {}

    /** What was typed after /travel: the place, and the teleport's number counted from 1, or {@link #DEFAULT} without one. */
    public record Typed(String place, int number) {}

    /** No number typed: the place's usual teleport, see {@link #spot}. */
    public static final int DEFAULT = -1;

    private static final Pattern NUMBERED = Pattern.compile("(.*?)\\s*(\\d+)\\s*");

    /** The commands that travel on their own: each short name without spaces, and "cyp". */
    public static final List<String> COMMANDS = commands();

    private QuickTravel() {}

    private static List<String> commands() {
        List<String> out = new ArrayList<>();
        for (Location l : Locations.ALL) {
            out.add(squash(l.name()));
            if (l.id().equals("cypress")) {
                out.add("cyp");
            }
        }
        return List.copyOf(out);
    }

    /** The names /travel suggests: the short names, as written. */
    public static List<String> suggestions() {
        return Locations.ALL.stream().map(Location::name).toList();
    }

    /** Splits "murray 2" into the place and the number. */
    public static Typed parse(String typed) {
        Matcher m = NUMBERED.matcher(typed);
        if (!m.matches()) {
            return new Typed(typed.trim(), DEFAULT);
        }
        String digits = m.group(2);
        return new Typed(m.group(1).trim(), digits.length() > 6 ? 999_999 : Integer.parseInt(digits));
    }

    /**
     * The place for what was typed: a short name, id or full name (spaces and case ignored), else the start of exactly one
     * place's name ("cyp", "lof"). Null when nothing or more than one place fits.
     */
    public static Location find(String typed) {
        String t = squash(typed);
        if (t.isEmpty()) {
            return null;
        }
        for (Location l : Locations.ALL) {
            if (t.equals(squash(l.name())) || t.equals(l.id()) || t.equals(squash(l.key())) || t.equals(squash(l.wiki()))) {
                return l;
            }
        }
        Location full = Locations.byName(typed.trim()); // the server's own names, "toledo bend reservoir"
        if (full != null) {
            return full;
        }
        Location hit = null;
        for (Location l : Locations.ALL) {
            if (squash(l.name()).startsWith(t) || squash(l.key()).startsWith(t) || squash(l.wiki()).startsWith(t)) {
                if (hit != null) {
                    return null;
                }
                hit = l;
            }
        }
        return hit;
    }

    /** Which teleport of the place's menu to take, counted from 0: cypress takes its second, every other place its first. */
    public static int spot(Location l) {
        return l.id().equals("cypress") ? 1 : 0;
    }

    /** The /tt menu: any item with fastTravel. */
    public static boolean isTravelMenu(List<Item> items) {
        return items.stream().anyMatch(Item::travel);
    }

    /** The slot of the place's item in the /tt menu, or -1. Found by its name, so a frenzy tag after it does not matter. */
    public static int placeSlot(List<Item> items, Location l) {
        for (Item i : items) {
            if (i.travel() && Locations.byName(i.name()) == l) {
                return i.slot();
            }
        }
        return -1;
    }

    /** How many teleports a place's menu has. */
    public static int spots(List<Item> items) {
        return (int) items.stream().filter(Item::tp).count();
    }

    /**
     * The slot of the teleport to take in a place's menu (items with tp, in slot order), or -1 when it isn't there. A typed
     * number takes exactly that teleport. With {@link #DEFAULT}, a place with fewer teleports than {@link #spot} asks for
     * gets its last one.
     */
    public static int spotSlot(List<Item> items, Location l, int number) {
        List<Item> tps = items.stream().filter(Item::tp).sorted(Comparator.comparingInt(Item::slot)).toList();
        if (tps.isEmpty()) {
            return -1;
        }
        if (number != DEFAULT) {
            return number >= 1 && number <= tps.size() ? tps.get(number - 1).slot() : -1;
        }
        return tps.get(Math.min(spot(l), tps.size() - 1)).slot();
    }

    private static String squash(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }
}
