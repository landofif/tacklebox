package dev.landofif.tacklebox.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.landofif.tacklebox.display.BiteSound;
import dev.landofif.tacklebox.display.CatchSound;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.PlaySoundFromEntityS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops the server's catch sound when mute catch sound is on, and scales its bite sound. */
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

    @WrapOperation(method = "onPlaySound", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/world/ClientWorld;playSound(Lnet/minecraft/entity/Entity;DDDLnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/sound/SoundCategory;FFJ)V"))
    private void tacklebox$biteSound(ClientWorld world, Entity source, double x, double y, double z, RegistryEntry<SoundEvent> sound,
                                     SoundCategory category, float volume, float pitch, long seed, Operation<Void> original) {
        BiteSound.onSound(sound, category, volume, pitch, v -> original.call(world, source, x, y, z, sound, category, v, pitch, seed));
    }

    @WrapOperation(method = "onPlaySoundFromEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/world/ClientWorld;playSoundFromEntity(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/Entity;Lnet/minecraft/registry/entry/RegistryEntry;Lnet/minecraft/sound/SoundCategory;FFJ)V"))
    private void tacklebox$biteEntitySound(ClientWorld world, Entity source, Entity entity, RegistryEntry<SoundEvent> sound,
                                           SoundCategory category, float volume, float pitch, long seed, Operation<Void> original) {
        BiteSound.onSound(sound, category, volume, pitch, v -> original.call(world, source, entity, sound, category, v, pitch, seed));
    }
}
