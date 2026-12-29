package dev.landofif.tacklebox.menu;

import net.minecraft.nbt.NbtCompound;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The 17 fishing locations (docs/fishonmc-research.md section 7, minus crew island).
 */
public final class Locations {
    /** {@code name} is the short name that is shown; {@code key} is matched against a menu item's name; {@code wiki} is the wiki table's spelling, which /travel takes too. */
    public record Location(String id, String name, String key, String wiki) {
    }

    public static final List<Location> ALL = List.of(
            new Location("cypress", "cypress", "cypress", "cypress lake"),
            new Location("kenai", "kenai", "kenai", "kenai river"),
            new Location("biwa", "biwa", "biwa", "lake biwa"),
            new Location("murray", "murray", "murray", "murray river"),
            new Location("everglades", "everglades", "everglades", "everglades"),
            new Location("keywest", "key", "key west", "key west"),
            new Location("toledobend", "toledo", "toledo", "toledo bend"),
            new Location("greatlakes", "great lakes", "great lakes", "great lakes"),
            new Location("danube", "danube", "danube", "danube river"),
            new Location("oilrig", "rig", "oil rig", "oil rig"),
            new Location("amazon", "amazon", "amazon", "amazon river"),
            new Location("mediterranean", "med", "mediterranean", "med sea"),
            new Location("capecod", "cape", "cape cod", "cape cod"),
            new Location("hawaii", "hawaii", "hawaii", "hawaii"),
            new Location("lofoten", "lofoten", "lofoten", "lofoten islands"),
            new Location("cairns", "cairns", "cairns", "cairns"),
            new Location("nile", "nile", "nile", "nile river"));

    /**
     * The server's names that are shown shorter, lowercase and as the server writes them: the owner's chosen names, the
     * ones foecollab uses. Longest first, so "toledo bend reservoir" goes before "toledo bend".
     */
    private static final String[][] SHORT = both(
            "toledo bend reservoir", "toledo", "mediterranean sea", "med", "lofoten islands", "lofoten", "cypress lake", "cypress",
            "murray river", "murray", "danube river", "danube", "amazon river", "amazon", "kenai river", "kenai", "toledo bend", "toledo",
            "nile river", "nile", "lake biwa", "biwa", "key west", "key", "cape cod", "cape", "oil rig", "rig");

    private static String[][] both(String... pairs) {
        String[][] out = new String[pairs.length][];
        for (int i = 0; i < pairs.length; i += 2) {
            out[i] = new String[] {pairs[i], pairs[i + 1]};
            out[i + 1] = new String[] {title(pairs[i]), title(pairs[i + 1])};
        }
        return out;
    }

    /** "key west" as "Key West". */
    private static String title(String s) {
        StringBuilder out = new StringBuilder(s);
        for (int i = 0; i < out.length(); i++) {
            if (i == 0 || out.charAt(i - 1) == ' ') {
                out.setCharAt(i, Character.toUpperCase(out.charAt(i)));
            }
        }
        return out.toString();
    }

    /**
     * A text of the server's with a place in it, as it is shown: every place by its short name ("kenai river" is "kenai", the
     * mediterranean sea "med"). Only for text that is drawn, never for matching.
     */
    public static String shown(String text) {
        for (String[] s : SHORT) {
            text = text.replace(s[0], s[1]);
        }
        return text;
    }

    private static final Pattern PLACES = Pattern.compile("\\b(?:" + ALL.stream().map(Location::name).collect(Collectors.joining("|")) + ")\\b");

    /** The mod's own text with the capitals of its places: "bessie · great lakes" as "bessie · Great Lakes". */
    public static String titled(String text) {
        return PLACES.matcher(text).replaceAll(m -> title(m.group()));
    }

    /** The location a menu item is named after, or null. */
    public static Location byName(String plainName) {
        String n = plainName.toLowerCase(Locale.ROOT);
        for (Location l : ALL) {
            if (n.contains(l.key())) {
                return l;
            }
        }
        return null;
    }

    /** The /travel colours: the server adds "*FRENZY!*" to the name of a place in a frenzy; the fabled event's place is from chat. */
    public static final int FRENZY = 0xFF2E8B3A, FABLED = 0xFFE0413A;

    /** The colour of a /travel item by its full name (all fonts), 0 for none. A frenzy goes before the fabled event. */
    public static int mark(String name, String fabledPlace) {
        if (name.toLowerCase(Locale.ROOT).contains("frenzy")) {
            return FRENZY;
        }
        Location loc = byName(name);
        return loc != null && loc == byName(fabledPlace) ? FABLED : 0;
    }

    /** A /travel location item: its custom_data is {@code {fastTravel:1b}}. */
    public static boolean isTravelItem(NbtCompound customData) {
        return customData.contains("fastTravel");
    }

    private Locations() {}
}
