# Feature list

One line per tacklebox feature: what it does, the setting, and its topic doc. **(no doc)** means no topic doc covers it yet. Built 2026-10-29 from the docs and `src/`; keep it in step when a feature is added or removed.

## Screens and look

- Settings screen: three columns (eight pages with icons, the groups of the page with their switch, the settings of the picked group), search, alt+number page switch, hover help. `/tacklebox` (alias `/dofi`), right shift, Mod Menu. `ui/look-and-settings.md`
- Accent colour: one flat colour for switches, the picked page, sliders, focus, titles, hotbar and menu fills. `accent1`. `ui/look-and-settings.md`
- Flat buttons and rounded text fields everywhere. `flatButtons`, off. `ui/look-and-settings.md`
- No toast popups: every toast (recipes, advancements, hints) is blocked. Always on. **(no doc)**, `mixin/ToastManagerMixin`
- Ask before disconnect: the pause menu's disconnect button asks yes or no first. `confirmDisconnect`, on. `ui/pause-menu.md`

## Menus

- Simple menus: chests and inventory as bare items, optional background colour and picture. `flatMenus`, off. `ui/look-and-settings.md`
- Fishonmc menu as one dark panel with tabs and rows with bars (/travel, /stats, /crew, /event, quests; /menu and the instance list stay the chest). `fishMenu`, off. `menus/fish-menu-and-presets.md`
- Travel in the same panel: place tiles in the server's order with the level big and a bar, climate and bait notes on hover, frenzy tile green, fabled tile red. The collections overview (closest to the next level first) and level pages are tiles too. `fishMenu`, off. `menus/fish-menu-and-presets.md`
- Travel map: `/tt`, `/travel` and `/turbotravel` as a world map drawn in code, a pin per place with the server's picture, left click travels, right click shows its species, wheel zoom, drag pan, a button to the tile menu. `travelMap`, off. `menus/travel-map.md`
- Instance commands: `/i1` to `/i5` send /instances and click that instance, with the menu hidden. Always on. `menus/instance-commands.md`
- Travel commands: `/travel <place>` and `/cyp`, `/biwa`, `/kenai` and so on open /tt and click the place and its teleport (the second one for cypress, or the number you type: `/murray 2`), with the menus hidden. Always on. `menus/quick-travel.md`
- /quests marks: after clicking a quest, its difficulty and tier buttons get a green slot, to start the same quest again. Always on. `menus/quests.md`
- Flat quest buttons: the coloured blocks in the /quests chest as flat squares, and a clicked one does not jump onto the mouse. `questSquares`, on. `menus/quests.md`
- /travel chest marks: a place in a frenzy gets a green slot, the fabled event's place a red one. Always on. `menus/fish-menu-and-presets.md`
- Presets wardrobe: armour sets on player models, rod parts as big items, click or number key to equip. `presetsMenu`, off. `menus/fish-menu-and-presets.md`
- Mouse wheel turns pages of paged server menus (compendium, auction house, vaults, presets). `pageWheel`, off. `menus/menu-controls.md`
- Own gui scale for server chest menus. `chestScale`, 0 = the games. `menus/menu-controls.md`
- Vault overview: all seven /pv vaults on one screen with search. `vaultMenu`, off. `menus/vaults.md`
- Vault buttons: 1 to 7 under your inventory and an open vault, a click sends /pv n. `vaultButtons`, off. `menus/vaults.md`
- Bait picker: fastest quest and best bait for a location. `/tacklebox bait`. `menus/bait-picker.md`
- Pet prices screen: what pets sell for between players by rating and rarity, from the community's pet price sheet, downloaded at most once a day and credited on the screen. `/tacklebox prices`. `menus/pet-prices.md`
- Power screen: power by source, cheapest next level, location table. `/tacklebox power`. `menus/power-and-compendium.md`

## Items and tooltips

- Short fish and pet tooltips. `shortFishTooltips`, `shortPetTooltips`, off. `display/item-tooltips.md`
- Lure and bait uses left on their slots, like a stack count, a pixel shorter. `lureUses`, on. `display/lure-uses.md`
- Pet profit marks in the auction house (common and rare). `petProfitMarks`, off. `display/pet-profit.md`
- Rarity circles or squares behind items in slots and the hotbar. `rarityCircles`, off; `rarityShape`; `rarityOpacity` (40%); `rarityGradient` (square only, off). `menus/menu-controls.md`
- Scroll tooltips taller than the screen with the mouse wheel. `tooltipScroll`, off. `menus/menu-controls.md`

