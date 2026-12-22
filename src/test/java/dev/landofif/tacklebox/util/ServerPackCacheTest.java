package dev.landofif.tacklebox.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerPackCacheTest {
    static final String PACK = "https://pack.fishonmc.net/FishOnMC-Pack-1.21.11.zip";

    @TempDir
    Path dir;

    @Test
    void onlyFishOnMc() {
        assertTrue(ServerPackCache.isFishOnMc("play.fishonmc.net"));
        assertTrue(ServerPackCache.isFishOnMc("PLAY.FishOnMC.net:25565"));
        assertTrue(ServerPackCache.isFishOnMc("fishonmc.net"));
        assertFalse(ServerPackCache.isFishOnMc("play.mccisland.net"));
        assertFalse(ServerPackCache.isFishOnMc("fishonmc.net.evil.com"));
        assertFalse(ServerPackCache.isFishOnMc("notfishonmc.net"));
        assertFalse(ServerPackCache.isFishOnMc(null));
    }

    /**
     * The game's current server entry is null while FishOnMC sends its packs (configuration phase), so the address
     * must travel with the offer. It used to be read from the game at download and reload time, got null, and nothing
     * was ever kept: every join downloaded and reloaded.
     */
    @Test
    void offerCarriesTheServer() {
        ServerPackCache cache = new ServerPackCache(dir.resolve("resourcepacks"), dir.resolve("server-packs.json"));
        UUID id = UUID.fromString("761d79be-f72d-3812-baaa-c9f741d7b84c");
        assertNull(cache.server());
        cache.offered(id, PACK, "play.fishonmc.net");
        assertEquals(PACK, cache.url(id));
        assertTrue(ServerPackCache.isFishOnMcPack(cache.server(), cache.url(id)));
        cache.offered(UUID.randomUUID(), "https://cdn.mccisland.net/pack.zip", "play.mccisland.net");
        assertFalse(ServerPackCache.isFishOnMcPack(cache.server(), PACK), "the last server to offer a pack counts");
    }

    /** Kept copies are always on in the pack menu; nothing else in the folder may be. */
    @Test
    void keptCopies() {
        assertTrue(ServerPackCache.isKeptCopy("file/" + ServerPackCache.fileName(PACK)));
        assertTrue(ServerPackCache.isKeptCopy("file/tacklebox_FishOnMC-Shader-1.21.11.zip"));
        assertFalse(ServerPackCache.isKeptCopy("file/foecollab_FishOnMC-Pack-1.21.11.zip"));
        assertFalse(ServerPackCache.isKeptCopy("file/-     \u00a7ddefrosted [26.1.2].zip"));
        assertFalse(ServerPackCache.isKeptCopy("file/tacklebox_FishOnMC-Pack-1.21.11.zip.pending"));
        assertFalse(ServerPackCache.isKeptCopy("file/tacklebox_folder"));
        assertFalse(ServerPackCache.isKeptCopy("server/00000001/761d79be-f72d-3812-baaa-c9f741d7b84c"));
        assertFalse(ServerPackCache.isKeptCopy("tacklebox_FishOnMC-Pack-1.21.11.zip"));
        assertFalse(ServerPackCache.isKeptCopy(null));
    }

    @Test
    void onlyFishOnMcPacks() {
        assertTrue(ServerPackCache.isFishOnMcPack("play.fishonmc.net", PACK));
        assertFalse(ServerPackCache.isFishOnMcPack("play.mccisland.net", PACK));
        assertFalse(ServerPackCache.isFishOnMcPack("play.fishonmc.net", "https://cdn.mccisland.net/pack.zip"));
        assertFalse(ServerPackCache.isFishOnMcPack("play.mccisland.net", "https://cdn.mccisland.net/pack.zip"));
        assertFalse(ServerPackCache.isFishOnMcPack("play.fishonmc.net", "file:///tmp/pack.zip"));
        assertFalse(ServerPackCache.isFishOnMcPack("play.fishonmc.net", null));
    }

    @Test
    void fileNames() {
        assertEquals("tacklebox_FishOnMC-Pack-1.21.11.zip", ServerPackCache.fileName(PACK));
        assertEquals("tacklebox_FishOnMC-Shader-1.21.11.zip", ServerPackCache.fileName("https://pack.fishonmc.net/FishOnMC-Shader-1.21.11.zip"));
        assertEquals("tacklebox_pack.zip", ServerPackCache.fileName("https://pack.fishonmc.net/"));
        assertEquals("tacklebox_a_b.zip", ServerPackCache.fileName("https://pack.fishonmc.net/a%20b"));
        assertEquals("tacklebox_pack.zip", ServerPackCache.fileName("https://pack.fishonmc.net/..zip"));
    }

    @Test
    void hashFromNameOrContent() throws IOException {
        Path named = dir.resolve("1a013539068b3fb5a8b9fd4c9f29fe1fbdfad7b9");
        Files.writeString(named, "x");
        assertEquals("1a013539068b3fb5a8b9fd4c9f29fe1fbdfad7b9", ServerPackCache.sha1Of(named));
        Path other = dir.resolve("pack.zip");
        Files.writeString(other, "abc");
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", ServerPackCache.sha1Of(other));
    }

    @Test
    void storeOnlyWhenHashChanges() throws IOException {
        ServerPackCache cache = new ServerPackCache(dir.resolve("resourcepacks"), dir.resolve("config/server-packs.json"));
        cache.startup();
        Path dl = dir.resolve("downloads");
        Files.createDirectories(dl);
        Path a = Files.writeString(dl.resolve("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"), "pack a");
        assertTrue(cache.store(PACK, a), "first copy is new");
        assertFalse(cache.store(PACK, a), "same hash: nothing to do");
        Path b = Files.writeString(dl.resolve("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"), "pack b");
        assertFalse(cache.store(PACK, b), "an update replaces the copy but does not turn it on again");
        assertEquals("pack b", Files.readString(dir.resolve("resourcepacks/tacklebox_FishOnMC-Pack-1.21.11.zip")));
        assertEquals("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", cache.entry(PACK).sha1);
    }

    @Test
    void unchangedNeedsAValidatorAndTheOldFile() throws IOException {
        ServerPackCache cache = new ServerPackCache(dir.resolve("resourcepacks"), dir.resolve("config/server-packs.json"));
        cache.startup();
        Path dl = Files.createDirectories(dir.resolve("downloads"));
        Path a = Files.writeString(dl.resolve("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"), "pack a");
        ServerPackCache.Validators v = new ServerPackCache.Validators("\"e1\"", null, 6);
        cache.saw(PACK, v);
        cache.store(PACK, a);
        assertEquals(a, cache.unchanged(PACK, dl, v));
        assertNull(cache.unchanged(PACK, dl, new ServerPackCache.Validators("\"e2\"", null, 6)), "new etag");
        assertNull(cache.unchanged(PACK, dl, new ServerPackCache.Validators("\"e1\"", null, 7)), "new size");
        assertNull(cache.unchanged(PACK, dl, new ServerPackCache.Validators(null, null, 6)), "no validator: always download");
        Files.delete(a);
        assertNull(cache.unchanged(PACK, dl, v), "the game's file is gone");
    }

    @Test
    void lastModifiedWorksWithoutEtag() throws IOException {
        ServerPackCache cache = new ServerPackCache(dir.resolve("resourcepacks"), dir.resolve("config/server-packs.json"));
        cache.startup();
        Path dl = Files.createDirectories(dir.resolve("downloads"));
        Path a = Files.writeString(dl.resolve("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"), "pack a");
        ServerPackCache.Validators v = new ServerPackCache.Validators(null, "Mon, 15 Dec 2026 16:00:00 GMT", 6);
        cache.saw(PACK, v);
        cache.store(PACK, a);
        assertEquals(a, cache.unchanged(PACK, dl, v));
        assertNull(cache.unchanged(PACK, dl, new ServerPackCache.Validators(null, "Tue, 16 Dec 2026 16:00:00 GMT", 6)));
    }

    @Test
    void noSkipForOtherServersOrEmptyLists() {
        ServerPackCache cache = new ServerPackCache(dir.resolve("resourcepacks"), dir.resolve("config/server-packs.json"));
        cache.startup();
        assertFalse(cache.canSkipReload("play.fishonmc.net", List.of(), n -> true));
        assertFalse(cache.canSkipReload("play.mccisland.net",
                List.of(new ServerPackCache.Pack("https://cdn.mccisland.net/pack.zip", dir.resolve("x"))), n -> true));
    }
}
