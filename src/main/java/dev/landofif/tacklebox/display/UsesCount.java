package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import org.jspecify.annotations.Nullable;

/**
 * Uses left on a lure or bait, drawn where a stack count goes (setting lureUses). The item's custom_data has
 * {@code type} "lure" or "bait" and {@code counter}, the uses left of all merged copies (the lore's
 * "Remaining Uses"). {@code totalUses} is one copy's uses, so it is not a maximum.
 */
public final class UsesCount {
    private UsesCount() {}

    /** The count text for a slot, or null to leave the slot as it is. */
    public static @Nullable String of(ItemStack stack) {
        if (stack.isEmpty() || stack.getCount() != 1 || !TackleboxSettings.get().lureUses) {
            return null;
        }
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        return custom == null || custom.isEmpty() ? null : of(custom.copyNbt());
    }

    /** The count text for a lure or bait's custom_data, or null for anything else. */
    public static @Nullable String of(NbtCompound data) {
        String type = data.getString("type").orElse("");
        if (!type.equals("lure") && !type.equals("bait")) {
            return null;
        }
        return data.getInt("counter").map(UsesCount::shorten).orElse(null);
    }

    /** 685, 2.4k, 16k, 1.2m, 2.1b: at most four characters so it fits a slot, rounded down so it never shows more than is left. */
    public static String shorten(int uses) {
        if (uses < 1000) {
            return Integer.toString(Math.max(uses, 0));
        }
        if (uses < 10_000) {
            return tenths(uses / 100) + "k";
        }
        if (uses < 1_000_000) {
            return uses / 1000 + "k";
        }
        if (uses < 10_000_000) {
            return tenths(uses / 100_000) + "m";
        }
        if (uses < 1_000_000_000) {
            return uses / 1_000_000 + "m";
        }
        return tenths(uses / 100_000_000) + "b";
    }

    private static String tenths(int tenths) {
        return tenths % 10 == 0 ? Integer.toString(tenths / 10) : tenths / 10 + "." + tenths % 10;
    }
}