## Bobber and world

- Still bobber. `stillBobber`, off. `display/world-and-totem.md`
- Smooth cast on a laggy connection. `smoothCast`, off. `display/world-and-totem.md`
- Hide other players' bobbers and lines. `hideOtherBobbers`, off. `display/world-and-totem.md`
- Bobber skins (ten), optionally on everyone's bobbers. `bobberSkin`, `skinEveryone`. **(no doc)**, `display/BobberLooks`
- Own fishing line colour. `customLineColor`, `lineColor`, off. **(no doc)**, `display/BobberLooks`
- Hide your own or every nametag. `hideOwnNametag`, `hideAllNametags`, off. `display/world-and-totem.md`
- Short rank tags: rank tags drawn as a 9 pixel box with one letter, admirals keep their own colours, FOE+'s tags too. `shortRankTags`, on. `display/rank-tags.md`
- Hide xp popups (action bar line and holograms). `hideXpPopups`, off. `display/world-and-totem.md`
- Mute catch sound: drops the challenge complete sound the server plays after every catch; trigger sounds still play. `muteCatchSound`, off. `display/catch-sound.md`
- Flat leaves. `flatLeaves`, off. `display/world-and-totem.md`
- Black sky and fog. `blackSky`, off. `display/world-and-totem.md`
- Hide the outline of the block you are looking at. `hideBlockOutline`, off. `display/world-and-totem.md`
- Hide armor: every player's chestplate, leggings and boots, helmets stay. `hideArmor`, off. `display/world-and-totem.md`
- Hide pets: every player's pet follower and its name, yours too. `hidePets`, off. `display/world-and-totem.md`
- Hide far server displays for fps. `hideFarDisplays`, `farDisplayRange`, off. `display/world-and-totem.md`
- Only my fish: hide the fish particles swimming to other players' bobbers. `ownFishOnly`, off. `display/world-and-totem.md`
- Particle switches: switch off any particle type seen this session (rain splashes and more). World page > particles, `hiddenParticles`. `display/world-and-totem.md`
- Chummer range ring. `chummerRing`, `chummerRingColor`, off. `huds/chummer-range.md`
- Water rings at your own bobber: quicker rings while a fish swims in and a bigger one on the bite, a wake of small rings behind the fish, one ring in the rarity colour where you caught it (commons faint white) and dust sparkles for legendary and up. `waterFx`, off; a switch per part, `waterOpacity` (60%), `waterColor`. `display/catch-effects.md`
- Big catch moment for fabled, trophy, mythical and gigantic fish: an edge glow in the fish's colour that fades in and out, one light sweep over the catch title's name, a sound per kind. `bigCatch`, off; a switch per kind and part, `bigGlowOpacity` (35%). `display/catch-effects.md`
- Keep server pack: FishOnMC's resource pack is kept in `resourcepacks/tacklebox_*.zip` and always loads at game start (it can be moved in the pack list, not turned off); joins skip its download and reload while it is unchanged. Only for FishOnMC. `keepServerPack`, on. `display/server-pack.md`
- Screenshot preview: F2 copies to the clipboard and slides in at the top right. `screenshotPreview`, off. `display/screenshots.md`
- Word swaps: replace any phrase wherever the game draws text. `/tacklebox words` (list empty by default). **(no doc)**, `display/WordSwap`
- Held item viewmodel: size, position, rotation, no equip dip. `/tacklebox viewmodel`, off. **(no doc)**, `screen/ViewmodelScreen`
- Swing style and speed. `swingStyle`, `swingSlowness`, `swingTurn`. **(no doc)**, `mixin/HeldItemRendererMixin`
- Sneak camera height. `sneakHeight` (1.5 = vanilla). `display/world-and-totem.md`

## Triggers

