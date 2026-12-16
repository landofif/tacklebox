package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.util.ServerPackHook;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.network.packet.s2c.common.ResourcePackSendS2CPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keep server pack: notes each pack's url and the server that sent it. Read from this handler because
 * {@code MinecraftClient.getCurrentServerEntry()} is null during the configuration phase, when FishOnMC sends its packs.
 */
@Mixin(ClientCommonNetworkHandler.class)
public abstract class ClientCommonNetworkHandlerPackMixin {
    @Shadow
    @Final
    protected ServerInfo serverInfo;

    @Inject(method = "onResourcePackSend", at = @At("HEAD"))
    private void tacklebox$notePack(ResourcePackSendS2CPacket packet, CallbackInfo ci) {
        ServerPackHook.offered(packet.id(), packet.url(), serverInfo);
    }
}
