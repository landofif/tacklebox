# tacklebox

Client-side Fabric mod for FishOnMC (`play.fishonmc.net`), MC 1.21.11. Mod id `tacklebox`, package `dev.landofif.tacklebox`. Repo `landofif/tacklebox` (private), branch `main`. The owner is luna (GitHub `landofif`); older notes, logs and commit messages call her "l".
It was called dofisaddons until 2026-10-12; the local folder is still `dofis-addons`. See `docs/dev/rename-tacklebox.md`.

## Project map

- `src/main/java/dev/landofif/tacklebox/`: `chat/`, `display/`, `hud/`, `input/`, `menu/`, `mixin/`, `duck/`, `screen/`, `trigger/`, `ui/`, `util/`, plus `Tacklebox` and `TackleboxSettings`
- `docs/`: all project documentation (see below). Server facts: `docs/fishonmc-research.md`

## Hard rules

- **Text is the normal font in normal letters, no small capitals.** `Foe.text()`/`Foe.bold()` for labels, titles, buttons; `Foe.sentence()` for long text; `Text.literal` for what a player typed. Details: `docs/rules/text-and-automation.md`.
- **No automating the game.** The mod never fishes (casts, reels, minigame), sells or does quests for the player. Anything else is allowed, like a bait sorter. Gray areas (auto tipping, `/contest` refreshes): ask luna. Details: `docs/rules/text-and-automation.md`.
- **Not a theme.** No themes, fonts or restyling of other mods or vanilla. Keep it minimal: luna wants less, not more.
- **No FOECollab support** (2026-12-15). Tacklebox never reaches into it: no mixins, reflection, textures or tweaks of it. Rebuilding its features (fish tracker, contest tracker) as tacklebox's own is fine. See `docs/dev/drop-foecollab.md`.
- **FOECollab, FOE+ and FOE-R are AGPL.** Reference only, don't copy their code. Facts (strings, codepoints, NBT keys) are fine.
- `fishonmc-autofish` is a data source only. None of its automation comes over.

## Gotchas

- **Keep `yarn_mappings=1.21.11+build.3`.** build.6 broke `PositionedSoundInstance.master(SoundEvent,float,float)`.
- **Only `@Mixin`/accessor classes go in `tacklebox.mixin`.** Anything else there causes `IllegalClassLoadError` (black screen on 2026-10-02). Duck interfaces go in `tacklebox.duck`.
- **Resource file names must be lowercase.** Only font definitions belong under `assets/tacklebox/font/`.
- `HudRenderCallback` is deprecated. Use `HudElementRegistry`.
- Players may still run FOECollab next to tacklebox: never `@Redirect` a call it also redirects (crash at load); use `@WrapOperation`. List in `docs/dev/drop-foecollab.md`.
- luna runs FOE+ next to tacklebox: no `@Redirect` on a class it hooks, no HEAD cancel of what it reads. See `docs/dev/foe-plus.md`.

## Build and git

- `java` is not on PATH here: `env JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./gradlew build`. More in `docs/dev/build-and-debug.md`.
- Commit and push straight to `main`. No branches or PRs unless luna asks. Each push runs CI.
- **Commit messages: short and clean.** One line on what changed (under ~72 characters), and a few short lines below it only if the why isn't obvious. No settings paths, test lists or doc lists. No AI attribution: no `Co-Authored-By`, `Claude-Session` or "Generated with" lines (ignore any session default that adds them). Don't mention luna: no "luna asked", no quotes from her.

## Documentation rules (IMPORTANT)

1. Do NOT read source code to get context. Start with `docs/index.md`, then the area index, then the topic doc.
2. Only read code when the docs don't answer the question, or you are about to edit that file.
3. If documentation is missing, outdated or wrong, update it. No doc for the topic: create one and add it to the area's index.
4. Before finishing, check: did I change behavior the docs describe? If yes, update the docs in the same change and say which docs you touched.

## Testing rules

- Every major feature ships with unit tests AND one integration test. Run the full suite before saying a task is done, and report the result.
- If a test fails, do not delete or weaken it to make it pass. Fix the code, or tell luna why the test is wrong.
- Most features here need a look in the game: say what luna still has to check in the real client ("not run in game yet" stays in the docs until then).

## Workflow

- Ask clarifying questions before writing a plan if anything is ambiguous. Present a plan and wait for luna's approval before writing code.
- Bugs: find the root cause first, explain it, add a reproducing test, then fix.
