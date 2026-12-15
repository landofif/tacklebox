# Command buttons around the inventory

Small buttons around your own inventory that each send a command (luna, 2026-12-15: "very minimal and can be disabled and customized ... up to 2 characters as the logo", and "draggable around the inventory but lock into sensible places"). Off by default (`invButtons`). Settings page "inventory", group "command buttons", with "edit buttons" opening `screen/InvButtonScreen`.

- **What a button is** (`input/InvButtons.Entry`, list `invButtonList`, at most 9): a label of one or two characters, shown as typed (not small caps, so symbols and emoji work; an emoji counts as one), a command (a leading slash is dropped), and the spot it sits on. A button with no label or no command is not shown.
- **Where** (`InvButtons.spots`): 16 px squares on an 18 px grid just outside the panel: down the right edge (9), along the top edge over the slot columns (9), down the left edge (9). Never under the bottom edge: that is the vault 1 to 7 row's place. While the recipe book is open (the panel shifts right) the left side is gone; spots off the window are dropped. New buttons fill the right edge from the top.
- **Placing** (`InvButtons.place`): a button keeps its saved spot if it is there and free; otherwise it takes the free spot nearest to where it was. Placed again every frame, so the recipe book opening moves the left ones over for as long as it is open, without changing what is saved.
- **Click and drag** (`screen/InvButtonOverlay`): a left press that moves under 4 px is a click and sends the command once on release (only if the mouse is still on it). One that moves further lifts the button (an empty `Foe.buttonOff` stays at its place, an accent ring marks the spot it will land on) and letting go drops it on the nearest spot; a button already there swaps to the old spot (`InvButtons.drop`). The spots of all shown buttons are then saved. Presses on a button never reach the inventory, so an item on the cursor is not dropped. Right and middle clicks do nothing.
- **Keyboard**: each button is a real widget (`Screens.getButtons`), so Tab reaches it (accent ring) and Enter or Space sends it. The tooltip shows the command and "drag to move".
- **Look**: `Foe.button` (dark see-through, lighter on hover, no border), the label white with shadow. No icons, no frame.
- **Editor**: one row per button: label field (two characters at most), command field, a red ✕. "+ button" (greyed at nine), "reset places" (all back to the right edge) and "done", which saves.
- Rules: like key commands, it only sends what you typed, once per click (`rules/text-and-automation.md`).
- Panel position comes from `mixin/HandledScreenAccessor` (x, y, background size).
- Tests: `input/InvButtonsTest` (labels, commands, spots never below or on the panel, the recipe book and window edge, placing, swaps, click vs drag), `InvButtonsIntegrationTest` (buttons and a drag through a save, old settings get it off, sanitize cuts labels and extra buttons).

Not run in game yet: the look, dragging, whether the potion effects list on the right of the inventory covers the right column (then drag them to the top or left), and the keyboard focus.
