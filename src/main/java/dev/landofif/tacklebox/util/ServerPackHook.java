package dev.landofif.tacklebox.util;

import dev.landofif.tacklebox.Tacklebox;
import dev.landofif.tacklebox.TackleboxSettings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.util.Util;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keep server pack (setting {@code keepServerPack}): connects {@link ServerPackCache} to the game.
 * mixin/ServerResourcePackLoaderMixin calls {@link #offered} and {@link #reload}, mixin/NetworkUtilsMixin calls {@link #unchanged}.
 */
public final class ServerPackHook {
    private static final ServerPackCache CACHE = new ServerPackCache(
            FabricLoader.getInstance().getGameDir().resolve("resourcepacks"),
            TackleboxSettings.dir().resolve("server-packs.json"));
    private static final Map<UUID, String> URLS = new ConcurrentHashMap<>();
    /** The server's packs were skipped on join, so nothing of theirs is loaded and leaving needs no reload either. */
    private static boolean skipped;

    private ServerPackHook() {
    }

    /** Game start, before the resource packs folder is scanned. */
    public static void startup() {
        CACHE.startup();
    }

    private static String serverAddress() {
        ServerInfo info = MinecraftClient.getInstance().getCurrentServerEntry();
        return info == null ? null : info.address;
    }

    public static void offered(UUID id, URL url) {
        URLS.put(id, url.toString());
    }

    /**
     * Download thread, before the game downloads a pack that came without a hash (FishOnMC sends none, so the game
     * would fetch all of it on every join). Asks the pack server with a HEAD request whether it changed; returns the
     * file from last time when it did not, or null to let the game download it.
     */
    public static Path unchanged(Path downloadsDir, URL url, Map<String, String> headers, Proxy proxy) {
        String u = url.toString();
        if (!TackleboxSettings.get().keepServerPack || !ServerPackCache.isFishOnMcPack(serverAddress(), u)) {
            return null;
        }
        ServerPackCache.Validators v;
        try {
            HttpURLConnection c = (HttpURLConnection) url.openConnection(proxy);
            c.setRequestMethod("HEAD");
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            c.setInstanceFollowRedirects(true);
            headers.forEach(c::setRequestProperty);
            if (c.getResponseCode() != 200) {
                c.disconnect();
                return null;
            }
            v = new ServerPackCache.Validators(c.getHeaderField("ETag"), c.getHeaderField("Last-Modified"), c.getContentLengthLong());
            c.disconnect();
        } catch (IOException | RuntimeException e) {
            Tacklebox.LOGGER.warn("Could not ask {} whether the pack changed; downloading it", u, e);
            return null;
        }
        Path file = CACHE.unchanged(u, downloadsDir, v);
        if (file == null) {
            CACHE.saw(u, v);
        } else {
            Tacklebox.LOGGER.info("{} has not changed, using {}", u, file.getFileName());
        }
        return file;
    }

    /**
     * Render thread, when the game is about to reload resources for the server's packs. Saves copies, and returns
     * true when the reload can be skipped because the same packs are already loaded from the copies.
     */
    public static boolean reload(List<UUID> ids, List<Path> files) {
        if (!TackleboxSettings.get().keepServerPack) {
            skipped = false;
            return false;
        }
        if (ids.isEmpty()) {
            boolean was = skipped;
            skipped = false;
            return was; // leaving: nothing of the server's was loaded
        }
        String address = serverAddress();
        List<ServerPackCache.Pack> packs = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            packs.add(new ServerPackCache.Pack(URLS.get(ids.get(i)), files.get(i)));
        }
        MinecraftClient client = MinecraftClient.getInstance();
        List<ServerPackCache.Pack> ours = packs.stream().filter(p -> ServerPackCache.isFishOnMcPack(address, p.url())).toList();
        if (!ours.isEmpty()) {
            Util.getIoWorkerExecutor().execute(() -> {
                for (ServerPackCache.Pack p : ours) {
                    try {
                        if (CACHE.store(p.url(), p.file())) {
                            client.execute(() -> turnOn(client, ServerPackCache.fileName(p.url())));
                        }
                    } catch (IOException e) {
                        Tacklebox.LOGGER.error("Could not keep a copy of {}", p.url(), e);
                    }
                }
            });
        }
        boolean skip = !skipped && CACHE.canSkipReload(address, packs,
                name -> client.getResourcePackManager().getEnabledIds().contains("file/" + name));
        if (skip) {
            Tacklebox.LOGGER.info("The server's packs match the kept copies; skipping the reload");
        }
        skipped = skip;
        return skip;
    }

    /** First copy: put it at the top of the pack list, so it loads at the next game start. Turned off later, it stays off. */
    private static void turnOn(MinecraftClient client, String name) {
        String id = "file/" + name;
        if (!client.options.resourcePacks.contains(id)) {
            client.options.resourcePacks.add(id);
            client.options.write();
            Tacklebox.LOGGER.info("Kept the server pack as {}; it loads from the next game start", name);
        }
    }
}
