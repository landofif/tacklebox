package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.display.CatchSound;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.PlaySoundFromEntityS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops the server's catch sound when mute catch sound is on. */
@Mixin(ClientPlayNetworkHandler.class)
abstract class ClientPlayNetworkHandlerSoundMixin {
    @Inject(method = "onPlaySound", at = @At("HEAD"), cancellable = true)
    private void tacklebox$sound(PlaySoundS2CPacket packet, CallbackInfo ci) {
        if (CatchSound.mute(packet.getSound())) {
            ci.cancel();
        }
    }

    @Inject(method = "onPlaySoundFromEntity", at = @At("HEAD"), cancellable = true)
    private void tacklebox$entitySound(PlaySoundFromEntityS2CPacket packet, CallbackInfo ci) {
        if (CatchSound.mute(packet.getSound())) {
            ci.cancel();
        }
    }
}
