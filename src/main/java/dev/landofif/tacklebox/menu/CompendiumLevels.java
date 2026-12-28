package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.display.PetSale;
import dev.landofif.tacklebox.hud.XpEstimate;
import dev.landofif.tacklebox.ui.Foe;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The locations in the fish compendium (setting compendiumLevels): the level drawn where a stack count goes, and a
 * tooltip line with all the location xp you have out of what level 20 needs. The server only shows the xp into the
 * current level, so the levels below it are added from the wiki's table ({@link XpEstimate#need}). Display only.
 */
public final class CompendiumLevels {
    /** The lore line {@code Level: [11] (929.25/432K)} as {@link Glyphs#plain} gives it. */
    private static final Pattern LINE = Pattern.compile("^level: \\[(\\d+)]\\s*\\(\\s*([\\d.,]+)\\s*([kmb]?)\\s*/");
    /** The compendium's title art (U+D502). */
    private static final char TITLE = '\uD502';
    /** All location xp from nothing to level 20: 11,025,000. */
    static final double TOTAL = total(Power.MAX_LEVEL);

    /** A location's level and the xp into it, as its tooltip says. */
    public record Level(int level, double into) {
        /** All xp earned at the location; at the top it stops at {@link #TOTAL}. */
        double have() {
            return level >= Power.MAX_LEVEL ? TOTAL : Math.min(TOTAL, total(level) + into);
        }
    }

    private CompendiumLevels() {}

    public static boolean isCompendium(Text title) {
        return title.getString().indexOf(TITLE) >= 0;
    }

    /** Xp from nothing to {@code level}. */
    static double total(int level) {
        double sum = 0;
        for (int n = 1; n <= level; n++) {
            sum += XpEstimate.need(n);
        }
        return sum;
    }

    /** The level of a compendium location item, or null for any other item. */
    public static @Nullable Level of(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        return lore == null ? null : of(stack.getName(), lore.lines());
    }

    static @Nullable Level of(Text name, List<Text> lore) {
        if (Locations.byName(Glyphs.plain(name)) == null) {
            return null;
        }
        for (Text line : lore) {
            Matcher m = LINE.matcher(Glyphs.plain(line));
            if (m.find()) {
                return new Level(Integer.parseInt(m.group(1)), XpEstimate.num(m.group(2), m.group(3)));
            }
        }
        return null;
    }

    /** "1.09m/11.03m (9%)", or "(max)" at level 20. */
    static String amount(Level level) {
        String done = level.level() >= Power.MAX_LEVEL ? "max" : (int) (level.have() / TOTAL * 100) + "%";
        return number(level.have()) + "/" + number(TOTAL) + " (" + done + ")";
    }

    private static String number(double v) {
        if (v < 999.5) {
            return String.valueOf(Math.round(v));
        }
        boolean millions = v >= 999_950;
        String s = BigDecimal.valueOf(v / (millions ? 1e6 : 1e3)).setScale(millions ? 2 : 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        return s + (millions ? "m" : "k");
    }

    /** Adds the total under the server's level line, with a copy of that line's window prefix so the window art goes on around it. */
    public static void addLine(List<Text> lines, Level level) {
        for (int i = 0; i < lines.size(); i++) {
            if (!LINE.matcher(Glyphs.plain(lines.get(i))).find()) {
                continue;
            }
            MutableText line = Text.empty();
            Text prefix = PetSale.prefix(lines.get(i));
            if (prefix != null) {
                line.append(prefix);
            }
            line.append(Foe.text("total xp: ").setStyle(Style.EMPTY.withColor(PetSale.LABEL)));
            line.append(Text.literal(amount(level)).setStyle(Style.EMPTY.withColor(PetSale.VALUE)));
            lines.add(i + 1, line);
            return;
        }
    }
}
