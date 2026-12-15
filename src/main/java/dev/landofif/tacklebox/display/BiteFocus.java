package dev.landofif.tacklebox.display;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.landofif.tacklebox.Tacklebox;
import dev.landofif.tacklebox.TackleboxSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Asks the Umbriel compositor to focus the game window when the server's BITE! title arrives, so the player can
 * switch back in time. The window is found by this process's pid in {@code umbriel windows --json}, so no other
 * window with "Minecraft" in its title can be picked. Only focuses; every fishing input stays with the player.
 */
public final class BiteFocus {
    static final long COOLDOWN_MS = 2000;
    static final List<String> LIST = List.of("umbriel", "windows", "--json");

    private static long lastFocus;
    private static boolean warned;

    private BiteFocus() {
    }

    /** True when a bite at {@code now} should focus the window, given the last focus time. */
    static boolean due(long now, long last) {
        return last == 0 || now - last >= COOLDOWN_MS;
    }

    /** A window that already has focus is left alone, so the cursor is never moved mid-click. */
    static boolean wanted(boolean windowFocused, long now, long last) {
        return !windowFocused && due(now, last);
    }

    static List<String> focus(String id) {
        return List.of("umbriel", "msg", "window-focus", id);
    }

    /** The id of the window owned by {@code pid} in umbriel's window list, or null. Takes a bare array or an object holding one. */
    static String windowId(String json, long pid) {
        JsonElement root;
        try {
            root = JsonParser.parseString(json);
        } catch (RuntimeException e) {
            return null;
        }
        JsonArray windows = null;
        if (root.isJsonArray()) {
            windows = root.getAsJsonArray();
        } else if (root.isJsonObject()) {
            for (var e : root.getAsJsonObject().entrySet()) {
                if (e.getValue().isJsonArray()) {
                    windows = e.getValue().getAsJsonArray();
                    break;
                }
            }
        }
        if (windows == null) {
            return null;
        }
        for (JsonElement w : windows) {
            if (!w.isJsonObject()) {
                continue;
            }
            JsonObject o = w.getAsJsonObject();
            try {
                if (o.has("pid") && o.has("id") && o.get("pid").getAsLong() == pid) {
                    return o.get("id").getAsString();
                }
            } catch (RuntimeException ignored) {
            }
        }
        return null;
    }

    public static void onTitle(Text title) {
        if (title == null || !TackleboxSettings.get().biteFocus || !"BITE!".equals(title.getString())) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!wanted(MinecraftClient.getInstance().isWindowFocused(), now, lastFocus)) {
            return;
        }
        lastFocus = now;
        Thread t = new Thread(BiteFocus::run, "tacklebox bite focus");
        t.setDaemon(true);
        t.start();
    }

    private static void run() {
        try {
            Process list = new ProcessBuilder(LIST).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String json = new String(list.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            list.waitFor(2, TimeUnit.SECONDS);
            String id = windowId(json, ProcessHandle.current().pid());
            if (id == null) {
                warnOnce("no umbriel window has this game's pid", null);
                return;
            }
            new ProcessBuilder(focus(id)).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException e) {
            warnOnce("could not run umbriel", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void warnOnce(String what, Exception e) {
        if (!warned) {
            warned = true;
            Tacklebox.LOGGER.warn("bite focus: {} (said once per session)", what, e);
        }
    }
}
