package dev.landofif.tacklebox.display;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds every placed chummer among the loaded text displays, for the active boosts hud (hud/BoostsHud). Every chummer the
 * client tracks is listed, not only the one you stand in; display entities are tracked far beyond render distance.
 */
public final class Chummers {
    private static final int SCAN_TICKS = 10;

    /** A chummer read off its hologram, for the active hud: {@code endMs} is wall clock time, 0 when the hologram has no time line. */
    public record Detected(String owner, int bite, long endMs) {}

    private static List<Detected> detected = List.of();
    private static int countdown;

    private Chummers() {}

    /** Every chummer the last scan found. */
    public static List<Detected> detected() {
        return detected;
    }

    /** Looks through the loaded entities every {@link #SCAN_TICKS} ticks. */
    public static void tick(MinecraftClient client) {
        if (client.world == null) {
            detected = List.of();
            countdown = 0; // scan at once when a world loads
            return;
        }
        if (--countdown > 0) {
            return;
        }
        countdown = SCAN_TICKS;
        List<Detected> seen = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof DisplayEntity.TextDisplayEntity text && !text.isRemoved()) {
                ChummerText.Chummer chummer = ChummerText.parse(text.getText().getString()).orElse(null);
                if (chummer != null) {
                    seen.add(new Detected(chummer.owner(), chummer.bite(), chummer.seconds() < 0 ? 0 : now + chummer.seconds() * 1000L));
                }
            }
        }
        detected = seen;
    }

    public static void reset() {
        detected = List.of();
        countdown = 0;
    }
}
