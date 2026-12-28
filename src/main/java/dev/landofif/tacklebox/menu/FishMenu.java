package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Which server chests the mods own screens take over (/pv and /presets), and what is read off the items of the
 * others: a place's level, whose profile it is, whether it is the instance list.
 */
public final class FishMenu {
    /**
     * A place's level and progress from its tooltip. {@code xp} is the first number of its {@code (a/b)} count as written, or -1
     * without one: the progress stops at 1, but at level 20 the count runs past its max ({@code (14.42M/2.32M)}) and that number is
     * the xp past it.
     */
    public record Info(int level, float progress, double xp) {}

    /** The instance list ("Instance 4 (14/75)"), which shares the crew menu's title. */
    private static final Pattern INSTANCE = Pattern.compile("instance \\d+\\b.*");
    private static final Pattern LEVEL = Pattern.compile("(?:level|lvl)\\D{0,8}(\\d+)");
    private static final Pattern PERCENT = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*%");
    private static final Pattern FRACTION = Pattern.compile("([\\d,.]+)\\s*([km]?)\\s*/\\s*([\\d,.]+)\\s*([km]?)");

    /** Set when the player asked for the chest gui, so the next screen is not swapped. */
    public static boolean bypass;

    private FishMenu() {}

    public static boolean isPresets(Screen screen) {
        return Glyphs.menuName(screen.getTitle()).equals("presets");
    }

    public static boolean wants(Screen screen) {
        if (!(screen instanceof GenericContainerScreen)) {
            return false;
        }
        if (bypass) {
            bypass = false;
            return false;
        }
        TackleboxSettings s = TackleboxSettings.get();
        var server = MinecraftClient.getInstance().getCurrentServerEntry();
        if (s == null || server == null || !server.address.toLowerCase(Locale.ROOT).contains("fishonmc")) {
            return false;
        }
        return Vaults.number(screen) > 0 ? s.vaultMenu : isPresets(screen) && s.presetsMenu;
    }

    /** The instance list, from its plain item names. */
    public static boolean isInstanceList(List<String> plainNames) {
        return plainNames.stream().anyMatch(n -> INSTANCE.matcher(n).matches());
    }

    /** Whose profile item this is, from its plain lore ("profile of meowfih"), or null when it is no profile. */
    public static String profileOwner(List<String> plainLore) {
        for (String line : plainLore) {
            if (line.startsWith("profile of ")) {
                return line.substring(11).trim();
            }
        }
        return null;
    }

    /** A menu with someone else's profile ({@code /stats <player>}): nothing in it is yours to remember. */
    public static boolean othersProfile(List<List<String>> plainLoreOfItems, String ownName) {
        for (List<String> lore : plainLoreOfItems) {
            String owner = profileOwner(lore);
            if (owner != null && !owner.equalsIgnoreCase(ownName)) {
                return true;
            }
        }
        return false;
    }

    /** {@link #othersProfile} for an open menu. */
    public static boolean othersProfile(net.minecraft.client.gui.screen.ingame.HandledScreen<?> screen) {
        var client = MinecraftClient.getInstance();
        if (client.player == null) {
            return false;
        }
        List<List<String>> lore = new java.util.ArrayList<>();
        for (var slot : screen.getScreenHandler().slots) {
            if (!(slot.inventory instanceof net.minecraft.entity.player.PlayerInventory)) {
                lore.add(slot.getStack().getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT).lines().stream().map(Glyphs::plain).toList());
            }
        }
        return othersProfile(lore, client.player.getName().getString());
    }

    /** Level and progress from an items name and lore, trying "level n", "n%" and "a/b". */
    public static Info info(ItemStack stack) {
        StringBuilder text = new StringBuilder(Glyphs.plain(stack.getName()));
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore != null) {
            for (Text line : lore.lines()) {
                text.append('\n').append(Glyphs.plain(line));
            }
        }
        return info(text.toString());
    }

    /** {@link #info(ItemStack)} of an item's name and lore lines, joined by line breaks. */
    public static Info info(String text) {
        String all = text.toLowerCase(Locale.ROOT);
        Matcher level = LEVEL.matcher(all);
        Matcher percent = PERCENT.matcher(all);
        Matcher fraction = FRACTION.matcher(all);
        float progress = -1;
        double xp = -1;
        if (percent.find()) {
            progress = Float.parseFloat(percent.group(1).replace(',', '.')) / 100f;
        } else if (fraction.find()) {
            xp = number(fraction.group(1), fraction.group(2));
            double max = number(fraction.group(3), fraction.group(4));
            progress = max > 0 ? (float) (xp / max) : -1;
        }
        return new Info(level.find() ? Integer.parseInt(level.group(1)) : -1, Math.min(1f, progress), xp);
    }

    private static double number(String digits, String suffix) {
        double n = Double.parseDouble(digits.replace(",", ""));
        return suffix.equals("k") ? n * 1_000 : suffix.equals("m") ? n * 1_000_000 : n;
    }
}
