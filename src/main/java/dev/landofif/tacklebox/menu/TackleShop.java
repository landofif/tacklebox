package dev.landofif.tacklebox.menu;

import dev.landofif.tacklebox.util.Glyphs;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;

/** The tackle shop chest (setting tackleShopMarks): which items you have not bought since the last restock. Display only. */
public final class TackleShop {
    /** See-through green, as strong as the frenzy mark in /travel. */
    public static final int MARK = 0x8855FF55;

    private TackleShop() {}

    public static boolean isShop(Text title) {
        return "tackle shop".equals(Glyphs.menuName(title));
    }

    public static boolean unbought(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        return lore != null && unbought(lore.lines());
    }

    /** For sale (it has a price) and without the server's "item purchased!" line. The close button has no price. */
    static boolean unbought(List<Text> lore) {
        boolean price = false;
        for (Text text : lore) {
            String line = Glyphs.plain(text);
            if (line.equals("item purchased!")) {
                return false;
            }
            price |= line.startsWith("price: ");
        }
        return price;
    }
}
