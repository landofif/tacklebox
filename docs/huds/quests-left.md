# Quests left hud

- Quests left (`hud/XpEstimate`, setting `questsHud`, `questsPos`, drawn in the `custom_huds` element, moved in the hud mover): quests until the next fishing level and the next level of the current location. Quest rewards are the middle of the `xp` and `lxp` ranges in the /quests tooltips (read while the menu is open); location xp per level is the wiki table `250*n^3` (20 levels); fishing xp per level is unpublished so it is learned from popup xp over xp bar movement (saved in `TackleboxSettings.need`, with the other numbers the hud reads, `questXp`, `profile`, `locLevels`); location level and progress come from `FishMenu.info` on location items in any open menu and advance with `LOCATION » x gained n xp` chat. Unverified in game: needs F8 dumps of /quests, /travel and the compendium location page, and the raw action bar text after a catch and a quest claim.
- At location level 20, the top, the location row is left out: there is no next level to count quests to (2026-11-17, see below). The "quests left" heading (`questsHeading`) is off by default (see `mover.md`). Not seen in game yet.

## Location level

- Read first from the compendium (`/comp`, `XpEstimate.scan`), then moved by `XpEstimate.onChat`: `LOCATION » x gained n xp` and the quest reward line `+ 3.35Klxp` (`LXP_LINE`), which counts for the location you are standing in, not the quest's location (assumed).
- The location row needs the location name from the boss bar (`ServerInfo.LOCATIONS`, matched against the bar text) and that location's level from the compendium. A location missing from `ServerInfo.LOCATIONS` never gets a row (and loses the server hud location line too): Nile River was missing until 2026-10-16. `ServerInfoLocationsTest` fails when a location in `Locations.ALL` cannot be read from the boss bar, so add new locations to both lists. The community goal bar is read by `ServerInfo.readBar` without hiding the time/location in the same bar (2026-10-19). Assumes the Nile boss bar says "Nile River" (not seen in game yet).

## Someone else's profile (fixed 2026-10-30)

luna saw the level bars show another player's xp after `/stats <player>`: `XpEstimate.scan` took any item with `Fishing Level [n] (a/b)`, and `Power.scan`, `Compendium.scan` and `EventHud.scan` read that menu as hers too. Now `FishMenu.othersProfile` looks for the profile item's `Profile of <name>` line; when the name is not yours, `XpEstimate.tick` reads nothing from that menu. Menus without a profile item are read as before. Test: `OthersProfileIntegrationTest`. Not seen in game yet.

## Top location level (fixed 2026-11-17)

luna saw `Biwa [21] 100% max` on the level bars; 20 is the top. The compendium count runs past its max at level 20 (`Level: [20] (14.42M/2.32M)`), `FishMenu.info` stops the progress at 1, so Biwa was saved as `[20, 2315250]`: exactly the cost of a level 21 (250 x 21^3). `XpEstimate.levelsGained` (levels passed by xp since the menu was read) had no stop at 20 and counted one more level; more Biwa xp would have made it 22. The same number gave the server hud `Location Level: 21 (max)` and quests left `to biwa level 22`.

Now `levelsGained` stops at `Power.MAX_LEVEL` (20). `FishMenu.Info.xp` is the count's first number as written, and `XpEstimate.read` keeps it at level 20 as the xp past the max; location xp from chat and quests adds to it. Quests left leaves out its location row at 20 (no level to count to). Saved settings still hold the capped `2315250` until /comp is opened once. Tests: `XpEstimateTest` (luna's saved Biwa), `LevelTopIntegrationTest` (tooltip, then chat xp). Not seen in game yet.
