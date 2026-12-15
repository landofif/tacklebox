package dev.landofif.tacklebox.mixin;

import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import dev.landofif.tacklebox.util.ServerPackHook;
import net.minecraft.util.NetworkUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.Proxy;
import java.net.URL;
import java.nio.file.Path;
import java.util.Map;

/** Keep server pack: FishOnMC sends its pack without a hash, so the game downloads it on every join unless it is unchanged. */
@Mixin(NetworkUtils.class)
public abstract class NetworkUtilsMixin {
    @Inject(method = "download", at = @At("HEAD"), cancellable = true)
    private static void tacklebox$unchanged(Path path, URL url, Map<String, String> headers, HashFunction hashFunction, HashCode hashCode,
                                            int maxBytes, Proxy proxy, NetworkUtils.DownloadListener listener, CallbackInfoReturnable<Path> cir) {
        if (hashCode != null) {
            return; // the game checks its own cache for these
        }
        Path file = ServerPackHook.unchanged(path, url, headers, proxy);
        if (file != null) {
            listener.onStart();
            listener.onFinish(true);
            cir.setReturnValue(file);
        }
    }
}
