# Keep server pack

Setting `keepServerPack` (world > server pack > "keep server pack"), on by default. Asked for by luna on 2026-12-15 after dropping foecollab, which kept the pack in `resourcepacks/foecollab_*.zip`. Tacklebox's own version, written from scratch (foecollab is AGPL).

## Why

FishOnMC sends its two packs (`https://pack.fishonmc.net/FishOnMC-Pack-1.21.11.zip`, about 9 MB, and `FishOnMC-Shader-1.21.11.zip`) **without a hash**. Vanilla only reuses `downloads/<uuid>/<sha1>` when the server gives a hash, so it downloaded the whole pack on every join, then reloaded all resources with it on top. Leaving reloaded again to take it off.

## What it does

1. **Copy.** When the game is about to load the server's packs (`ServerResourcePackLoader.reload`), each FishOnMC pack is copied to `resourcepacks/tacklebox_<file name>.zip` on the io worker, only when its sha1 differs from the copy's. Copies are written to `.tmp` and moved in; if the move fails (Windows keeps a loaded zip locked) the file waits as `.zip.pending` and `startup()` swaps it in at the next game start, before packs are scanned.
2. **Always on.** While the setting is on, `mixin/FileResourcePackProviderMixin` gives each `resourcepacks/tacklebox_*.zip` a required position (`ResourcePackPosition(true, TOP, false)`): the pack menu cannot turn it off, but it is not pinned, so it can be moved and other packs placed above it win. A new copy starts at the top. With the setting off the copies are left out of the scan, so they neither show nor load. Both take effect at the next game start (or when the pack list is rescanned). Changed 2026-12-22: the copies used to be turned on once and could be turned off like any pack; on 2026-12-18 they were turned off by accident while reordering packs, and every join reloaded again from then on. luna asked for this, and for other packs to still be placeable above it.
3. **Skip the download.** Before vanilla downloads a pack with no hash (`NetworkUtils.download`, `mixin/NetworkUtilsMixin`), tacklebox sends a HEAD request to the same url with the same headers. If the `ETag` (or, without one, `Last-Modified`) and the size match what was seen when the copy was made, and the old file is still in `downloads/<uuid>/`, that file is returned instead of downloading. No validator, an error or a non-200 answer: the game downloads as usual.
4. **Skip the reload.** If every pack the server sent is FishOnMC's, its copy is turned on, and the copy loaded at game start has the same sha1 as the pack, `mixin/ServerResourcePackLoaderMixin` cancels the reload and calls the context's `onSuccess`, which sends `SUCCESSFULLY_LOADED` to the server. The leave that follows a skipped join (empty pack list) skips its reload too. Anything else (first join, updated pack, copy turned off, another server) runs the vanilla reload. luna approved telling the server "loaded" here (2026-12-15).

Only FishOnMC: the server address and the pack url host must both be `fishonmc.net` or a subdomain of it (`ServerPackCache.isFishOnMc`). foecollab once saved MCC Island packs too; that cannot happen here.

State: `config/tacklebox/server-packs.json`, per pack url the copy name, sha1, ETag, Last-Modified and size.

## Code

- `util/ServerPackCache`: no Minecraft classes. Address and url checks, file names, store, HEAD validators, skip decision, pending swap.
- `mixin/ClientCommonNetworkHandlerPackMixin`: when the server sends a pack, notes its id, url and the connection's `serverInfo` address (`ServerPackCache.offered`). The address must come from there: `MinecraftClient.getCurrentServerEntry()` reads the play network handler, which does not exist yet during the configuration phase, when FishOnMC sends its packs. The first version read it there, got null, and so never copied, never skipped the download and never skipped the reload (found 2026-12-16 from luna's log: no `server-packs.json`, no copies, no tacklebox lines). FOECollab cancels the same method at HEAD; with it running, tacklebox may not see the offer, and FOECollab keeps the pack itself.
- `mixin/FileResourcePackProviderMixin`: wraps `ResourcePackProfile.create` in the resource packs folder scan to make kept copies always on, or leave them out when the setting is off (`ServerPackHook.position`, `ServerPackCache.isKeptCopy`).
- `util/ServerPackHook`: the game side (pack urls and server address from the cache, the HEAD request, kept copy position, the skipped flag). `startup()` runs in `Tacklebox.onInitializeClient` right after the settings load.
- Tests: `ServerPackCacheTest`, `ServerPackIntegrationTest` (a game folder over several starts: first join copies and turns on, a restart skips download and reload, a copy not loaded, a pack update, MCC Island, a pending copy).

## Notes

- The copies sit where luna puts them in the pack list (they can be moved, not turned off). The server pack used to be above every other pack; a pack placed above the copy now wins over FishOnMC's textures.
- Old `foecollab_FishOnMC-*.zip` copies are not touched; turn them off in the pack menu, or they load twice.
- The 2026-12-16 fix was seen working in luna's logs (Dec 16 to 18: "has not changed" and "skipping the reload" on every join). Not run in game yet since the 2026-12-22 always-on change: check that both copies show in the pack menu without an off button, can be moved below other packs, and that rejoining skips the reload. Older checklist: check that the copies appear and get turned on after the first join, that after a restart the join shows no download toast and no reload, that `latest.log` says "has not changed" and "skipping the reload", and that leaving does not reload.
