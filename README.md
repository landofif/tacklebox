# tacklebox

client side fabric mod for **fishonmc** (minecraft 1.21.11).

needs: [fabric api](https://modrinth.com/mod/fabric-api). [mod menu](https://modrinth.com/mod/modmenu) is optional.

tacklebox doesn't need foecollab or foe-r. it reads catches and game data itself. it runs next to foe+ and leaves out what foe+ already does (travel map, pet prices, timers, mini event and more).

almost everything is off by default. turn on what you want in the settings.

## getting around

- `/tacklebox` (or `/dofi`, or right shift) opens the settings: pages on the left, their groups in the middle, the settings of a group on the right, a search over everything, hover for help
- `/tacklebox move` moves every hud, chat and the chat boxes. drag to move, right click to put back
- `/tacklebox triggers`, `chat`, `keys`, `bobber`, `viewmodel`, `words` jump straight to one part
- with mod menu: mods → tacklebox → configure

## screens

- **bait picker** (`/tacklebox bait`): the fastest quest and best bait for a place
- **power** (`/tacklebox power`): your power by source, the cheapest next level, all places in a table
- **vault overview**: all seven `/pv` vaults on one screen, with search
- **presets wardrobe**: your armour sets on player models, click to equip

## menus and items

- **simple menus**: chests and your inventory as bare items, no boxes
- **/travel and /quests marks**: frenzy place green, fabled place red; after a quest, its difficulty and tier get a green slot to start it again
- **compendium levels**: each place's level on its item, and your total xp out of level 20 in the tooltip
- **chest scale**: its own gui scale for server menus
- **short tooltips** for fish and pets, **pet profit marks** in the auction house, and **tooltip scroll** for tooltips taller than the screen

## huds

all huds move in `/tacklebox move`, and each has an optional title.

- **bobber timer**: on the hud or over the bobber, with a bite countdown and its own bite title
- **quests left** until your next fishing and place level
- **active boosts**: boosters, chummers, weather, moon, frenzy, fabled
- **cryptids**: where to fish for what during moons, rainbows, storms and fabled, with popups
- **inventory** (your 27 slots on screen) and **slots left** (shows when your inventory is almost full)
- **server hud**: sidebar-style lines, compendium, frenzy schedule, community goal

## fishing and catches

- **rare drops**: a title, totem pop and sound for your own pet drops and rare catches. pet titles end with the pet's rating ("+ capybara pet 93.4%")
- a title when the tackle shop restocks and when the cosmetic store resets
- **rod not cast** alarm, and **bite focus** (umbriel) to bring the game to the front on a bite

## chat triggers

`/tacklebox triggers` shows your own title, pops a totem and plays a sound when a chat line matches.

- start blank or from a fishonmc preset (quest completed, pet max level, fabled, storm, moon, new in compendium and more)
- `*` matches anything and `{name}` grabs a part to show in the title, like `quests > quest #{n} has been completed!`. paste a real line into **test with** to check it
- titles take colours (`&a`, `&l`, `&#ff8800`), animations, and any sound id
- **share** copies a trigger as a code others can **import**

## chat

`/tacklebox chat`.

- **hide rules**: lines that match never show up. shift + right click a line to make one
- **chat boxes**: dms and crew chat (or any rule) in their own movable box that fades out
- **right click** a line to copy it, **ctrl + f** to search chat
- **stacking**: repeated lines become (xN), even with other lines in between
- **timestamps** on hover, **highlights** for your name and chosen words
- chat comes back after a reconnect or restart, keeps 2000 lines, and the up arrow remembers plain messages too
- type `here` and press tab for your place and instance
- a key to peek at chat without opening it, smooth scrolling and a scroll bar

## keys

- **key commands**: a key or mouse button sends a command
- **fish key**: one key for fishing as a rebind. a press is one right click with the rod
- **bait sort key**: sorts your bait and lures common to legendary
- **command aliases**, like `/sb 5` for `/sellall bait 5`

## world and bobber

these only change what you see.

- **still bobber**, **smooth cast** on a laggy connection
- your own **line colour**
- hide **other bobbers**, **other players' fish**, **nametags**, **xp popups**, the **block outline** and **far server displays** (for fps)
- **particle switches**: turn off any particle type, like rain splashes
- **flat leaves**, **black sky**, **sneak camera height**
- **word swaps**: replace any phrase wherever the game draws text
- **screenshot preview**: f2 copies to the clipboard and slides in at the top right
- no toast popups, and the pause menu asks before you disconnect

## viewmodel

`/tacklebox viewmodel` changes how your held item looks in first person: size, position, tilt, turn, roll, no switch dip, and swing style, turn and speed. it only changes how it looks.

## files

everything lives in `config/tacklebox/`, with a daily backup in `config/tacklebox/backups/` (last 7 kept).

## building

```bash
./gradlew build
```

java 21, gradle wrapper included. the jar ends up in `build/libs/`.
