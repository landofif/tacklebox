package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.display.PetSale;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;

import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;

/**
 * The item search (setting itemSearch, drawn by screen/ItemSearchBar): which items match what was typed.
 * Plain words match the item's name, its tooltip (lore) and its item data, every word somewhere, any case, small
 * capitals read as letters. A filter compares a number: {@code quality>=80} (armor), {@code level>10} (pets),
 * {@code rating>=60} (pets), {@code luck>100} and {@code scale<50} (armor, or a pet's two max values added).
 * Works like foecollab's container search, written here from the item data in docs/fishonmc-research.md.
 */
public final class ItemSearch {
    public static final List<String> FIELDS = List.of("quality", "level", "rating", "luck", "scale");
    /** Longest first, so {@code >=} is not read as {@code >}. */
    private static final List<String> OPS = List.of(">=", "<=", "==", ">", "<", "=");

    /** What was typed: either words to find, or a field, an operator and a number. */
    public record Query(List<String> words, String field, String op, double value) {
        public boolean blank() {
            return field == null && words.isEmpty();
        }

        public boolean filter() {
            return field != null;
        }
    }

    private ItemSearch() {}

    public static Query parse(String raw) {
        String s = raw == null ? "" : Glyphs.fromSmallCaps(raw).strip().toLowerCase(Locale.ROOT);
        for (String field : FIELDS) {
            if (!s.startsWith(field)) {
                continue;
            }
            String rest = s.substring(field.length()).strip();
            for (String op : OPS) {
                if (rest.startsWith(op)) {
                    String num = rest.substring(op.length()).strip().replace("%", "").replace(",", "");
                    try {
                        return new Query(List.of(), field, op.equals("=") ? "==" : op, Double.parseDouble(num));
                    } catch (NumberFormatException e) {
                        break; // "level>" while typing: search it as words until a number follows
                    }
                }
            }
        }
        return new Query(s.isEmpty() ? List.of() : List.of(s.split("\\s+")), null, null, 0);
    }

    /** Does an item with this search text (see {@link #haystack}) and custom_data match? Nothing matches a blank query. */
    public static boolean matches(Query q, String haystack, NbtCompound data) {
        if (q.blank()) {
            return false;
        }
        if (q.filter()) {
            OptionalDouble v = data == null ? OptionalDouble.empty() : value(q.field(), data);
            return v.isPresent() && compare(round(v.getAsDouble()), q.op(), round(q.value()));
        }
        for (String w : q.words()) {
            if (!haystack.contains(w)) {
                return false;
            }
        }
        return true;
    }

    public static boolean matches(Query q, ItemStack st) {
        if (q.blank() || st.isEmpty()) {
            return false;
        }
        NbtComponent c = st.get(DataComponentTypes.CUSTOM_DATA);
        NbtCompound data = c == null ? null : c.copyNbt();
        if (q.filter()) {
            return matches(q, "", data);
        }
        List<String> lore = new java.util.ArrayList<>();
        var l = st.get(DataComponentTypes.LORE);
        if (l != null) {
            l.lines().forEach(line -> lore.add(Glyphs.plain(line)));
        }
        StringBuilder values = new StringBuilder();
        if (data != null) {
            values(data, values);
        }
        return matches(q, haystack(Registries.ITEM.getId(st.getItem()).getPath(), Glyphs.plain(st.getName()), lore,
                values.toString()), data);
    }

    /** The text values of the item data, not its keys: every item has a {@code rarity} key, so "rare" would match all. */
    public static void values(NbtElement e, StringBuilder out) {
        if (e instanceof NbtCompound c) {
            for (String k : c.getKeys()) {
                values(c.get(k), out);
            }
        } else if (e instanceof NbtList l) {
            for (NbtElement x : l) {
                values(x, out);
            }
        } else if (e instanceof NbtString str) {
            out.append(str.value().replace('_', ' ')).append('\n');
        }
    }

    /** Everything words are looked for in: item id, name, tooltip lines and the item data's text values, lower case. */
    public static String haystack(String itemId, String name, List<String> lore, String data) {
        StringBuilder sb = new StringBuilder(itemId.replace('_', ' ')).append('\n').append(name);
        for (String line : lore) {
            sb.append('\n').append(line);
        }
        sb.append('\n').append(data);
        return Glyphs.fromSmallCaps(sb.toString()).toLowerCase(Locale.ROOT);
    }

    /** The number a filter compares, or empty when the item has none (a fish has no quality). */
    public static OptionalDouble value(String field, NbtCompound data) {
        boolean pet = "pet".equals(data.getString("type", ""));
        return switch (field) {
            case "quality" -> pet ? OptionalDouble.empty() : num(data, "quality");
            case "level" -> pet ? num(data, "level") : OptionalDouble.empty();
            case "rating" -> pet ? PetSale.rating(data) : OptionalDouble.empty();
            case "luck" -> stat(data, pet, 0);
            case "scale" -> stat(data, pet, 1);
            default -> OptionalDouble.empty();
        };
    }

    /** Armor: {@code base[i].cur}. Pet: {@code cbase[i].cur_max + lbase[i].cur_max}. Index 0 is luck, 1 scale. */
    private static OptionalDouble stat(NbtCompound data, boolean pet, int i) {
        if (pet) {
            OptionalDouble c = num(data.getListOrEmpty("cbase").getCompoundOrEmpty(i), "cur_max");
            OptionalDouble l = num(data.getListOrEmpty("lbase").getCompoundOrEmpty(i), "cur_max");
            return c.isPresent() && l.isPresent() ? OptionalDouble.of(c.getAsDouble() + l.getAsDouble()) : OptionalDouble.empty();
        }
        NbtList base = data.getListOrEmpty("base");
        return base.size() > i ? num(base.getCompoundOrEmpty(i), "cur") : OptionalDouble.empty();
    }

    private static OptionalDouble num(NbtCompound c, String key) {
        return c.getDouble(key).map(OptionalDouble::of).orElse(OptionalDouble.empty());
    }

    private static double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static boolean compare(double a, String op, double b) {
        return switch (op) {
            case ">=" -> a >= b;
            case "<=" -> a <= b;
            case ">" -> a > b;
            case "<" -> a < b;
            default -> a == b;
        };
    }
}
