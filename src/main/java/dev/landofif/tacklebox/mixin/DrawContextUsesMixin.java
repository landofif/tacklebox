package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.display.UsesCount;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Lures and bait show their uses left as the stack count, in every slot, the hotbar and the vault overview (display/UsesCount). */
@Mixin(DrawContext.class)
abstract class DrawContextUsesMixin {
    @ModifyVariable(method = "drawStackOverlay(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V",
            at = @At("HEAD"), argsOnly = true)
    private @Nullable String tacklebox$uses(@Nullable String countText, @Local(argsOnly = true) ItemStack stack) {
        if (countText != null) { // a drag or another mod already set one
            return countText;
        }
        String uses = UsesCount.of(stack);
        return uses != null ? uses : countText;
    }
}
