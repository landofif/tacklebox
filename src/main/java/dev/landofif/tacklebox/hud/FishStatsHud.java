package dev.landofif.tacklebox.hud;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.landofif.tacklebox.TackleboxSettings;
import dev.landofif.tacklebox.trigger.TriggerEngine;
import dev.landofif.tacklebox.ui.Foe;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * The fish stats hud ({@link FishStats} counts): catches from {@code CatchWatch}, drops from the chat, and the one time import of
 * FOECollab's saved stats on the first join that finds them.
 */
public final class FishStatsHud {
    /** The import was looked for this session already. */
    private static boolean looked;

    private FishStatsHud() {}

    public static void onCatch(String rarity, String size, String variant, long now) {
        FishStats.onCatch(TackleboxSettings.get().fishStats, rarity, size, variant, now);
        TackleboxSettings.save();
    }

    /** A drop line of yours ({@code s} normalized); true when counted (to be saved). */
    public static boolean onChat(String s) {
        return FishStats.onChat(TackleboxSettings.get().fishStats, s);
    }

    /** Once a session on FishOnMC, until it worked: FOECollab's file for your uuid, if it is there. */
    public static void tick(MinecraftClient client) {
        if (looked || client.player == null || !TriggerEngine.isOnFishOnMc()) {
            return;
        }
        looked = true;
        TackleboxSettings s = TackleboxSettings.get();
        boolean timeBefore = s.fishStatsTimeImported;
        long n = importFrom(s, FabricLoader.getInstance().getConfigDir(), client.player.getUuid());
        if (s.fishStatsTimeImported != timeBefore) {
            TackleboxSettings.save();
        }
        if (n > 0) {
            client.player.sendMessage(Foe.text("tacklebox » ").withColor(Foe.TITLE & 0xFFFFFF)
                    .append(Foe.text("fish stats imported from foecollab: " + FishStats.number(n) + " fish").withColor(Foe.DIM & 0xFFFFFF)), false);
        }
    }

    /**
     * Adds FOECollab's stats for {@code uuid} ({@code <config>/foe/stats/<uuid>.json}) to tacklebox's, once ever
     * ({@code fishStatsImported}). Stats imported before the time came over ({@code fishStatsTimeImported}, 2026-12-16) get only
     * the time and its catches. Returns the fish imported, 0 when there was nothing to import. The caller saves.
     */
    public static long importFrom(TackleboxSettings s, Path configDir, UUID uuid) {
        if (s.fishStatsImported && s.fishStatsTimeImported) {
            return 0;
        }
        Path file = configDir.resolve("foe").resolve("stats").resolve(uuid + ".json");
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        FishStats.Data d;
        try (Reader r = Files.newBufferedReader(file)) {
            JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
            d = FishStats.fromFoeCollab(o);
        } catch (IOException | RuntimeException e) {
            return 0;
        }
        if (d == null) {
            return 0;
        }
        if (s.fishStatsImported) {
            s.fishStats.activeMillis += d.activeMillis;
            s.fishStats.timedFish += d.timedFish;
            s.fishStatsTimeImported = true;
            return 0;
        }
        s.fishStats.add(d);
        s.fishStatsImported = true;
        s.fishStatsTimeImported = true;
        return d.fish;
    }

    /** {@code /tacklebox stats reset}: every count and the clock back to 0. FOECollab's stats are not imported again. */
    public static int reset() {
        TackleboxSettings s = TackleboxSettings.get();
        s.fishStats = new FishStats.Data();
        TackleboxSettings.save();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(Foe.text("tacklebox » ").withColor(Foe.TITLE & 0xFFFFFF)
                    .append(Foe.text("fish stats reset").withColor(Foe.DIM & 0xFFFFFF)), false);
        }
        return 1;
    }

    public static void renderHud(DrawContext ctx) {
        if (TackleboxSettings.get().fishStatsHud.on && TriggerEngine.isOnFishOnMc()) {
            draw(ctx);
        }
    }

    /** Draws the hud at its saved spot and returns {x, y, w, h}. */
    public static int[] draw(DrawContext ctx) {
        TackleboxSettings s = TackleboxSettings.get();
        return TextHud.draw(ctx, s.fishStatsHud, "fish stats", FishStats.rows(s.fishStats, s.fishStatsRows, System.currentTimeMillis()));
    }
}
