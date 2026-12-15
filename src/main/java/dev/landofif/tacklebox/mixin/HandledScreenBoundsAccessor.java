package dev.landofif.tacklebox.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a container screen's panel is, for the command buttons around the inventory (screen/InvButtonOverlay). */
@Mixin(HandledScreen.class)
public interface HandledScreenBoundsAccessor {
    @Accessor("x")
    int tacklebox$x();

    @Accessor("y")
    int tacklebox$y();

    @Accessor("backgroundWidth")
    int tacklebox$width();

    @Accessor("backgroundHeight")
    int tacklebox$height();
}
