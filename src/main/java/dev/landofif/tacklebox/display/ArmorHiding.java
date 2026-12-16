package dev.landofif.tacklebox.display;

import net.minecraft.entity.EquipmentSlot;

/** "Hide armor": players' chestplates, leggings and boots are not drawn; helmets still are (mixin/ArmorFeatureRendererMixin). */
public final class ArmorHiding {
    private ArmorHiding() {}

    public static boolean hides(boolean hideArmor, boolean isPlayer, EquipmentSlot slot) {
        return hideArmor && isPlayer
                && (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET);
    }
}
