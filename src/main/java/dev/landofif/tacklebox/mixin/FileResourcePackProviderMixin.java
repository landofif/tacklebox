package dev.landofif.tacklebox.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.landofif.tacklebox.util.ServerPackHook;
import net.minecraft.resource.FileResourcePackProvider;
import net.minecraft.resource.ResourcePackInfo;
import net.minecraft.resource.ResourcePackPosition;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.resource.ResourceType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep server pack: the kept copies are always on (but movable) while the setting is on, and left out when it is off. */
@Mixin(FileResourcePackProvider.class)
public abstract class FileResourcePackProviderMixin {
    @WrapOperation(method = "method_45272", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/resource/ResourcePackProfile;create(Lnet/minecraft/resource/ResourcePackInfo;Lnet/minecraft/resource/ResourcePackProfile$PackFactory;Lnet/minecraft/resource/ResourceType;Lnet/minecraft/resource/ResourcePackPosition;)Lnet/minecraft/resource/ResourcePackProfile;"))
    private ResourcePackProfile tacklebox$keptCopy(ResourcePackInfo info, ResourcePackProfile.PackFactory factory, ResourceType type,
                                                  ResourcePackPosition position, Operation<ResourcePackProfile> original) {
        ResourcePackPosition p = ServerPackHook.position(type, info.id(), position);
        return p == null ? null : original.call(info, factory, type, p);
    }
}
