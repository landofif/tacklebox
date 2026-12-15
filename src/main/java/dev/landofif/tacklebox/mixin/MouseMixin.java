package dev.landofif.tacklebox.mixin;

import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.chat.ChatPeek;
import dev.landofif.tacklebox.input.HotbarWheel;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The wheel scrolls vanilla chat while the peek key is held (chat/ChatPeek), and leaves the hotbar alone when
 * {@code hotbarWheel} is off (input/HotbarWheel). Both cancel before the hotbar part: foecollab redirects
 * setSelectedSlot in there, so that call is left alone.
 */
@Mixin(Mouse.class)
abstract class MouseMixin {
    @Inject(method = "onMouseScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/input/Scroller;update(DD)Lorg/joml/Vector2i;"), cancellable = true)
    private void tacklebox$peekScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (!ChatPeek.active()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        client.inGameHud.getChatHud().scroll(ChatPeek.lines(vertical, client.isShiftPressed()));
        ci.cancel();
    }

    @Inject(method = "onMouseScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/input/Scroller;update(DD)Lorg/joml/Vector2i;"), cancellable = true)
    private void tacklebox$hotbarWheel(long window, double horizontal, double vertical, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && HotbarWheel.blocked(TackleboxSettings.get().hotbarWheel, client.player.isSpectator())) {
            ci.cancel();
        }
    }
}
