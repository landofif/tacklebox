package dev.landofif.tacklebox.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Keeps FishOnMC's server resource packs as {@code resourcepacks/tacklebox_<name>.zip}, so they load at game start,
 * and remembers what is needed to skip the download and the resource reload on the next join.
 * No Minecraft classes here; {@link ServerPackHook} connects it to the game.
 */
public class ServerPackCache {
    public static final String PREFIX = "tacklebox_";
    private static final Pattern SHA1 = Pattern.compile("^[0-9a-f]{40}$");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** What the pack server answered last time, and the copy that came from it. Keyed by pack url. */
    public static class Entry {
        public String name;
        public String sha1;
        public String etag;
        public String lastModified;
        public long length = -1;
    }

    /** Validators from a HEAD request to the pack url. */
    public record Validators(String etag, String lastModified, long length) {
        boolean usable() {
            return notBlank(etag) || notBlank(lastModified);
        }

        boolean sameAs(Entry e) {
            if (notBlank(etag)) {
                return etag.equals(e.etag) && length == e.length;
            }
            return notBlank(lastModified) && lastModified.equals(e.lastModified) && length == e.length;
        }
    }

    /** A pack the server sent: its url and the file the game downloaded (named by its sha1). */
    public record Pack(String url, Path file) {
    }

    private final Path packsDir;
    private final Path stateFile;
    private Map<String, Entry> entries = new HashMap<>();
    /** sha1 of each copy as it was when the game started, so as it is loaded now. */
    private final Map<String, String> loaded = new HashMap<>();
    /** Validators seen for a url whose download is still running. */
    private final Map<String, Validators> seen = new HashMap<>();
    /** Pack url by the id the server gave it. */
    private final Map<UUID, String> offers = new ConcurrentHashMap<>();
    /** Address of the server that sent the last pack. */
    private volatile String server;

    public ServerPackCache(Path packsDir, Path stateFile) {
        this.packsDir = packsDir;
        this.stateFile = stateFile;
    }

    /** True for FishOnMC itself, with or without a port. MCC Island and every other server is false. */
    public static boolean isFishOnMc(String address) {
        if (address == null) {
            return false;
        }
        String host = address.trim().toLowerCase(Locale.ROOT);
        int colon = host.lastIndexOf(':');
        if (colon >= 0) {
            host = host.substring(0, colon);
        }
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        return host.equals("fishonmc.net") || host.endsWith(".fishonmc.net");
    }

