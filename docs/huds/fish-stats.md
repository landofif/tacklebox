# Fish stats hud

Your catches counted by rarity, size and variant, your pets, shards, bottles and capsules, and the time you spent fishing with fish per hour (luna, 2026-12-15: tacklebox's own fish tracker, replacing FOECollab's; "it must be a hud"). Off by default (`fishStatsHud.on`). The counting always runs, so the hud has numbers when it is switched on.

Credit: the idea and the saved file it imports come from FOECollab (Kimberlyow). No code was copied; only the file's field names are read.

## Key files

- `hud/FishStats`: pure (the tests run it). The saved counts (`Data`), counting a catch and a drop line, the clock, the rows, short numbers, reading FOECollab's file.
- `hud/FishStatsHud`: feeds it the catches (`CatchWatch.tick`) and the chat (`Tacklebox` chat hook), imports FOECollab's file, `/tacklebox stats reset`, the draw (`TextHud`).
- Settings page "huds", group "fish stats": the hud, heading, align, and a switch per row (`fishStatsRows`). Moved with `/tacklebox move`.
- Saved in `settings.json`: `fishStats` (the counts and time), `fishStatsRows`, `fishStatsImported`.

## How it works

| Row | From |
|---|---|
| fish caught | every catch of yours `CatchWatch` sees |
| time | time between catches that came within a minute of each other; a minute without a catch pauses it |
| fish per hour | the catches inside that time over that time; `-` until a minute was counted |
| pets, shards, lightning bottles, infusion capsules | your own drop lines, as the dry streaks read them (`chat/dry-streaks.md`); shards add the `nx` of the line |
| common ... mythical, baby ... gigantic, albino, melanistic, trophy, fabled | the caught fish's custom_data `rarity`, `size`, `variant` |

- Default rows are the ones luna had on in FOECollab's tracker: time, fish per hour, shards, gigantic, albino, melanistic, trophy.
- Numbers up to 9,999 are written out, then shortened like the server's own (225.58k, 1.55m). Time reads `12m` or `184h 07m`.
- `/tacklebox stats reset` sets every count and the clock to 0. It does not import FOECollab again.

## FOECollab import

- Once ever (`fishStatsImported`): the first time you are on FishOnMC each session, until it worked, it looks for `config/foe/stats/<your uuid>.json` and adds its counts to tacklebox's. A chat line says how many fish came over.
- luna picked FOECollab's all-time set (2026-12-15): `allFishCaughtCount`, `allRarityCounts`, `allFishSizeCounts`, `allVariantCounts`, `allPetCaughtCount`, `allShardCaughtCount`, `allLightningBottleCount`, `allInfusionCapsuleCount`. A field that is missing falls back to the tracker's own (`fishCaughtCount` ...), as in older files.
- Left out: the `normal` variant (in luna's file it only holds the tracker's 44,114, not all-time), `activeTime` (it covers the tracker's 44,135 fish only, so fish per hour counts from the import on), XP and value, and FOECollab's dry streaks (they don't add up: 225,396 catches since the last pet with 121 pets; tacklebox has its own).

## Gotchas

- A catch with a full inventory is not seen (`display/catches.md`), so it is not counted.
- Whether FOECollab's `shardCaughtCount` counted shards or drop lines is not known; tacklebox counts shards.
- The clock lives between catches only: time spent waiting for the first bite after a pause is not counted.
- Not run in game yet.

## Tests

`hud/FishStatsTest` (counting, the clock and its pause, fish per hour, drop lines, rows and their order, short numbers, reading FOECollab's all-time and older files), `FishStatsIntegrationTest` (a file in the shape of luna's imported once over earlier catches, real drop lines, the rows, a save; old settings get the hud off with the default rows).
