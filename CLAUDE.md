@AGENTS.md

## Claude Code

The project rules live in `AGENTS.md`, imported above, so every coding agent reads the same text. This file holds only what applies to Claude Code alone.

- A correction from the author that is a project rule becomes a line in `AGENTS.md`, proposed in the same pull request. Auto memory stays on one machine; `AGENTS.md` reaches every session and every tool.
- A local session in the repo can build: run `./gradlew build` before you open the pull request. A session on the web cannot, and reports "Not built".
- Personal preferences stay out of the repo. They live in `CLAUDE.local.md` in the repo root, which git ignores, or in `~/.claude/CLAUDE.md` for every project on the machine.
