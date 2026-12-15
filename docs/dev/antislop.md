# antislop

The antislop skills (MIT, [miqdadbadjuber/anti-slop](https://github.com/miqdadbadjuber/anti-slop) v4.1.1, commit 823aa67) are copied into `.claude/skills/` so cloud Claude sessions have `/antislop` too. On luna's computer the same skills come from the antislop plugin.

- `antislop` is the core; `antislop-code`, `-copywriting`, `-human`, `-layoutmobile`, `-ui` and `-pixel` load with it. Their descriptions make Claude load them on its own for UI, copy and comment work, like the plugin does.
- The plugin's `antislop-contrast` MCP server is not set up here. `antislop-human` falls back to `python3 contrast-check.py FG BG` in its folder, which needs only the standard library.
- `antislop-pixel` scripts need playwright, pillow, numpy, scipy and ffmpeg (see its `requirements.txt`).
- `LICENSE` in `.claude/skills/antislop/` is the upstream MIT license; keep it.

## Update

Clone the repo at the new tag, copy its `skills/*` over `.claude/skills/` and the `LICENSE` into `.claude/skills/antislop/`, then update the version and commit above.
