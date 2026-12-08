# Build rules for every story

These rules apply to whoever builds a story in this project. The epics file says what to build; this file says how to work.

## Read first

1. The story in `Documents/planning-artifacts/epics.md`.
2. The architecture spine, `Documents/planning-artifacts/architecture/architecture-POC-Inf2PySpark-2026-11-26/ARCHITECTURE-SPINE.md` (AD-1 to AD-22).
3. The code already in `src/`, so you follow the patterns that exist.
4. `build-report.md` beside this file: the decisions taken so far (D-numbers) bind later stories unless Kamal changes them.

## Hard limits

- Java language level 11. Only `java.base` and `java.xml`. No Maven, Gradle, JUnit or any downloaded library. Compile with `--release 11`.
- Build and test only through `./build.sh` (keep `build.cmd` in step with it).
- Do not edit `knowledge/estates/`, `_bmad/`, `.claude/skills/bmad-*`, `.agents/skills/bmad-*` or `.github/agents/bmad-*`.
- Do not delete or weaken a test to make the build pass. If a test is wrong, fix it and say why in the build report.
- Build output only under `build/`; Knowledge Base output only under `knowledge/kb/` or `build/`.
- Never write a credential or secret to any file.
- Do not commit unless Kamal asks.

## Schema

Every table is declared once in the code, with a description, what one row means, its key and layer, and every column with a plain meaning and, where it refers to another table, the target table and column. `schema_tables.csv` and `schema.csv` are generated from those declarations (AD-10). A test fails on an empty meaning or a reference that does not resolve.

## When a story is finished

1. `./build.sh` passes, every test passing.
2. The build report has the story's section: what was built, each acceptance criterion and what proves it, the tests and edge cases run, the decisions (D-numbers) and open points (O-numbers).
3. The raw output of the edge cases is in `test-logs/story-<n>.log`.
4. `sprint-status.yaml` is updated: `done` when every criterion is proved; `review` when a criterion needs Kamal (Stories 1.9 and 2.5 need his confirmation).
