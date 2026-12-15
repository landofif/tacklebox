package dev.landofif.tacklebox.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a chest or inventory panel sits on the screen, for things drawn next to it. */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x")
    int tacklebox$x();

    @Accessor("y")
    int tacklebox$y();

    @Accessor("backgroundWidth")
    int tacklebox$width();

    @Accessor("backgroundHeight")
    int tacklebox$height();
}
