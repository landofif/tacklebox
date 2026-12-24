# Alerts

An alert waits for a chat line and then shows a title, plays a sound and can pop an item in the totem animation. It never sends anything. Built-in ones cover what happens on the server; you can add your own for any chat line. Until 2026-12-24 they were "chat triggers" with a preset picker; luna asked for better built-in alerts, no presets and a prettier menu to edit them, and picked all of the list below (no DM alert). The code still says `Trigger` for one alert's settings. First spec: `fishonmc-research.md` section 14.

## Key files

- `trigger/Alerts`: the built-in alerts: key, group, the lines each answers to, a sample line for the preview, its look. Saves changed looks only (`config/tacklebox/alerts.json`), so an untouched alert follows new defaults. `migrate()` moves old triggers over.
- `trigger/AlertLooks`: the looks, and the patterns of the old presets.
- `trigger/TriggerEngine`: runs each chat line (`ALLOW_GAME`) through your own alerts, then the built-in ones (FishOnMC only); merges lines, fills placeholders, reads chat colours.
- `trigger/Matcher` (normalize, SIMPLE/EXACT/REGEX, capture spans), `Trigger` (saved model), `TriggerStore` (your own, `config/tacklebox/triggers.json`, and share codes).
- `hud/AlertWatch`: makes the lines the server does not say in one line (see below).
- `screen/AlertsPage`: the alerts page of the settings.
- `display/TitleOverlay` (titles on screen, and the still one in the preview), `TotemPop` (the pop, its item lookup and the shorter leaving spin, see `world-and-totem.md`), `ItemLooks` (remembered item looks), `PetHeads` (pet and shard heads), `SoundQueue`, `PetRating`.

## The built-in alerts

All on by default.

| Group | Alerts (key) | Comes from |
|---|---|---|
| events | fabled event (`fabled`), fabled fish caught and by who (`fabled-caught`), fish frenzy (`frenzy`), storms (`storm`), weather: rainbow, gold rush, blooming oasis, rain (`weather`), moon rises (`moon`), moon in 5 min (`moon-soon`), bigfoot, titanoboa and bessie hours (`hours`) | `AlertWatch` |
| tackle and shops | restock (`tackle`) | chat |
| | restock in 5 min (`tackle-soon`), bait or lure at `alertBaitAt` uses, 20 (`bait`), cosmetic store reset (`cosmetic`) | `AlertWatch` |
| your catches | pet drop, also from quests (`pet`), shards, lightning in a bottle, infusion capsule, prospecting amulet, bigfoot items, other rare catch (`shard`, `bottle`, `capsule`, `amulet`, `bigfoot`, `other`), variant catch (`variant`) | chat |
| | new in compendium (`compendium`) | `menu/Compendium` |
| you | quest completed (`quest`), pet level 100 (`pet-max`), fish sold (`sold`) | chat |
| | rod not cast for `rodIdleSeconds`, 60 (`rod`) | `display/RodIdle` |
| | inventory at `alertSlotsAt` empty slots, 5 (`bag`) | `AlertWatch` |
| other players | global booster (`booster`), booster or chummer over (`ran-out`), crew mission (`crew`) | chat |

