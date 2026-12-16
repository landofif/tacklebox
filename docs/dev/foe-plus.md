# Running next to FOE+

luna plays with FOE+ (itshaxr/FOE-Plus, mod id `fishonmcextras`) installed next to tacklebox. Tacklebox does not reach into it (no mixins, reflection or code of it; it is AGPL), it only stays out of its way. Checked against FOE+ 1.1.14 on 2026-12-16: both load together with no mixin errors.

## Rules for tacklebox code

- No `@Redirect` in a mixin on a class FOE+ also hooks: use `@WrapOperation` (or another chaining injector). A redirect drops FOE+'s change or ours depending on load order. FOE+'s only redirect is `PlayerListHud.render` → `DrawContext.fill`. Guarded by `FoePlusCompatIntegrationTest`, which lists the classes FOE+ hooks.
- Don't cancel at `HEAD` what FOE+ reads (titles, chat, particles, packets) when you can undo it at `TAIL` instead. The bite title is hidden by putting the old title back at `TAIL` of `setTitle`, so FOE+ still sees "BITE!".
- FOE+ replaces the vanilla `HOTBAR` hud element and adds its own after `CROSSHAIR` and `EXPERIENCE_LEVEL`. FOE+ rewrites chat lines at `HEAD` of `ChatHud.addMessage` (short rarity badges), so tacklebox sees its version of a line.
- FOE+ silently opens menus for its own refreshes (`/contest`, quests, events, mini event, community) and cancels those screen packets, so tacklebox never sees them.
- Rank tags: tacklebox reads tags FOE+ already shortened (`fishonmcextras:tags` font), see `display/rank-tags.md`.

## Features that exist in both

These are doubled when both are on. In meowfih the FOE+ side was switched off on 2026-12-16 (backup of its config in `config/fishonmcextras-backup-2026-12-16-before-tacklebox/`):

| Tacklebox | FOE+ setting switched off |
|---|---|
| Bobber timer | `renderer_config` `showBobberTimer` |
| Water rings | `renderer_config` `waterRingsOn` |
| Rarity circles | `renderer_config` `showRarityMarker` |
| Lure and bait uses | `renderer_config` `showStackCountOnBait` |
| Bobber skins | `renderer_config` `showNewFishingHook` |
| Rank tags | `renderer_config` `cleanTabListTags` |
| Level bars | `hud_config` `foeXpBars` |
| Hotbar look, equipment row | `hud_config` `showHotbarElement`, `showFoeRHotbar`, `showEquipmentBar` |
| Big catch moment | `hud_config` `bigCatchOn` |
| Catch title, rare drop titles | `hud_config` `showCatchPopup`, `showPetPopup` |
| Chummer range ring | `hud_config` `showChummerPanel` |
| Presets wardrobe | `main_config` `presetsPanel` |
| Mouse wheel page turning | `keybinding_config` `scrollWheelScrolling` |

Keys: the fish key and FOE+'s hold-to-inspect were both left shift; FOE+'s inspect moved to left alt. Bait sort is in both (tacklebox R, FOE+ B), on different keys.

FOE+ saves its config while the game runs, so change these with the game closed, or in its own settings screen.

Not run in game yet: start meowfih, check the bobber skin and line colour, the bite title hiding, the hotbar, the catch title and that FOE+'s own panels still work.
