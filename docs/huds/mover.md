# Hud mover

- Tacklebox's own hud mover (2026-10-30; before that the boxes sat in foecollab's mover). `hud/HudMover`, a screen with no dimming. Opened by `/tacklebox move`, the "move huds" settings link and the "move huds", "move chat" and "move boxes" buttons (bobber, chat, chat box screens). Settings are saved when it opens and when it closes.
- Boxes: the vanilla chat, quests left, boosts, cryptids, inventory, slots left, now playing, server hud, bobber timer, bite, every chat box that is on. Drag moves, right click puts one back, scroll resizes (shift + scroll: chat box width), the chat and chat boxes have edge handles for width, closed and open height. Positions: `positions.md`.
- While the mover is open the mods huds skip their normal draw (`HudMover.isMover` in `Tacklebox`), so each shows once.
- Outlines are thin, in the accent while hovered.
- Not seen in game yet.

## Shared by the text huds

- **Scale**: scrolling a hud in the mover resizes it (`Foe.scaled`, 50 to 300 percent, settings `questsScale`, `boostsScale`, `nowPlayingScale`, `cryptidScale`; the server hud has its own `serverHudScale`). Right click resets.
- **Alignment**: every text hud has a `*Align` setting (`questsAlign`, `boostsAlign`, `cryptidAlign`, `nowPlayingAlign`, `serverHudAlign`), a `TackleboxSettings.HudAlign` (left, centre, right; default left), a cycle row under the hud's toggle. `HudAlign.x(from, span, w)` gives the left edge, `Foe.title(..., boxW, align, ...)` lines up the heading. Quests and boosts: left keeps labels left and values in a right column; centre and right move each `label  value` row as one piece. Now playing: heading and text next to the art. Server hud: the title line stays centred.
- **Headings** (2026-11-17): every hud's title is off by default (luna: "remove those titles by default"), with a switch under the hud's toggle: `nowPlayingHeading`, `questsHeading`, `boostsHeading` ("active"), `cryptidHeading` and `HudSpot.heading` (slots left's "inventory"). Off moves the rows up 16 px and the mover box gets shorter. A saved value is kept. Tests: `HudHeadingsTest`, `HudHeadingsIntegrationTest`.
- **`hud/TextHud` and `hud/HudSpot`**: use these for a new text hud. `TextHud` draws the look (title in the accent while the heading is on, label and value rows with a shadow, no box), `HudSpot` is what such a hud saves (on, pos, scale, align, heading), `HudMover.spot` gives it a mover box. Slots left uses them.

Not run in game yet.
