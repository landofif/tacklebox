# Command aliases

Typing `/sb 5` sends `/sellall bait 5` when an alias `sb` → `sellall bait` exists (2026-10-18, asked for by luna).

- Files: `input/CommandAliases` (entry, `expand`, the `ClientSendMessageEvents.MODIFY_COMMAND` hook), `screen/AliasScreen` (editor, "command aliases" link on the tools page of the settings), setting `aliases` (sanitized in `TackleboxSettings`).
- Only the first word is compared (case-insensitive, slashes in the editor ignored); the rest of the line is appended. One pass: an alias never expands another. Disabled or half-empty rows do nothing.
- An alias wins over a server or vanilla command of the same name. The hook also sees commands sent by key commands.
- Tab completion (2026-12-24): aliases are in chat's command suggestions, so `/s` + tab offers `/sb`, and `/sb ` offers what `/sellall bait ` would (the server's own suggestions too). `mixin/ChatInputSuggestorMixin` hands chat a copy of the command tree with the aliases added (`input/AliasCompletion`). The copy is made on each keystroke from the current settings, so edits need no rejoin. It asks the real command for its suggestions and shifts their positions back. An alias hides a real command of the same name there too.
- It only rewrites a command the player sends; it sends nothing itself, so the no-automation rule is not touched.
- Tests: `CommandAliasesTest`, `AliasCompletionTest`, `CommandAliasIntegrationTest`. Not run in game yet: check the tab completion, including a command whose suggestions come from the server, and check that the hook fires for typed commands and that it beats a client command of the same name.