- **AlertWatch** looks at the state the huds keep (`ServerHud`, `BoostsHud`, `Cryptids`, `Timers`, `SlotsLeft`) after every chat line and twice a second. When something is on that was not on at the last look, it hands a line like `TACKLEBOX » storm: supercell (anywhere lightning bottle 1/250)` to the engine, not to chat. So an event shows once however many lines the server (or FOE+, in between) writes about it, and also when you join in the middle of it. Several at once show 3 s apart.
- What a moon, storm or rainbow is good for comes from `Cryptids.briefs`. The cryptids switches (`cryptidOff`) only hide the clock hours here; moons, storms and rainbows have alerts of their own.
- "Moon in 5 min" counts from the last moonrise seen and stays quiet when that was over 24 hours ago, because the server shifts its moon clock now and then (`huds/cryptids.md`).
- Bait uses are read from the rod in hand: `custom_data.activeBait`, the first `counter` in it.
- **An alert of your own wins.** When an own alert with a title answers to the same line, the built-in one stays quiet, so nothing shows twice.
- `{plus}` in the rare catch titles is "+", or "+3" for "3x Arctic Shard". Names keep the server's capitals. The bigfoot alert goes by the item name, a guess: no bigfoot log line yet.
- A quest's pet reward, the line ` + <rarity glyph> Lynx Pet`, counts as a pet drop.
- **Pet rating** (2026-11-13, asked for by luna; `display/PetRating`): the pet's rating goes at the end of its title as a percent with one decimal, in the colour of the server's word for that rating and bold like the title ("+ Capybara Pet 93.4%", the 93.4% in amazing's pink; `PetRating.percent`, added by `TitleOverlay.append`). Until 2026-11-17 it was a second line with the word ("amazing 93.4%"); luna asked for the percent in the main title, no word, no subtitle. The chat line has no stats, so `TriggerEngine` hands the title to `PetRating.await`, and `PetRating.tick` (every client tick) looks through the inventory for a pet (`type:"pet"` head, rating from `PetSale.rating`) of that kind that is new: first seen after the line, or up to 3 s before it, and not used for another title. Pets are told apart by `custom_data.id` (the whole data when there is none); the ones there on the first look after joining are not new. So the title shows at once and grows by the percent when the pet turns up; being centred, it moves left by half the percent's width. No pet within 3 s (full inventory) leaves the title without a percent. The words pick the colour; their steps: sickly ≤20, bad <30, below average <40, average <50, good <60, great <80, excellent <90, amazing <100, perfect.

## The alerts page

Settings > alerts (`/triggers`, `/tacklebox alerts` and `/tacklebox triggers` open it). Layout in `ui/look-and-settings.md`.

- The list has the built-in alerts under their group and yours under "made by you", each with its on/off switch, then "+ new alert" (a blank one) and "paste code".
- The right side has a preview of the title with real words in it (from the alert's sample line, or the test line of your own) and "play it", then title, when, sound, totem pop and this alert. Every edit applies at once and is saved when the settings close.
- "Play it" fades the settings out while the alert shows, since the totem pop is drawn under a screen; a click or key brings them back.
- Text rows turn into a text field on click or Enter; Enter, Esc, Tab or a click elsewhere ends it. The bold switch stands for a `&l` in front of the title.
- "Sound" walks through 14 picked sounds and plays each; "sound id" takes any other.
- Your own alerts have the chat text, match type, a test line with its result, wait and "remove it" (asks once more). Built-in ones have "start over".
- A share code of a built-in alert changes that alert when pasted; any other code adds an alert.

## Old triggers

`Alerts.migrate()`, once (`alertsMigrated`), after a copy to `triggers.before-alerts.json`: a trigger made from an old preset goes into the built-in alert for the same thing. Its look moves over if it was edited, the alert ends up on. Untouched ones are dropped. Edited pet drop and rare catch triggers, and everything with a pattern of its own, stay under "made by you". The old rare drops switches (`dropTitleOff`, `dropPopOff`, `dropSoundOff`) switch off the same part of the new alerts.

## Timing (2026-10-28)

luna found triggers late and plain next to skyblock mods. Before, every trigger waited 250 ms (plus up to a tick), then faded in from invisible over 0.3 s, and a second title waited for the first to end.

- **Fires on the line.** Title, sound and totem start inside the chat callback for the first matching line. The cooldown works as before.
- **Merge in place.** More lines of the same trigger within 250 ms of that first line change the title already on screen ("quests 3 & 5", `{matches}`, `{s}`). No second sound or pop, and the title's timer keeps running. `{count}` counts firings.
- **Same trigger stacks.** The newest title sits at the trigger's height, older ones slide up one place (title, subtitle and a 4 px gap; 150 ms ease-out). Each keeps its own timer, at most 3.
- **Different alert replaces.** It clears the screen and shows alone (luna: "if its two different ones then just show the later one"). There is no queue.
- **Entrance.** Every animation starts at 40% opacity and reaches full over the fade-in. POP starts at 70% size and settles with a small overshoot. Total time is still in + stay + out.

## Totem item lookup

`TotemPop.show(spec)` gets the totem field after placeholders are filled:

1. An item id gives that item (nothing typed gives the totem). `pet:<type>` and `shard:<climate>` give a head from `PetHeads`.
2. Anything else is an item name, like `{item}` in the rare catch alerts. Name key: `Matcher.normalize`, lowercase, letters and digits only. Then:
   1. a stack with that name in the inventory: a copy (count 1), so the server pack draws the real thing (rare items are vanilla items with `custom_model_data`; Bigfoot Tooth is a stick with cmd 2.0);
   2. else a remembered look (`ItemLooks`, setting `itemLooks`: the item plus `item_model`, `custom_model_data`, `profile`, `dyed_color`, `enchantment_glint_override`, as ItemStack json). Learned in the `PetHeads` slot pass every 20 ticks from items whose custom_data has a `type` other than `pet` (fish have none). The first stack of a name in a pass wins, so two looks of one name don't save every second;
   3. else wait up to 2 s, checking the inventory every tick (`TotemPop.tick`), and pop when it lands. A newer pop replaces a waiting one;
   4. else a name ending in " shard" gives that shard's head, anything else the totem.

## Chat colours

`title.chatColors` (switch "chat colours" under title): captured words keep the colour the chat line gave them. Off for triggers saved before it, on in every built-in alert.

- `TriggerEngine.lineColors` reads each character's colour from the Text and maps it through `Matcher.normalize` (glyphs dropped, spaces collapsed). `Matcher.Result.spans` says where each capture sits.
- `fill` writes a coloured capture as `&#RRGGBB` runs, then puts back the colour and formatting from before the placeholder (`RichText.codesAtEnd`). This is needed because a colour code resets bold in `RichText`, like vanilla. `{x.lower}` keeps the colours.
- Only colour is taken, not bold. The totem item and everything outside the title get plain values. Lines without colours (the Compendium's own line) stay plain.

## Gotchas

- Fabric runs `ALLOW_GAME` (ours) before `MODIFY_GAME` (foecollab's), so alerts see the server's own text and colours. The game log shows the line after foecollab, with `[COMMON]` where the server sends a rarity glyph.
- Lines hidden by an alert ("hide chat line") are not in the game log.
- Other players' drops come as `! [n] name » PET DROP! ...` or `[n] name » RARE CATCH! ...`, and whispers as `✉ To name » ...`. Hence the `^` and `Alerts.START`: glyphs may come before a line, a name may not.
- FOE+ has titles of its own for some of these, see `dev/foe-plus.md`.
- Tests can't make ItemStacks (registries need Fabric's loader), so the lookup order is tested with names (`TotemPop.source`, `fallback`). `TriggerEngine.assumeFishOnMc` stands in for the server, and `forgetFires()` clears cooldowns between tests.

## Tests

`AlertsTest` (every alert answers to its sample and only that one, other players' lines, parts switched off, saving, share codes, the move of old triggers, pet rating), `AlertWatchTest` (each made line once, clocks, bait and slots, chat lines on join to titles 3 s apart), `AlertsPageIntegrationTest` (the page's list, edits through its rows, making and deleting), `AlertLooksTest` (real log lines), `TriggerEngineTest` (fires at once, merge in place, cooldown, hide), `TitleOverlayTest`, `TotemPopTest`, `TotemPopSpinIntegrationTest`, `TriggerColorsTest`, `PetRatingTest`, `TriggerIntegrationTest` (log lines through the engine).

Not run in game yet: the whole page, "play it", and all alerts that come from `AlertWatch`. Not seen in a log: how `activeBait` holds its `counter`, a crew mission line of your own crew, a bigfoot item line. Also still to see: the shard, bottle or capsule in the pop, a stack of titles, the pet's percent at the end of its title, the quest pet title.
