package dev.landofif.tacklebox;

import dev.landofif.tacklebox.util.ServerPackCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A game folder like luna's over several starts: join FishOnMC, restart, join again, the pack updates, then a join on
 * MCC Island. The copy appears once, later joins skip the download and the reload, and nothing of MCC Island is kept.
 */
class ServerPackIntegrationTest {
    static final String SERVER = "play.fishonmc.net";
    static final String PACK = "https://pack.fishonmc.net/FishOnMC-Pack-1.21.11.zip";
    static final String SHADER = "https://pack.fishonmc.net/FishOnMC-Shader-1.21.11.zip";
    static final String MCCI = "https://cdn.mccisland.net/packs/mcci.zip";

    @TempDir
    Path game;

    private Path resourcepacks() {
        return game.resolve("resourcepacks");
    }

    private ServerPackCache start() {
        ServerPackCache cache = new ServerPackCache(resourcepacks(), game.resolve("config/tacklebox/server-packs.json"));
        cache.startup();
        return cache;
    }

    /** What the game leaves in downloads/<uuid>/: a file named by its sha1. */
    private Path download(String uuid, String content) throws IOException {
        Path dir = Files.createDirectories(game.resolve("downloads").resolve(uuid));
        Path tmp = Files.writeString(dir.resolve("tmp"), content);
        Path file = dir.resolve(ServerPackCache.hash(tmp));
        Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return file;
    }

    /**
     * The join as the hook runs it: the server offers its packs (the address comes with the offer, as the game has
     * no current server entry yet during the configuration phase), HEAD check, store copies, ask whether the reload
     * can be skipped. Url and address are read back from the cache, as the hook does.
     */
    private boolean join(ServerPackCache cache, String server, Set<String> enabled, List<String[]> packs,
                         ServerPackCache.Validators v) throws IOException {
        for (String[] p : packs) {
            cache.offered(UUID.fromString(p[1]), p[0], server);
        }
        List<ServerPackCache.Pack> got = new java.util.ArrayList<>();
        for (String[] p : packs) {
            String url = cache.url(UUID.fromString(p[1]));
            Path dir = game.resolve("downloads").resolve(p[1]);
            boolean ours = ServerPackCache.isFishOnMcPack(cache.server(), url);
            Path file = ours ? cache.unchanged(url, dir, v) : null;
            if (file == null) {
                if (ours) {
                    cache.saw(url, v);
                }
                file = download(p[1], p[2]);
            }
            got.add(new ServerPackCache.Pack(url, file));
        }
        boolean skip = cache.canSkipReload(cache.server(), got, enabled::contains);
        for (ServerPackCache.Pack p : got) {
            if (ServerPackCache.isFishOnMcPack(cache.server(), p.url()) && cache.store(p.url(), p.file())) {
                enabled.add(ServerPackCache.fileName(p.url()));
            }
        }
        return skip;
    }