- Chat triggers: a matching chat line shows an animated title and plays sounds, can hide the line. `/triggers`. `display/triggers.md`
- Rare drops (2026-11-01): your own pet drops and rare catches are built in (not triggers), with a title, totem pop and sound switch per kind of drop in settings > fishing > rare drops. Titles keep the server's capitals ("+ Lightning in a Bottle"); pet titles (fished and quest reward pets) end with the pet's rating as a percent in the rating's colour ("+ Capybara Pet 93.4%", 2026-11-17). `display/triggers.md`
- Trigger presets (quest completed, pet max level, fabled, storm and more). `+ new trigger`. `display/triggers.md`
- Totem pop: a trigger can pop an item (pet head, shard head, the real item). Trigger totem tab. `display/world-and-totem.md`
- Trigger share codes: copy and import a trigger as a short code. **(no doc)**, `trigger/TriggerStore`
- Pet max level preset: a pet reaching level 100 pops its head. Trigger preset. `display/triggers.md`
- Rod not cast alarm: rod in hand and no bobber out for a while hands a line to the triggers; the "rod not cast" preset shows it. `rodIdleSeconds` (60), preset. `huds/bobber-timer.md`
- New in compendium alert, from your catches. Trigger preset. `menus/power-and-compendium.md`

## Huds

- Quests left until the next fishing and location level. `questsHud`, off. `huds/quests-left.md`
- Level progress bars. `levelBars`, off. `huds/level-bars.md`
- Hud headings (the title above each hud): a switch per hud, all off by default. `huds/level-bars.md` (Headings)
- Active boosts: boosters, chummers, weather, moon, frenzy, fabled. `boostsHud`, off. `huds/boosts-and-now-playing.md`
- Event hud: points, placement, missions. `eventHud`, off. `huds/event-hud.md`
- Mini event hud: when the mini event ends, the daily reroll and your missions with progress. While on it sends `/minievent` quietly every 10 minutes and after catches and hides the answer. `miniEventHud`, off. `huds/mini-event.md`
- Cryptids hud: where to fish for what during moons, rainbow, storms, fabled and the clock windows, next moon and windows, dry streaks; popups with a switch per event. `cryptidHud`, off; `cryptidPopups`, on. `huds/cryptids.md`
- Inventory hud: the 27 inventory slots on the hud, with counts, without opening the inventory. `inventoryHud`, off; `inventoryHudCells`, on. `huds/inventory.md`
- Slots left hud: how many of the 36 inventory slots are empty, shown at or under a number you set. `slotsLeftHud`, off; `slotsLeftAt`, 5. `huds/inventory.md`
- Timers hud: tackle shop restock, cosmetic store reset, today's votes (back to 0 at midnight UTC). `timersHud`, off; `timersVotes`, on. A title on every restock and reset, always on. `huds/timers.md`
- Fish stats hud: catches by rarity, size and variant, pets and shards, time and fish per hour; imports FOECollab's saved stats once. `fishStatsHud`, off; `fishStatsRows`; `/tacklebox stats reset`. `huds/fish-stats.md`
- Wrong pet and armor warning: a red hud line while your equipped pet is not the place's own pet or your armor is for another climate, naming the right pet and whether it is in your inventory, and one chat line on arrival. `gearHud`, off; `gearChat`, on. `huds/gear-warning.md`
- Now playing (playerctl). `nowPlaying`, off. `huds/boosts-and-now-playing.md`
- Server hud: sidebar-style lines with picture; includes compendium lines, frenzy schedule and community goal lines. `serverHud`, off. `huds/server-hud.md`
- Sends /communityevent once per game start, 5 s after joining. Always on. `huds/server-hud.md`
- Bobber timer, on the hud or over the bobber. `/tacklebox bobber`, on. `huds/bobber-timer.md`
- Bite countdown style for the timer. `timerStyle`. `huds/bobber-timer.md`
- Bite notification replacing the server's BITE! title. `biteOn`, on. `huds/bobber-timer.md`
- Catch title: on a catch the fish's picture, its rarity badge and name, and its size with weight and length, in place of the server's catch title; every part has a switch. `catchTitle`, off. `huds/catch-title.md`
- Focus the game window on a bite (Umbriel). `biteFocus`, off. `huds/bobber-timer.md`
- Hotbar look, spacing, size, offhand box, gliding selection. Settings > look > hotbar. `ui/look-and-settings.md`
- Turn off the mouse wheel changing hotbar slots (number keys still work; menus, chat and spectator flying keep the wheel). `hotbarWheel`, on. `ui/look-and-settings.md`
- Hide the vanilla health, hunger, armor and air bars, one switch each, so a resource pack or hud can show them instead. `healthBar`, `hungerBar`, `armorBar`, `airBar`, all on. `ui/look-and-settings.md`
- Own armour and rod parts row above the hotbar. `equipHud`, off. `ui/look-and-settings.md`
- Huds, hotbar, chat and chat boxes in tacklebox's own hud mover. `/tacklebox move`. `huds/mover.md`, `huds/positions.md`
- Hide hud parts behind chat, chat boxes and the player list. `hideBehindChat`, off. `chat/chat.md`

