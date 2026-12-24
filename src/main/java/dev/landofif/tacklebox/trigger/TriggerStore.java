package dev.landofif.tacklebox.trigger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import dev.landofif.tacklebox.Tacklebox;
import dev.landofif.tacklebox.TackleboxSettings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Loads and saves the alerts you made yourself at {@code config/tacklebox/triggers.json}; the built-in ones are {@link Alerts}. */
public final class TriggerStore {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String SHARE_PREFIX = "tacklebox-trigger:";
    /** Codes made before the rename (the mod was called dofisaddons) start with this; still accepted on import. */
    private static final String OLD_SHARE_PREFIX = "dofi-trigger:";

    private static final List<Trigger> TRIGGERS = new ArrayList<>();

    private TriggerStore() {}

    public static List<Trigger> all() {
        return TRIGGERS;
    }

    private static Path file() {
        return TackleboxSettings.dir().resolve("triggers.json");
    }

    public static void load() {
        TRIGGERS.clear();
        Path path = file();
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            List<Trigger> loaded = GSON.fromJson(json, new TypeToken<List<Trigger>>() {}.getType());
            if (loaded != null) {
                for (Trigger t : loaded) {
                    if (t != null) {
                        t.sanitize();
                        TRIGGERS.add(t);
                    }
                }
            }
        } catch (IOException | JsonParseException e) {
            Tacklebox.LOGGER.error("Could not read {}; keeping a backup and starting fresh", path, e);
            try {
                Files.copy(path, path.resolveSibling("triggers.broken.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // nothing more we can do
            }
        }
        TriggerEngine.invalidate();
    }

    public static void save() {
        write("triggers.json", GSON.toJson(TRIGGERS));
        TriggerEngine.invalidate();
    }

    /** Writes a file of the config folder in one go, so a crash never leaves half of it. */
    static void write(String name, String json) {
        Path path = TackleboxSettings.dir().resolve(name);
        try {
            Files.createDirectories(path.getParent());
            Path tmp = path.resolveSibling(name + ".tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Tacklebox.LOGGER.error("Could not save {}", path, e);
        }
    }

    /** Keeps a copy of triggers.json as {@code name}. */
    public static void backup(String name) {
        Path path = file();
        if (Files.isRegularFile(path)) {
            try {
                Files.copy(path, path.resolveSibling(name), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                Tacklebox.LOGGER.error("Could not back up {}", path, e);
            }
        }
    }

    public static void put(Trigger trigger) {
        for (int i = 0; i < TRIGGERS.size(); i++) {
            if (TRIGGERS.get(i).id.equals(trigger.id)) {
                TRIGGERS.set(i, trigger);
                save();
                return;
            }
        }
        TRIGGERS.add(trigger);
        save();
    }

    public static void remove(Trigger trigger) {
        TRIGGERS.removeIf(t -> t.id.equals(trigger.id));
        save();
    }

    /** A short code to paste in Discord; {@link #importCode} turns it back into a trigger. */
    public static String exportCode(Trigger trigger) {
        String json = new Gson().toJson(trigger);
        return SHARE_PREFIX + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /** Reads a code from {@link #exportCode} (surrounding text is ignored) under a new id, so importing twice doesn't overwrite. Null if invalid. */
    public static Trigger importCode(String text) {
        Trigger t = readCode(text);
        return t == null ? null : t.copy();
    }

    /** {@link #importCode} with the id it was shared under, which says when it is a built-in alert. */
    public static Trigger readCode(String text) {
        if (text == null) {
            return null;
        }
        String prefix = SHARE_PREFIX;
        int start = text.indexOf(prefix);
        if (start < 0) {
            prefix = OLD_SHARE_PREFIX;
            start = text.indexOf(prefix);
        }
        if (start < 0) {
            return null;
        }
        int i = start + prefix.length();
        int end = i;
        while (end < text.length() && "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/=".indexOf(text.charAt(end)) >= 0) {
            end++;
        }
        try {
            String json = new String(Base64.getDecoder().decode(text.substring(i, end)), StandardCharsets.UTF_8);
            Trigger t = GSON.fromJson(json, Trigger.class);
            if (t == null) {
                return null;
            }
            t.sanitize();
            return t;
        } catch (IllegalArgumentException | JsonParseException e) {
            return null;
        }
    }
}
