# Instance commands

`/i1` to `/i5` take you to that instance (luna, 2026-12-22). Always on, on FishOnMC only. Same idea as the travel commands (`quick-travel.md`), and the same exception in `rules/text-and-automation.md`.

## Key files

- `menu/Instances`: pure (the tests run it). Finds the instance's item in the menu and tells whether you are in it.
- `input/InstanceCommand`: the client commands and the steps that run on each tick (`Tacklebox` end tick). Shares its click, close and chat line with `input/TravelCommand`.
- `mixin/MinecraftClientMixin`: while a command runs, `InstanceCommand.hides` keeps the server's chest screens hidden.

## How it works

- On the next tick it sends `/instances`. The menu takes about a second to open, so it looks again each tick for up to 4 s.
- It finds the instance by name (`Instance 3 (8/75)`), not by slot, and clicks it once. If the menu is still open 1.5 s after the click, it is closed.
- If the item's lore says `Currently Connected.`, it doesn't click. It closes the menu and says so in chat.
- If the menu doesn't open, or the instance isn't in it, it closes the menu after the 4 s and says why in chat.
- A full instance is clicked like any other; the server answers.
- One at a time: it does nothing while a travel command or another instance command runs, and the other way round.

## Server facts (luna's F8 dump, 2026-12-22)

Title `U+EEE4 핒`, shared with the crew menu. Instances 1 to 5 are in slots 11 to 15: yellow concrete with `Click to connect.`, green concrete with `Currently Connected.` for the one you are in. Close is slot 49.

## Tests

`menu/InstancesTest` (names, whole numbers, connected), `InstanceCommandIntegrationTest` (the dump in `src/test/resources/dumps/instances-20261222.txt`).

Not run in game yet.