## Chat

- Hide rules (contains, whole line, regex); shift+right-click a line to start one. `/tacklebox chat`. `chat/chat.md`
- Hide login welcome lines. `hideLoginChat`, off. **(no doc)**, `chat/ChatTweaks`
- Hide empty chat lines. `hideEmptyChat`, off. **(no doc)**, named in `chat/index.md` only
- Chat boxes: DMs and crew chat (or any rule) in their own movable, fading box. `chatBoxes`, on. `chat/chat.md`
- Right-click copy with hover highlight. `chatCopy`, on. `chat/chat.md`
- Stack repeats as (xN), even with other lines between or changed numbers, in chat and the boxes. `chatStack`, on. `chat/chat.md`
- Timestamps on hover, optional prefix. `chatTimeMode`. `chat/chat.md`
- Ctrl+F chat search, click a result to jump there. Always on. `chat/chat.md`
- Smooth chat scrolling and a draggable scroll bar. Always on. `chat/chat.md`
- Hold a key to peek at chat like it is open, wheel scrolls it. Key, unbound. `chat/chat.md`
- One Escape closes chat even with command suggestions showing. Always on. `chat/chat.md`
- Type "here" and press Tab to put in your location and instance. Always on. `chat/chat.md`
- Up arrow history keeps plain messages too, after a restart or reconnect. Always on. `chat/chat.md`
- Your name and chosen words in a colour inside chat lines. `chatHighlightName`, on; `chatHighlights`. `chat/chat.md`
- Chat and chat boxes come back after a reconnect or restart, under a dated line. Always on, fishonmc only. `chat/chat.md`
- 2000 lines of chat history instead of 100. Always on. **(no doc)**, `mixin/ChatHudMixin`
- No `!` before player levels. Always on. `chat/chat.md`
- Move and resize vanilla chat in the hud mover. `huds/positions.md`
- Dry streak chat messages: when a pet, shard, infusion capsule, lightning bottle, variant or gigantic fish lands, a line says how many catches it took; a switch and an editable text per kind. `dryOn`, all off. `chat/dry-streaks.md`

## Keys and commands

- Key commands: a key or mouse button sends a command once per press. `/tacklebox keys`. **(no doc)**, `input/KeyCommands`, one line in `rules/text-and-automation.md`
- Fish key: one key for fishing as a rebind. A press is a right click with the rod (cast, reel in, start the minigame), held in the minigame it is sneak; with anything else in hand it is a normal right click. Key, unbound. `keys/fish-key.md`
- Holding the use button with a rod does not reel back in: it takes a new press. Always on, on FishOnMC. `keys/fish-key.md`
- Command buttons: up to nine small buttons around your own inventory, a 1 or 2 character label each, a press sends its command at once. Moved and resized only in the editor's place screen (snaps to spots along every edge, clear of the vault row). `invButtons`, off, edited in settings > inventory > command buttons. `menus/inventory-buttons.md`
- Item search: a bar over your inventory, personal vaults and unnamed chests that finds words in item names and tooltips and filters like `rating>=80`, matches marked green. `itemSearch`, on. `menus/item-search.md`
- Hide FOE+ buttons: takes FOE+'s F menu, hat and rod arrows, button drawer and search bar off your inventory, and its sort panel off chests and vaults. `hideFoePlusButtons`, on. `dev/foe-plus.md`
- Bait sort key: stacks copies of the same bait (inventory bait into the vault's) and sorts the bait and lures in a vault, chest or your inventory common to legendary, closing the gaps between them. Key, unbound. `menus/bait-sort.md`
- Command aliases, like `/sb 5` for `/sellall bait 5`. `aliases`. `chat/command-aliases.md`

## Dev

- Daily backups of config/tacklebox (no pictures or dumps) to `backups/`, last 7 kept. Always on. `dev/backups.md`
- F8 gui dump to a file and the clipboard. `dev/build-and-debug.md`
- `/tacklebox debug item | entities | count | displays`. `dev/build-and-debug.md`
