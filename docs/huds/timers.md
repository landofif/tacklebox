# Shop clocks

When the tackle shop restocks and the cosmetic store resets. The titles for them (luna, 2026-11-15) are built-in alerts since 2026-12-24, with one more five minutes before a restock (`display/alerts.md`). The hud with the countdowns and votes that came with them was removed on 2026-12-24, FOE+ has one (`dev/foe-plus.md`).

Credit: the idea and the cosmetic store fact come from FOE+ (`itshaxr/FOE-Plus`, `StoreTimerHandler`), which builds on FOE-R (DannyPX) and FOECollab (Kimberlyow). No code was copied.

## Key files

- `hud/Timers`: pure (the tests run it). The two clocks, the restock line's pattern, the cosmetic reset title.
- `hud/AlertWatch` asks it twice a second; `trigger/Alerts` has the restock line.

## How it works

- Tackle shop: restocks on a fixed grid, every 4 hours at 23, 3, 7, 11, 15, 19 UTC. All 52 `TACKLE SHOP » » Tackle items restocked! Check the Fish Pro Shop to see your selection.` lines in luna's logs (2026-10-07 to 11-14) are within 12 seconds after a grid time, through the EU clock change (10-25) and the US one (11-01).
- Tackle shop title: shown when the restock line comes in chat (the server's own announcement), not from the clock.
- Cosmetic store title: resets at midnight UTC. There is no chat line for it, so it comes from the clock: the first tick after joining only remembers the last midnight, a later midnight gives one title.

## Gotchas

- The restock line has `» »` twice; a player quoting it has `name »` in front and does not match.

## Tests

`hud/TimersTest` (grid against logged restock times, midnight, title once and not on join, chat lines), `TimersIntegrationTest` (log lines through `Matcher.normalize`).

Not run in game yet: both titles. Not verified at all (from FOE+ only): the cosmetic store reset time.
