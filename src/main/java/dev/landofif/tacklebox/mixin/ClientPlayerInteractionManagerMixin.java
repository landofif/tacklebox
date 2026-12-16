package dev.landofif.tacklebox.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.landofif.tacklebox.menu.QuestSquares;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A clicked flat quest button skips the client's guess of the click, so the square never jumps onto the cursor while
 * the server answers. The click packet is still sent as usual. WrapOperation, not Redirect: foecollab redirects this call.
 */
@Mixin(ClientPlayerInteractionManager.class)
abstract class ClientPlayerInteractionManagerMixin {
    @WrapOperation(method = "clickSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/screen/ScreenHandler;onSlotClick(IILnet/minecraft/screen/slot/SlotActionType;Lnet/minecraft/entity/player/PlayerEntity;)V"))
    private void tacklebox$noQuestSquarePickup(ScreenHandler handler, int slotId, int button, SlotActionType action, PlayerEntity player,
                                               Operation<Void> original) {
        if (!QuestSquares.flatClick(handler, slotId)) {
            original.call(handler, slotId, button, action, player);
        }
    }
}
