# Running next to FOE+

luna plays with FOE+ (itshaxr/FOE-Plus, mod id `fishonmcextras`) installed next to tacklebox. Tacklebox does not reach into it (no mixins, reflection or code of it; it is AGPL), it only stays out of its way. Checked against FOE+ 1.1.14 on 2026-12-16: both load together with no mixin errors.

## Rules for tacklebox code

- No `@Redirect` in a mixin on a class FOE+ also hooks: use `@WrapOperation` (or another chaining injector). A redirect drops FOE+'s change or ours depending on load order. FOE+'s only redirect is `PlayerListHud.render` → `DrawContext.fill`. Guarded by `FoePlusCompatIntegrationTest`, which lists the classes FOE+ hooks.
- Don't cancel at `HEAD` what FOE+ reads (titles, chat, particles, packets) when you can undo it at `TAIL` instead. The bite title is hidden by putting the old title back at `TAIL` of `setTitle`, so FOE+ still sees "BITE!".
- Don't draw a number of our own with `DrawContext.drawStackOverlay(..., text)`: FOE+ (1.1.17, setting `guiGraphicsMixinRenderItemCount`) cancels the stack count at `HEAD` of `drawStackCount`, draws its own from the item and ignores that text. Use `drawText` (at `x + 17 - width`, `y + 9`).
- FOE+ replaces the vanilla `HOTBAR` hud element and adds its own after `CROSSHAIR` and `EXPERIENCE_LEVEL`. FOE+ rewrites chat lines at `HEAD` of `ChatHud.addMessage` (short rarity badges), so tacklebox sees its version of a line.
- FOE+ adds its own chat lines in the middle of a multi-line server message: `[FOE+] FABLED CAUGHT Cape Cod · by cnoble` comes between `FABLED FISH EVENT` and `Caught by cnoble` (log of 2026-12-22, FOE+ 1.1.16). Never expect the next line of a server message to follow directly.
- FOE+ silently opens menus for its own refreshes (`/contest`, quests, events, mini event, community) and cancels those screen packets, so tacklebox never sees them.

## FOE+'s inventory buttons are hidden

Setting `hideFoePlusButtons` (on; `screen/FoePlusButtons`, 2026-12-16, luna: "disable the inventory buttons from foe+ entirely"). FOE+ 1.1.14 has no setting for most of them, so tacklebox takes them out of the inventory screen before every frame (FOE+ adds them after tacklebox, and again when its drawer opens). Only when FOE+ (`fishonmcextras`) is loaded. They are found by place and size alone, relative to the middle of the screen (no class names, no reflection):

| Button | Place (cx, cy = screen middle) | Size |
|---|---|---|
| F, opens the FOE+ menu | cx + 66, cy - 23 | 14 x 14 |
| Hat position arrow | cx - 88, cy - 74 | 7 x 13 |
| Rod position arrow | cx - 88, cy + 61 | 7 x 13 |
| Search bar | cx - 80, cy - 105 | 160 x 18 |
| Button drawer toggle | cx - 20, under the panel | 40 x 12 |
| Drawer editor (B) and its command buttons | under the panel, inside its width | squares up to 20 |

On chests and personal vaults the SORT panel (box, Bait / Pets / Armor tabs, sort buttons, Save layout) goes too: every widget between `cx - 88 - 4 - 118` and `cx - 92`, left of the panel (luna 2026-12-16, "it also wont let me hide those value and sort panels"; FOE+ has no setting for it). The Value panel on the right is drawn, not a widget, so it can only be switched off in FOE+'s config: `showFishValue`, `showItemValue` and `showPetValue`. Its bait part has no setting in FOE+ 1.1.14 and stays.

Tacklebox's own widgets there (command buttons, the item search) implement `FoePlusButtons.Mine` and are never taken. The timers box's + and ◐ (10 x 10, left of the panel) stay. If a FOE+ update moves these, the table and `FoePlusButtonsTest` need the new numbers.

