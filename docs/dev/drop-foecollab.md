# FOECollab support dropped (2026-12-15)

Tacklebox no longer reaches into foecollab in any way. Before this it was optional (since 2026-10-30) with a set of extras when installed; luna decided to go independent and later rebuild trackers like the fish and contest trackers as tacklebox's own.

## What went

- `compat/` (reflection into foecollab), `foemixin/` (12 mixins) and `tacklebox.foecollab.mixins.json` with its `FoeMixinPlugin`.
- The tweaks of foecollab itself: lure matching and the toggle key in its bait sorting helper, `{instance}` in its inventory buttons, pet hud memory, its hud mover boxes and bobber timer `s`, the restyle of its inventory boxes, switching its equipment row off, cutting its huds where they sat under chat, skipping its bait display under other players' bobbers, its rarity marks in slots.
- What read its data: the tackle shop line of the server hud (`TimerHandler.baitShopTimer`; the timers hud has the restock), turning its "hide armor" off on the model screens, and hiding its `FOE » You went ... dry` lines (a chat hide rule still can).
- `/tacklebox huds` (opened foecollab's custom hud editor).
- Hide nearby players (`hideNearPlayers`, `nearPlayersRange`, `display/NearbyPlayers`): its crew and friends exception came from foecollab, and luna chose to drop the whole feature.
- The built-in `tacklebox:foelogo` pack (foecollab's old title logo).
- Build: `run/foecollab/` jars and cloth config in `build.gradle`, the `suggests` entry in `fabric.mod.json`, the foecollab jar in the CI Prism instance.

## What changed instead

- `Foe.box` always draws the plain see-through rounded box (it used foecollab's `box_atlas` texture when installed).
- Rarity circles in slots are always drawn by `HandledScreenMixin`.
- The equipment row has no "default" look any more: a saved `DEFAULT` becomes `HYPR`, and the spacing is always `equipSpacing`.

## Still true

- Credits stay (`credits.md`): ideas and server facts came through foecollab. FOECollab is AGPL: never copy its code.
- Players may still run foecollab next to tacklebox. Never `@Redirect` a vanilla call it also redirects (that crashes at load): use `@WrapOperation`. Its redirects: `Bar.drawExperienceLevel` in `InGameHud.renderMainHud`, `BossBarHud.render`, `Mouse.onMouseScroll`, `ClientPlayerInteractionManager.clickSlot`, parts of `PlayerListHud`.
- Test: `NoFoeCollabIntegrationTest` (no foecollab class, texture, mixin config or mod entry). Not run in game yet: start the client with and without foecollab installed.
- Reading foecollab's saved files is not reaching into it: the fish stats hud reads `config/foe/stats/<uuid>.json` once to import your counts (`huds/fish-stats.md`), with no foecollab class or code.
