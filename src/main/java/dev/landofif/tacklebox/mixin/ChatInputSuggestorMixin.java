package dev.landofif.tacklebox.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.brigadier.CommandDispatcher;
import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.input.AliasCompletion;
import net.minecraft.client.gui.screen.ChatInputSuggestor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Command aliases tab-complete like real commands. */
@Mixin(ChatInputSuggestor.class)
abstract class ChatInputSuggestorMixin {
    @ModifyExpressionValue(method = "refresh", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayNetworkHandler;getCommandDispatcher()Lcom/mojang/brigadier/CommandDispatcher;"))
    private CommandDispatcher<?> tacklebox$aliases(CommandDispatcher<?> commands) {
        TackleboxSettings s = TackleboxSettings.get();
        return s == null ? commands : AliasCompletion.with(commands, s.aliases);
    }
}
