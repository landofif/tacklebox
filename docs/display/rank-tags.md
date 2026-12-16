# Short rank tags

Setting `shortRankTags` (world > nametags > "short rank tags"), on by default. Asked for by luna on 2026-12-16, after the server added many admiral tag colours. `display/RankTags`, hooked into `mixin/TextRendererMixin` next to word swaps, so it works wherever the game draws text: chat, tab list, nametags, scoreboard, tooltips.

## What it does

Each rank tag the server draws (a 45 pixel wide glyph like ADMIRAL or CAPTAIN) is drawn as a 9 pixel box with one letter, and the text after it moves left. Only what you see changes; chat lines, filters and copies keep the server's glyphs.

| Glyph | Rank | Letter |
|---|---|---|
| `U+F021` | owner | O |
| `U+F022` | admin | A |
| `U+F023` | manager | M |
| `U+F024` | staff | S |
| `U+F025` | helper | H |
| `U+F026` | designer | D |
| `U+F027` | builder | B |
| `U+F028` | admiral (old one-colour tag) | A |
| `U+F029` | captain | C |
| `U+F030` | mariner | M |
| `U+F031` | sailor | S |
| `U+F032` | angler | A |
| `U+F066` | media | M |
| `U+F075` | donor | D |
| `U+F088` | community manager | C |
| `U+F218` | social media | S |

Box colours are the server's own (top row and body colour of each `rank_icons/prefix_*.png` in its pack). Fish tags (rarity, variant) are not touched.

**Admiral colours.** Since December 2026 an admiral tag in chat is 45 one-pixel columns `U+F210`, each followed by the step back `U+EEE1` and tinted in its own colour, then `U+EEE6 EEE4 EEE3 EEE1` (-45) and the word `U+F209` (white "ADMIRAL", tinted too). The colours are the player's own choice (`/stats` > Admiral Colors). The short tag takes 9 of the 45 column colours, evenly spread with the first and last included, and tints the letter in the word's colour, so any colour choice shows without a list. Columns without the word after them are left alone.

## FOE+

FOE+ (`chatShortRarityBadges`, `cleanTabListTags`) moves the same glyphs into its own font `fishonmcextras:tags` when a chat line arrives. Tacklebox reads tags in that font too, so its own short tags show with FOE+ on. FOE+ turns an admiral's columns into one tinted box (`U+E930`, `U+E932`, `U+E931`), so with FOE+ on an admiral shows one colour; switch FOE+'s short badges off to see the gradient. FOECollab's `foecollab:tags` font is not read (`dev/drop-foecollab.md`).

## Font

`assets/tacklebox/font/tags.json`, pictures in `textures/font/tags/` (drawn for tacklebox, not taken from any mod): `U+E000` box body and `U+E001` its top row (white, tinted), `U+E002` a 1x7 grey column (188 on top, 163 below, like the server's column, so the server's tint colours look the same), `U+E100`-`U+E119` letters A to Z (5x5, white with a faint shadow), spaces `U+E010` -10, `U+E011` -1, `U+E012` -9, `U+E013` +1. A box is body, -10, top, -10, letter, +1; an admiral is 9 times column and -1, then -9, letter, +1. Both are 10 pixels wide.

## Notes

- `TextRenderer.getWidth(StringVisitable)` (the tab list's column width) is measured as drawn. Chat wraps lines on the server's text, so a long line may still wrap where the full tag would have ended.
- Credit: the one letter box idea comes from FOECollab and FOE+ (`credits.md`); no code or art from them.
- Tests: `RankTagsTest`, `RankTagsIntegrationTest` (the font's glyph widths, every tag 10 pixels wide).
- Not run in game yet: check chat, the tab list and nametags, an admiral with a gradient, and the same with FOE+ on.
