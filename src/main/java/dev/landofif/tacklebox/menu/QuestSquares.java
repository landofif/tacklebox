package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.DyeColor;

/**
 * Flat quest buttons: the coloured blocks of /quests (shulkers on the quest list and difficulty page, terracotta and
 * concrete on the tier page) drawn as flat squares of their colour. The fishonmc menu panel draws them this way too.
 */
public final class QuestSquares {
    /** The undyed shulker box has no dye colour; this is its purple texture tone. */
    static final int PLAIN_SHULKER = 0xFF976B97;

    /** Dyed terracotta by dye index (white to black), the colour the block shows on a map. */
    private static final MapColor[] TERRACOTTA = {
            MapColor.TERRACOTTA_WHITE, MapColor.TERRACOTTA_ORANGE, MapColor.TERRACOTTA_MAGENTA, MapColor.TERRACOTTA_LIGHT_BLUE,
            MapColor.TERRACOTTA_YELLOW, MapColor.TERRACOTTA_LIME, MapColor.TERRACOTTA_PINK, MapColor.TERRACOTTA_GRAY,
            MapColor.TERRACOTTA_LIGHT_GRAY, MapColor.TERRACOTTA_CYAN, MapColor.TERRACOTTA_PURPLE, MapColor.TERRACOTTA_BLUE,
            MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_GREEN, MapColor.TERRACOTTA_RED, MapColor.TERRACOTTA_BLACK};

    private QuestSquares() {
    }

    /**
     * The square's colour for an item id path (`lime_concrete`), or 0 when the item is not a shulker box, concrete or
     * terracotta. Terracotta keeps its muted map colour, so blue terracotta and blue concrete stay apart.
     */
    public static int color(String path) {
        if (path.equals("shulker_box")) {
            return PLAIN_SHULKER;
        }
        if (path.equals("terracotta")) {
            return 0xFF000000 | MapColor.ORANGE.color;
        }
        if (path.endsWith("_glazed_terracotta")) {
            DyeColor dye = dye(path, "_glazed_terracotta");
            return dye != null ? 0xFF000000 | dye.getMapColor().color : 0;
        }
        if (path.endsWith("_terracotta")) {
            DyeColor dye = dye(path, "_terracotta");
            return dye != null ? 0xFF000000 | TERRACOTTA[dye.getIndex()].color : 0;
        }
        for (String suffix : new String[]{"_shulker_box", "_concrete"}) {
            if (path.endsWith(suffix)) {
                DyeColor dye = dye(path, suffix);
                return dye != null ? 0xFF000000 | dye.getEntityColor() : 0;
            }
        }
        return 0;
    }

    public static int color(ItemStack stack) {
        return color(Registries.ITEM.getId(stack.getItem()).getPath());
    }

    /** Whether a slot is drawn as a square: setting on, the /quests menu, a slot of the menu (not your inventory), a coloured block. */
    public static boolean flat(boolean on, String menuName, boolean ownInventory, String itemPath) {
        return on && "quests".equals(menuName) && !ownInventory && color(itemPath) != 0;
    }

    public static boolean flat(Screen screen, Slot slot) {
        return screen != null && flat(TackleboxSettings.get().questSquares, Glyphs.menuName(screen.getTitle()),
                slot.inventory instanceof PlayerInventory, Registries.ITEM.getId(slot.getStack().getItem()).getPath());
    }

    /** For a click: the open screen's slot by id (the click outside the menu is -999). */
    public static boolean flatClick(ScreenHandler handler, int slotId) {
        return slotId >= 0 && slotId < handler.slots.size() && flat(MinecraftClient.getInstance().currentScreen, handler.getSlot(slotId));
    }

    private static DyeColor dye(String path, String suffix) {
        return DyeColor.byId(path.substring(0, path.length() - suffix.length()), null);
    }
}
