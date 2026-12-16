package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.display.UsesCount;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lures and bait show their uses left like a stack count, a pixel shorter: every slot, the hotbar, the vault overview (display/UsesCount). */
@Mixin(DrawContext.class)
abstract class DrawContextUsesMixin {
    @Inject(method = "drawStackOverlay(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void tacklebox$uses(TextRenderer textRenderer, ItemStack stack, int x, int y, @Nullable String countText, CallbackInfo ci) {
        if (countText != null) { // a drag count is showing
            return;
        }
        String uses = UsesCount.of(stack);
        if (uses != null) {
            UsesCount.draw((DrawContext) (Object) this, textRenderer, uses, x, y);
        }
    }
}
