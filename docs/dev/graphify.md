# graphify

[graphify](https://github.com/Graphify-Labs/graphify) turns the repo into a knowledge graph you can query. The skill lives in `.claude/skills/graphify/`, so every Claude session that clones the repo has it, cloud threads included.

## Use

- Type `/graphify .` to build the graph. Output goes to `graphify-out/` (git-ignored). Code is parsed locally with tree-sitter; docs use the session's own model.
- Then `graphify query "<question>"`, `graphify path A B`, `graphify explain X`, `graphify callers NAME`.
- The skill installs the `graphify` CLI itself (`uv tool install graphifyy`) when it is missing, so a fresh cloud container needs no setup.

## Kept out on purpose

- The skill only runs when you type `/graphify` (`disable-model-invocation: true` in its SKILL.md). Its own description would make Claude start it for any codebase question, which skips the docs-first rule in `CLAUDE.md`.
- No hooks: `graphify install --project` also writes `.claude/settings.json` hooks that steer Read and Grep to the graph, and adds graph rules to `CLAUDE.md`. Both were removed.

## Update

Reinstall with `graphify install --project` in the repo root (CLI version 0.9.130 at the time of writing), then undo the same three things: delete `.claude/settings.json` and `.claude/CLAUDE.md`, revert `CLAUDE.md`, and put `disable-model-invocation: true` back in the SKILL.md front matter.
