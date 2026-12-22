# Travel commands

`/travel <place>` and a command per place (`/cyp`, `/biwa`, `/kenai`, ...) teleport you straight there (luna, 2026-12-15). A number after the place picks the teleport: `/murray 2` or `/travel murray 2` (2026-12-22). Always on, on FishOnMC only.

This sends a command and clicks menus for you. luna allowed it as an exception to the no-automation rule, because the server said it's allowed (`rules/text-and-automation.md`).

## Key files

- `menu/QuickTravel`: pure (the tests run it). Finds the place from what you typed, the place's item in the /tt menu and the teleport in the place's menu. Also holds the list of place commands.
- `input/TravelCommand`: the client commands, and the steps that run on each tick (`Tacklebox` end tick).
- `mixin/MinecraftClientMixin`: while a travel runs, `TravelCommand.hides` cancels any server chest screen before the travel map or menu panel can take it.
- `menu/FishMenu.forgetCommand`: the `/tt` the command sends doesn't count as typed, so the next chest isn't swapped.

## How it works

- **Commands**: `/travel <place>` takes a short name (`cypress`, `key`, `great lakes`), an id (`keywest`), the server's full name (`toledo bend reservoir`) or the start of one place's name (`cyp`, `lof`; `c` fits three places, so it fits none). Tab completes the short names. A plain `/travel` has no client command, so Fabric hands it to the server as before. The place commands are each short name without spaces (`cypress`, `kenai`, `biwa`, `murray`, `everglades`, `key`, `toledo`, `greatlakes`, `danube`, `rig`, `amazon`, `med`, `cape`, `hawaii`, `lofoten`, `cairns`, `nile`) plus `cyp`. They win over a server command of the same name.
- **Steps**: on the next tick it sends `/tt`. When a chest with `fastTravel` items is open, it clicks the item named after the place (`Locations.byName`, so `*FRENZY!*` after the name is fine). When the place's menu replaces it (no `fastTravel` items, items with custom_data `tp`), it clicks a teleport in slot order: the **second for cypress** (Big Bear Dock; the first is Town Square, spawn), the **first everywhere else**. If a place has fewer teleports, it takes the last one.
- **Numbers**: a typed number takes exactly that teleport, counted from 1 in slot order, for every place: `/cyp 1` is Town Square, `/cyp 2` is the same as `/cyp`. If the number is higher than the place has, it waits 0.5 s in case items are still coming in, then closes the menu and says how many there are (`murray has only 2 teleports`). You don't move.
- **Hidden menus**: both chests open without a screen (the handler is set before `setScreen`, so clicks and slot updates still work). If the place's menu is still open 1.5 s after the teleport click, it is closed.
- **Limits**: two clicks per command you type. One travel at a time. Each step waits at most 4 s. If it waits too long, or the place isn't in the menu, it closes the hidden menu and says why in chat (`tacklebox » ...`).

## Server facts (luna's F8 dump, 2026-12-15)

The /tt menu is as in `fishonmc-research.md` (title `픁`, places in slots 1-7, 10-16, 19-21). Clicking Cypress Lake opens title `핉` with teleports in slots 11, 13 and 15 ("Town Square (Spawn)", "Big Bear Dock", "Thunderwood Marina"), each glowstone dust with custom_data `tp:'x|y|z|"world"|yaw|pitch'`, and Return (28) and Close (31). The other places' menus were not dumped. They are assumed to work the same way.

## Tests

`menu/QuickTravelTest` (names, prefixes, cypress spot, command list, place by name, teleport order and fallback, typed numbers), `QuickTravelIntegrationTest` (the /tt dump and the cypress teleport dump in `src/test/resources/dumps`: `/cyp` gives Cypress Lake then Big Bear Dock, every command finds its own item, other places take the first teleport, a number takes that one).

Checked in game by luna on 2026-12-15: `/cyp` and the other place commands work. Not checked yet: tab completion after `/travel `, and the numbers (`/murray 2`, a too-high number).
