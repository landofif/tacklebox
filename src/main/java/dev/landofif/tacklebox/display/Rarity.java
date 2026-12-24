package dev.landofif.tacklebox.display;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** An items rarity colour from its own custom_data {@code rarity} (fishing rods excepted, like foecollab). -1 if the server
 * gave it no rarity, which is every filler, button and arrow of a menu. Read by tacklebox itself. */
public final class Rarity {
    private Rarity() {}

    /** A see-through circle in the items rarity colour, 16x16 at x, y, if the item has a rarity (the vault overview, screen/VaultScreen). */
    public static void circle(DrawContext ctx, int x, int y, ItemStack stack) {
        int rgb = color(stack);
        if (rgb < 0) {
            return;
        }
        for (int row = 0; row < 16; row++) {
            double dy = row + 0.5 - 8;
            int half = (int) Math.round(Math.sqrt(64 - dy * dy));
            ctx.fill(x + 8 - half, y + row, x + 8 + half, y + row + 1, 0x66000000 | rgb);
        }
    }

    public static int color(ItemStack stack) {
        if (stack.isEmpty() || stack.isOf(Items.FISHING_ROD)) {
            return -1;
        }
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        return data == null ? -1 : color(data.copyNbt().getString("rarity").orElse(""));
    }

    /** RGB of a rarity id from custom_data (research section 2), -1 for none or one we do not know. */
    public static int color(String rarity) {
        return switch (rarity) {
            case "common", "rare", "epic", "legendary", "mythical" -> dev.landofif.tacklebox.hud.BaitInfo.rarityColor(rarity);
            case "special" -> 0xDD7ACF;
            default -> -1;
        };
    }
}
