# Archive: the first plan and build, 2026-11-26 to 2026-12-08

Kept for reference. These documents are **not current**. The project was rebooted on 2026-12-16; the current plan is in `Documents/planning-artifacts/`.

What changed, in one line each:

- The R12 to Fusion HCM mapping (step 4) moved out to its own project. Its result is an input of the to-be.
- Agents query one SQLite database per Knowledge Base and per slice, not the CSV files.
- Python 3.8+ (standard library only) is now needed beside Java, for `tools/kb.py`.

What did not change: the two extractors, slices and packets, the gates, the no-guessing rule, and the numbers of requirements (FR), architecture rules (AD) and build decisions (D) that code comments refer to. Build decisions D1 to D136 are in `implementation-artifacts/build-report.md`.

The code and files of the HCM step (its skill, its jar commands, `hcm/`, `knowledge/estates/hcm/`) are in git at commit `d3ccc4f`.
