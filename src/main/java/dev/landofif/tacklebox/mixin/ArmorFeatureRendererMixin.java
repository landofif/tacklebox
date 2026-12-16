package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.display.ArmorHiding;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Hide armor" skips players' chestplate, leggings and boots; the helmet still draws. */
@Mixin(ArmorFeatureRenderer.class)
abstract class ArmorFeatureRendererMixin {
    @Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
    private void tacklebox$hideArmor(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack,
                                     EquipmentSlot slot, int light, BipedEntityRenderState state, CallbackInfo ci) {
        if (ArmorHiding.hides(TackleboxSettings.get().hideArmor, state instanceof PlayerEntityRenderState, slot)) {
            ci.cancel();
        }
    }
}
