# Tackle shop marks

A see-through green square fills the slot behind every tackle shop item you have not bought yet (2026-12-29, asked for by luna). Setting `tackleShopMarks`, "tackle shop marks" under menus > chest menus, on by default. Display only.

- `menu/TackleShop`: the menu is found by its name (`Glyphs.menuName`, "tackle shop"). An item counts as not bought when its lore has a `Price:` line and no `item purchased!` line, so the close button is never marked. Item layout: `fishonmc-research.md`, section 8.
- `HandledScreenMixin.tackleShopMarks` fills 16x16 per slot at the start of `drawSlots`, so the items are drawn on top.

Tests: `menu/TackleShopTest`, `TackleShopIntegrationTest`.

Not run in game yet. The dump it was built from had only bought items, so what an item you have not bought says is a guess. If nothing turns green after a restock, take an F8 dump of the shop then.