FOE+ still draws the open drawer's backing and "You have no custom buttons" itself, so the drawer is also closed in FOE+'s saved button data, and `showSearchBar` is off in its config (that one setting covers its bars on the inventory, chests, vaults, auction house and tackle box; tacklebox's item search replaces them, `menus/item-search.md`).

## What FOE+ does, tacklebox does not

On 2026-12-24 luna asked to remove everything FOE+ has too: "keep bobber timer and wardrobe, the rest can go", plus tacklebox's own replacements for FOE+ features. Don't build these again unless luna asks.

| Removed from tacklebox | FOE+ setting that shows its own |
|---|---|
| Water rings | `renderer_config` `waterRingsOn` |
| Rarity circles (not the ones in the vault overview) | `renderer_config` `showRarityMarker` |
| Lure and bait uses | `renderer_config` `showStackCountOnBait` |
| Bobber skins | `renderer_config` `showNewFishingHook` |
| Short rank tags | `renderer_config` `cleanTabListTags` |
| Level bars | `hud_config` `foeXpBars` |
| Hotbar look, equipment row | `hud_config` `showHotbarElement`, `showFoeRHotbar`, `showEquipmentBar` |
| Big catch moment | `hud_config` `bigCatchOn` |
| Catch title | `hud_config` `showCatchPopup` |
| Chummer range wall | `hud_config` `showChummerPanel` |
| Mouse wheel page turning | `keybinding_config` `scrollWheelScrolling` |
| Travel map | `main_config` `travelMap` |
| Pet prices | `main_config` `petTooltipPrice` |
| Timers hud | `hud_config` `showTimersPanel` |
| Mini event hud | `hud_config` `showMiniEventPanel` |
| Event hud | `hud_config` `showSeasonEventPanel` |
| Fish stats hud | `hud_config` `showStatsPanel`, `showSessionStatsPanel` |
| Dry streak messages | `hud_config` `showFishDrystreakNotification`, `showPetsDrystreakNotification`, `showOtherItemDrystreakNotification` |
| Wrong pet and armor warning | `hud_config` `showGearWarning` |

The names were read from FOE+ 1.1.16's saved config in meowfih on 2026-12-24.

In meowfih these FOE+ settings were switched off on 2026-12-16 while tacklebox had its own (backup of the config before that: `config/fishonmcextras-backup-2026-12-16-before-tacklebox/`). On 2026-12-24 the ones for features that were on in tacklebox went back on: `showNewFishingHook`, `showStackCountOnBait`, `cleanTabListTags`, `showFoeRHotbar`, `showEquipmentBar`, `showChummerPanel`, `scrollWheelScrolling`. Water rings, level bars, big catch and the travel map were off in tacklebox, so they stay off. `showFoeRHotbar` only does something with `hud_config` `hudStyle` on `FOE_R` (meowfih has `FOE_PLUS`); that style also swaps the top bar for profile, pet and location boxes. With `FOE_PLUS` the hotbar only has a size and a place (`gameHotbarScale`, `gameHotbarX`, `gameHotbarY`). Change FOE+'s config files only with the game closed: FOE+ saves them while it runs.

Old settings of the removed features are ignored; a copy of the file is kept once, see `backups.md`.

## Kept in both

| Tacklebox | FOE+ setting that stays off |
|---|---|
| Bobber timer | `renderer_config` `showBobberTimer` |
| Presets wardrobe | `main_config` `presetsPanel` |
| Item search | `inventory_config` `showSearchBar` (config/fishonmcextras/inventory_config.json) |
| Command buttons | hidden by `hideFoePlusButtons`, above |
| Bait sort | both work, on different keys (tacklebox R, FOE+ B) |
| Alerts for pet drops, rare catches and variants | `hud_config` `showPetPopup`, `showCatchPopup`, `variantPulseOn` (on in meowfih on 2026-12-24) |
| Alert for a full inventory | `hud_config` `showInventoryWarning` (on in meowfih on 2026-12-24) |

Keys: the fish key and FOE+'s hold-to-inspect were both left shift; FOE+'s inspect moved to left alt.

Not run in game yet: start meowfih, check your line colour with FOE+'s bobber, the bite title hiding, and that FOE+'s own panels show again.
