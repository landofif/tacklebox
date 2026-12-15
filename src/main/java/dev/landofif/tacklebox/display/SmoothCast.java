package dev.landofif.tacklebox.display;

import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.FishingBobberEntity;

/**
 * Smooth cast (from fishutils): server updates for your own bobber are ignored while it flies (EntityInterpolationMixin), so
 * it does not jerk back on a slow connection; they apply again once it lands. Other entities are never touched.
 */
public final class SmoothCast {
    private static int trackedId = -1;
    private static boolean landed;

    private SmoothCast() {}

    public static boolean suppress(Entity entity) {
        if (entity == null || !(entity instanceof FishingBobberEntity) || !TackleboxSettings.get().smoothCast) {
            return false;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        FishingBobberEntity bobber = player == null ? null : player.fishHook;
        if (bobber == null || entity != bobber) {
            return false;
        }
        if (bobber.getId() != trackedId) {
            trackedId = bobber.getId();
            landed = false;
        }
        if (landed) {
            return false;
        }
        if (bobber.isTouchingWater() || bobber.isOnGround()) {
            landed = true; // latched, so a one-tick water flicker cant switch it back on
            return false;
        }
        return true;
    }
}