    @Test
    void joinsOverSeveralStarts() throws IOException {
        Set<String> enabled = new HashSet<>();
        List<String[]> packs = List.<String[]>of(
                new String[]{PACK, "761d79be-f72d-3812-baaa-c9f741d7b84c", "fishonmc pack v1"},
                new String[]{SHADER, "a818a606-dd6d-381c-b9a6-77f997795a33", "shader v1"});
        ServerPackCache.Validators v1 = new ServerPackCache.Validators("\"v1\"", null, 16);

        // first join: nothing kept yet, so the game reloads; both copies appear and get turned on
        ServerPackCache cache = start();
        assertFalse(join(cache, SERVER, enabled, packs, v1));
        assertEquals("fishonmc pack v1", Files.readString(resourcepacks().resolve("tacklebox_FishOnMC-Pack-1.21.11.zip")));
        assertEquals("shader v1", Files.readString(resourcepacks().resolve("tacklebox_FishOnMC-Shader-1.21.11.zip")));
        assertEquals(Set.of("tacklebox_FishOnMC-Pack-1.21.11.zip", "tacklebox_FishOnMC-Shader-1.21.11.zip"), enabled);
        // the copies the game finds in the folder are the ones held on in the pack menu
        for (String name : enabled) {
            assertTrue(ServerPackCache.isKeptCopy("file/" + name), name);
        }

        // a second join in the same session: the copies on disk were not loaded at start, so no skip yet
        assertFalse(join(cache, SERVER, enabled, packs, v1));

        // restart: the copies load at start; the join downloads nothing and skips the reload
        cache = start();
        long before = Files.list(game.resolve("downloads/761d79be-f72d-3812-baaa-c9f741d7b84c")).count();
        assertTrue(join(cache, SERVER, enabled, packs, v1));
        assertEquals(before, Files.list(game.resolve("downloads/761d79be-f72d-3812-baaa-c9f741d7b84c")).count());

        // a copy that is not loaded (the setting was off at game start): the game must load the server's pack
        enabled.remove("tacklebox_FishOnMC-Shader-1.21.11.zip");
        assertFalse(join(cache, SERVER, enabled, packs, v1));
        assertFalse(enabled.contains("tacklebox_FishOnMC-Shader-1.21.11.zip"), "an existing copy is not added again");
        enabled.add("tacklebox_FishOnMC-Shader-1.21.11.zip");

        // the server updates its pack: new etag, so it downloads and reloads, and the copy updates
        List<String[]> v2packs = List.<String[]>of(
                new String[]{PACK, "761d79be-f72d-3812-baaa-c9f741d7b84c", "fishonmc pack v2"},
                new String[]{SHADER, "a818a606-dd6d-381c-b9a6-77f997795a33", "shader v1"});
        ServerPackCache.Validators v2 = new ServerPackCache.Validators("\"v2\"", null, 16);
        assertFalse(join(cache, SERVER, enabled, v2packs, v2));
        assertEquals("fishonmc pack v2", Files.readString(resourcepacks().resolve("tacklebox_FishOnMC-Pack-1.21.11.zip")));
        cache = start();
        assertTrue(join(cache, SERVER, enabled, v2packs, v2));
    }

    @Test
    void mccIslandIsNeverKept() throws IOException {
        Set<String> enabled = new HashSet<>();
        ServerPackCache cache = start();
        List<String[]> packs = List.<String[]>of(new String[]{MCCI, "11111111-1111-1111-1111-111111111111", "mcci"});
        assertFalse(join(cache, "play.mccisland.net", enabled, packs, new ServerPackCache.Validators("\"m\"", null, 4)));
        assertFalse(join(cache, "play.mccisland.net", enabled, packs, new ServerPackCache.Validators("\"m\"", null, 4)));
        assertTrue(enabled.isEmpty());
        assertFalse(Files.exists(resourcepacks()));
        assertFalse(Files.exists(game.resolve("config/tacklebox/server-packs.json")));
    }

    @Test
    void pendingCopyIsSwappedInAtStart() throws IOException {
        ServerPackCache cache = start();
        Path file = download("761d79be-f72d-3812-baaa-c9f741d7b84c", "v1");
        cache.store(PACK, file);
        // as if the game held the zip open last time (Windows) and the update waited
        Path v2 = download("761d79be-f72d-3812-baaa-c9f741d7b84c", "v2");
        cache.store(PACK, v2);
        Path copy = resourcepacks().resolve("tacklebox_FishOnMC-Pack-1.21.11.zip");
        Files.writeString(copy, "v1");
        Files.writeString(resourcepacks().resolve("tacklebox_FishOnMC-Pack-1.21.11.zip.pending"), "v2");
        cache = start();
        assertEquals("v2", Files.readString(copy));
        assertFalse(Files.exists(resourcepacks().resolve("tacklebox_FishOnMC-Pack-1.21.11.zip.pending")));
        assertEquals(ServerPackCache.hash(v2), cache.loadedHash("tacklebox_FishOnMC-Pack-1.21.11.zip"));
    }
}
