package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.util.ServerPackHook;
import net.minecraft.client.resource.server.ReloadScheduler;
import net.minecraft.client.resource.server.ServerResourcePackLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Keep server pack: notes each pack's url, and skips the reload when the kept copies already hold the same packs. */
@Mixin(ServerResourcePackLoader.class)
public abstract class ServerResourcePackLoaderMixin {
    @Inject(method = "addResourcePack(Ljava/util/UUID;Ljava/net/URL;Ljava/lang/String;)V", at = @At("HEAD"))
    private void tacklebox$noteUrl(UUID id, URL url, String hash, CallbackInfo ci) {
        ServerPackHook.offered(id, url);
    }

    @Inject(method = "reload", at = @At("HEAD"), cancellable = true)
    private void tacklebox$skipReload(ReloadScheduler.ReloadContext context, CallbackInfo ci) {
        List<ReloadScheduler.PackInfo> packs = context.getPacks();
        List<UUID> ids = packs.stream().map(ReloadScheduler.PackInfo::id).toList();
        List<Path> files = packs.stream().map(ReloadScheduler.PackInfo::path).toList();
        if (ServerPackHook.reload(ids, files)) {
            ci.cancel();
            context.onSuccess(); // tells the server the packs loaded; they are, from the kept copies
        }
    }
}