    /** True when we are on FishOnMC and the pack comes from FishOnMC's own pack host. */
    public static boolean isFishOnMcPack(String serverAddress, String url) {
        if (!isFishOnMc(serverAddress) || url == null) {
            return false;
        }
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            return uri.getHost() != null && isFishOnMc(uri.getHost())
                    && ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** True for the id the game gives a kept copy in the resource packs folder, such as {@code file/tacklebox_FishOnMC-Pack-1.21.11.zip}. */
    public static boolean isKeptCopy(String packId) {
        if (packId == null || !packId.startsWith("file/")) {
            return false;
        }
        String name = packId.substring("file/".length());
        return name.startsWith(PREFIX) && name.toLowerCase(Locale.ROOT).endsWith(".zip") && name.indexOf('/') < 0;
    }

    /** {@code https://pack.fishonmc.net/FishOnMC-Pack-1.21.11.zip} becomes {@code tacklebox_FishOnMC-Pack-1.21.11.zip}. */
    public static String fileName(String url) {
        String path;
        try {
            path = URI.create(url).getPath();
        } catch (IllegalArgumentException e) {
            path = null;
        }
        String last = path == null ? "" : path.substring(path.lastIndexOf('/') + 1);
        String clean = last.replaceAll("[^A-Za-z0-9._-]", "_");
        if (clean.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            clean = clean.substring(0, clean.length() - 4);
        }
        clean = clean.replaceAll("^\\.+", "");
        if (clean.isEmpty()) {
            clean = "pack";
        }
        return PREFIX + clean + ".zip";
    }

    /** The game names downloaded packs by their sha1; anything else gets hashed. */
    public static String sha1Of(Path file) throws IOException {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (SHA1.matcher(name).matches()) {
            return name;
        }
        return hash(file);
    }

    public static String hash(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) {
                md.update(buf, 0, n);
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /** At game start, before packs are scanned: put copies that could not replace a loaded file last time in place. */
    public synchronized void startup() {
        entries = read();
        loaded.clear();
        for (Entry e : entries.values()) {
            if (e.name == null) {
                continue;
            }
            Path copy = packsDir.resolve(e.name);
            Path pending = packsDir.resolve(e.name + ".pending");
            if (Files.isRegularFile(pending)) {
                try {
                    move(pending, copy);
                } catch (IOException ex) {
                    e.sha1 = null; // the old copy stays, its hash is unknown
                }
            }
            if (e.sha1 != null && Files.isRegularFile(copy)) {
                loaded.put(e.name, e.sha1);
            }
        }
    }

    /**
     * The server sent a pack. The address must come from the connection that got the packet: the game's current
     * server entry is null until the join reaches the play phase, and FishOnMC sends its packs before that.
     */
    public void offered(UUID id, String url, String serverAddress) {
        offers.put(id, url);
        server = serverAddress;
    }

    public String url(UUID id) {
        return offers.get(id);
    }

    public String server() {
        return server;
    }

    /** Remember what the pack server answered just before the game downloads the pack. */
    public synchronized void saw(String url, Validators v) {
        seen.put(url, v);
    }

    /**
     * The file the game downloaded last time, when the pack server says nothing changed and that file is still in
     * {@code downloadsDir}. Null means download it.
     */
    public synchronized Path unchanged(String url, Path downloadsDir, Validators now) {
        Entry e = entries.get(url);
        if (e == null || e.sha1 == null || now == null || !now.usable() || !now.sameAs(e)) {
            return null;
        }
        Path file = downloadsDir.resolve(e.sha1);
        return Files.isRegularFile(file) ? file : null;
    }

    /**
     * Copy a downloaded pack into the resource packs folder unless the copy already has that hash.
     * Returns true when the copy did not exist before, so the caller turns it on once.
     */
    public synchronized boolean store(String url, Path downloaded) throws IOException {
        String sha1 = sha1Of(downloaded);
        String name = fileName(url);
        Entry e = entries.computeIfAbsent(url, u -> new Entry());
        Validators v = seen.remove(url);
        if (v != null) {
            e.etag = v.etag();
            e.lastModified = v.lastModified();
            e.length = v.length();
        }
        Path copy = packsDir.resolve(name);
        boolean created = !Files.exists(copy);
        if (sha1.equals(e.sha1) && name.equals(e.name) && !created) {
            write();
            return false;
        }
        Files.createDirectories(packsDir);
        Path tmp = packsDir.resolve(name + ".tmp");
        Files.copy(downloaded, tmp, StandardCopyOption.REPLACE_EXISTING);
        try {
            move(tmp, copy);
        } catch (IOException ex) {
            // Windows will not replace a zip the game has open: swap it in at the next start
            move(tmp, packsDir.resolve(name + ".pending"));
        }
        e.name = name;
        e.sha1 = sha1;
        write();
        return created;
    }

    /**
     * The reload can be skipped when every pack is FishOnMC's, its copy is turned on, and the copy loaded at game
     * start has the same hash as the pack the server just sent.
     */
    public synchronized boolean canSkipReload(String serverAddress, List<Pack> packs, Predicate<String> enabled) {
        if (packs.isEmpty()) {
            return false;
        }
        for (Pack p : packs) {
            if (!isFishOnMcPack(serverAddress, p.url()) || p.file() == null) {
                return false;
            }
            String name = fileName(p.url());
            String sha1;
            try {
                sha1 = sha1Of(p.file());
            } catch (IOException e) {
                return false;
            }
            if (!sha1.equals(loaded.get(name)) || !enabled.test(name)) {
                return false;
            }
        }
        return true;
    }

    private static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Map<String, Entry> read() {
        if (!Files.isRegularFile(stateFile)) {
            return new HashMap<>();
        }
        try {
            Map<String, Entry> m = GSON.fromJson(Files.readString(stateFile, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, Entry>>() { }.getType());
            return m == null ? new HashMap<>() : new HashMap<>(m);
        } catch (IOException | JsonParseException e) {
            return new HashMap<>();
        }
    }

    private void write() throws IOException {
        Files.createDirectories(stateFile.getParent());
        Path tmp = stateFile.resolveSibling(stateFile.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(entries), StandardCharsets.UTF_8);
        move(tmp, stateFile);
    }

    /** For tests. */
    synchronized Entry entry(String url) {
        return entries.get(url);
    }

    /** For tests: the hash the game loaded at start for this copy. */
    public synchronized String loadedHash(String name) {
        return Objects.requireNonNullElse(loaded.get(name), "");
    }
}
