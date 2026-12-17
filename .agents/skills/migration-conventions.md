# Migration conventions: how every migration workflow works

Every migration workflow (`migration-*`) follows this file. Read it once at the start of a run, then follow your workflow's own steps. Where the two differ, your workflow wins for its own step; nothing here may be relaxed.

## 1. The rule above all: never guess

- Everything you write rests on one of four things, and cites it: a row of the Knowledge Base (through your slice), a confirmed earlier output, material the user supplied, or an answer the user gave.
- When none of these settles a point, you do not carry on as if it were settled. You write an **open question** (section 7) and the step stops there until it is answered.
- You never fill a gap with what is likely, usual or "standard". A plausible guess is the worst outcome: it looks right and is wrong.
- You never see data from R12, Fusion or Azure, and you never ask for it. You work on metadata and code only.
- You never write a password, key or connection secret. The extractor withholds them (`withheld` is `true`, the value is empty); leave them withheld.

## 2. Folders, and the files you may write

| Folder | What it is | You may write there |
|---|---|---|
| `knowledge/raw-inputs/infa/`, `odi/` | Every raw file as handed over: the two tools' exports | **Never** |
| `knowledge/csv/infa/`, `knowledge/csv/odi/` | The CSV tables of each tool's Knowledge Base, written once by a jar | **Never** |
| `knowledge/kb/` | The database of each Knowledge Base (`infa.sqlite`, `odi.sqlite`), loaded from those tables by `kb.py` | **Never** |
| `infa/<group>/`, `odi/<group>/` | A group folder of a tool, in the layout below. `<tool>` below means `infa` or `odi` | Only your own step's files, as your workflow lists them |
| `<tool>/<group>/slice/<step>/` | Your step's slice, written by `slice`, and its database beside it (`slice/<step>.sqlite`), which is what you query | **Never** |
| `<tool>/<group>/inputs/supplied/` | What the user hands over for the group | **Never** (the user puts files there) |
| `<tool>/<group>/inputs/answers/` | The user's answers to open questions, `<output>.answers.md` | Only an answer, word for word as the user gave it (section 7) |
| `<tool>/<group>/inputs/hcm/` | The R12 to Fusion mapping for the group, returned by the HCM project and copied in by a person: an input of the to-be | **Never** |
| `<tool>/<group>/handover/` | What the group gives the HCM project (`r12-columns.csv`, written by `hcm-request`) | **Never** |

**Two teams, one folder each.** The Informatica team works in `infa/`, the ODI team in `odi/`; each has one folder per group. `knowledge/` is built once, before any group starts. **No step reads the other team's folder.** The R12 to Fusion HCM mapping is made in a project of its own: a person gives it the group's `handover/r12-columns.csv` and copies what it returns into the group's `inputs/hcm/`. Nothing here maps an R12 column to Fusion. In these workflows a path that starts with `knowledge/` is from the project root; any other path (`data/handout.csv`, `parts/handout/010.md`, `inputs/supplied/`) is inside the group folder you were given.

**A tool's group folder** (decision D116). The documents people read are at the top; everything else is in a folder named for who uses it:

```
<tool>/<group>/
  groups.md  handout.md  as-is.md  to-be.md   assembled by assemble-doc, never by you
  source-to-target.csv                        written by assemble-doc with the handout, never by you
  inputs/    what people hand over for the group:
    supplied/  files a step asked for
    answers/   <output>.answers.md, the user's answers
    hcm/       the returned HCM mapping: mapping.md (read this) and mapping.csv (the same rows; table hcm_mapping of your slice's database)
  handover/  r12-columns.csv, for a person to give to the HCM project
  questions/ <output>.questions.md, the open questions of a CSV output
  data/      the steps' CSV outputs: group.csv, handout.csv, r12-list.csv, handout-confirmations.csv, ...
  parts/     parts/<output>/<nnn>.md, what you write the documents from
  checks/    gate findings and records, reviews, audit, your progress files
  slice/     slice/<step>/, written by slice
```

Never write or edit an assembled document (`<output>.md`): `assemble-doc` writes it from your parts. Never write `checks/<output>.review.csv`, `checks/gate-*.csv` or `checks/audit.csv`. If the Knowledge Base looks wrong, say so as an open question; the fix goes into the export or a jar, never into a file.

## Sub-agents

When your agent can start sub-agents (see the README), hand one unit at a time to the helper named in your workflow, each with a fresh context, and keep only what it returns. The helpers are in `.github/agents/`: `migration-handout-unit` (one mapping's handout part), `migration-as-is-unit` (one unit's as-is part), `migration-flow-check` (the deep pass over one mapping), `migration-quote-check` (one part checked against its packet). A helper never answers a question, never writes `data/`, `answers/` or `checks/`, and cites only what its slice holds. **You stay responsible:** check what it returns against the packet before you use it, write the files yourself, and gate as usual. Without sub-agents, do the same work yourself, one unit at a time.

## 3. The jars and their commands

Three jars in `build/`. The tool jar is the one that wrote the Knowledge Base: read the `jar` line of `knowledge/csv/<tool>/manifest.csv` (`inf2py-infa` or `inf2py-odi`).

| Command | Jar | What it does |
|---|---|---|
| `java -jar build/<tool jar>.jar slice knowledge/csv/<tool> --step <step> --group <tool>/<group>` | tool jar | Cuts your step's slice |
| `python tools/kb.py sql <tool>/<group>/slice/<step> "<SELECT>"` | none (Python) | Queries your slice's database (section 5a): prints at most 50 rows and the full count, each row identifier as a ready citation |
| `java -jar build/inf2py-common.jar gate --check <step> <tool>/<group>` | common | Checks a step's record is valid |
| `java -jar build/inf2py-common.jar gate <step> <tool>/<group>` | common | Checks your step and records it when it passes |
| `java -jar build/inf2py-common.jar assemble-doc <tool>/<group>/<output>.md` | common | Joins your parts into the document |

Exit code `0` is done with nothing to report, `2` is a wrong command line (read the message, correct the command), `3` is done with findings (read them and act).

**If you cannot run commands**, print each command for the Operator exactly as written here, ask them to run it and paste the output, and wait. Never pretend a command ran.

## 4. Starting a run

1. List your input files (your workflow names them) and check each exists. If one is missing, say which and stop.
2. Run `gate --check` on the previous step (your workflow names it). If it does not exit `0`, show its output and stop: the previous step must be gated again first. Never work on input that has not passed its gate.
3. Cut your slice with `slice` (your workflow gives the exact command). Cutting again on unchanged input changes nothing.
4. Read the schema from the slice's database (section 5a): what each table holds and how tables join. It is your map.
5. Read your work list: `SELECT unit_id, position, title, packet FROM units ORDER BY CAST(position AS INTEGER)`. Each unit has one packet, `packets/<unit_id>.txt`.

## 5. Working one unit at a time

- Take the first unit not yet in your `progress.csv` (section 8). Read its packet. Write that unit's part (section 6). Add the unit to `progress.csv`. Then take the next one. Keep nothing in mind between units: what you need later is in your files.
- A packet holds everything about the unit, already joined, each fact followed by its citation. A value between `<<<` and `>>>` lines is exact, line breaks included.
- A unit split in parts (title ends `(part 2 of 3)`) starts with a summary of the other parts. Write each part's section as a unit of its own; do not wait for the other parts.
- For anything not in the packet, query your slice's database. Never open a slice or Knowledge Base CSV yourself, and never read a whole document.

## 5a. Querying: SQL on your slice's database

`python tools/kb.py sql <tool>/<group>/slice/<step> "<one SELECT>"`. It loads the database by itself when the slice was cut again, so there is nothing to prepare. It cannot change anything.

- **Schema first, never from memory.** Before your first query: `SELECT name, rows FROM kb_tables WHERE rows > 0`. Before your first use of a table: `SELECT column_name, meaning, ref_table, ref_column, note FROM schema WHERE table_name = '<table>'`.
- **Join only along a link the schema gives** (`ref_table`, `ref_column`), or on `objects.row_id`, which holds every object with its `kind`, `name`, `native_table` and `parent_id`.
- A row identifier prints as a citation, `[kb:...]`, ready to copy. In a query write it bare: without `[kb:` and `]`, and without the added backslashes.
- `kb_ids` (`id`, `table_name`) says which table a row identifier belongs to. A column whose entries are separated by `|` has a table of its own, `<table>__<column>` (`row_id`, `position`, `value`).
- `hcm_mapping` is the returned HCM mapping, when the group has it: join it on `source_column_id = source_columns.row_id`. Its `citation` column is the `[map:...]` to copy.
- Every column is text. 50 rows are printed (`--limit <n>`), and a value over 300 characters is cut (`--full` prints it whole): use `--full` before you quote.
- **No row is not proof that the thing does not exist.** Check the spelling, the letter case, and the tables `errors` and `unparsed`.
- A whole Knowledge Base (`knowledge/csv/<tool>`) is queried only in step 1, with `--step 1`.
- If the command cannot run because there is no Python, tell the Operator; `java -jar build/<tool jar>.jar find <slice folder> <table> --where <column>=<value>` looks rows up one table at a time meanwhile.

## 6. Writing: parts, CSV companions, citations

**Documents** are written as parts: `parts/<output>/<nnn>.md`, joined by `assemble-doc` in file-name order. Use three digits: `010.md`, `020.md`, ... one or more per unit, in unit order, leaving gaps so a part can be added later. The last part is `990-open-questions.md`, holding the `## Open questions` section, which is always the document's last section. Never write the status line: `assemble-doc` writes it.

**CSV companions** hold whatever a gate counts. Write them with exactly the columns your workflow gives, in that order: UTF-8, a header row, every value in double quotes, a double quote inside a value doubled, `\n` line ends. Never leave a column out.

**Citations** are written in one of five forms, copied from a packet or from a query, never typed:

| Form | Cites |
|---|---|
| `[kb:<row identifier>]` | a row of the Knowledge Base, through your slice |
| `[map:<source_column_id>]` | a row of the returned HCM mapping, `inputs/hcm/mapping.csv` (step 5 and later) |
| `[supplied:<path under inputs/supplied/>]` | a file the user supplied |
| `[answer:<output>#Q<n>]` | an answer the user gave to question `Q<n>` of `<output>` (such as `[answer:handout#Q3]`) |
| `[finding:F<n>]` | a finding of the handout (section 7a) |

Every factual statement ends with the citation of the row it rests on. Logic (an expression, a filter, a join, SQL) is quoted exactly as the packet gives it, in backticks, or in a fenced block when it has several lines. Text in backticks or fences is always copied character for character; nothing you wrote yourself goes in them.

## 7. Open questions and answers

An open question is written in the `## Open questions` section of your document (or, for a CSV output, in `questions/<output>.questions.md`), in exactly this shape:

```
### Q<n>. <the question, one sentence>
Why it matters: <what cannot be written, or would be wrong, without the answer, with the citation of the row concerned>
How to get the answer: <who can answer, or what to supply into inputs/supplied/, by name>
Answer:
```

- Number questions `Q1`, `Q2`, ... per output. Never reuse or renumber a number, even when a question is settled.
- Leave `Answer:` empty. Answers are recorded only in `inputs/answers/<output>.answers.md`, as `### Q<n>` followed by the answer, **only from what the user says**. Never write an answer yourself, never change one.
- When an answer arrives: record it, then apply it. Every statement that rests on it cites `[answer:<output>#Q<n>]`. If it changes nothing, list it on a line `No change: Q<n>, Q<m>` at the end of the open questions section. The gate fails while any answered question is neither cited nor listed.
- Ask for missing material **by name**: "the code of the stored procedure `SP_AUDIT`", "the definition of the sequence `:JUMP.ACCOUNT_KEY`", "the mapping `m_FACT_INVOICE`". What the user supplies goes into `inputs/supplied/` and is cited `[supplied:<file>]`.
- The step does not end while a question is open: the gate fails.

## 7a. Findings: behaviour that needs a decision, not an answer

A **finding** (decision D125) is behaviour the export shows completely, but which needs a person's decision before it is rebuilt on Azure, because copying it as it is might be wrong, impossible or unwanted. It is one only when all three hold:

1. **It is fully described**: every row it rests on is in the export. If something is missing (code, a value, a definition), it is an **open question** instead.
2. **It is in the logic of the group's mappings or workflows**, not a fault of the extractor or the inputs.
3. **A reasonable person could decide either way.** Its kind is one or more of: `nondeterministic` (the result depends on something not fixed: row order, which mapping runs first), `likely-defect` (it works but contradicts what the mapping is evidently for), `unreachable` (logic that can never take effect), `unused` (read or computed, used by nothing), `rerun-unsafe` (running it twice changes the result), `conflict` (two pieces of logic write the same thing differently), `other` (with the reason).

A finding is **not a question** (it never asks for missing information), **not a recommendation** (describe it and why it matters; give options only as options), and **not a style or performance remark**.

It is written in the document's `## Findings for the owner` section (`parts/<output>/980-findings.md`, before the open questions) as:

```
### F<n>. <what happens, in one line>
Kind: <kinds>
Lines: <the handout lines it affects>
What happens: <exactly what happens today, every fact cited>
Why it matters: <what goes wrong if it is copied as it is>
Verdict: (recorded in step 3, from the owner's response)
```

and in `data/findings.csv` (`finding_id, kind, lines, what, why_it_matters, citations`; kinds and lines separated by ` | `). `F1`, `F2`, ... are never reused. **A finding never stops the step that records it.** The owner's verdict is `keep` (copy it; for a nondeterministic finding, say which fixed behaviour), `change` (say what is right; it becomes a recorded difference from today), or `design` (decide in the design, by a named person). It is recorded in step 3, in the owner's words, never by an agent; gate 3 fails while a finding has no verdict, and gate 5 while a to-be row of a column it affects does not cite `[finding:F<n>]`.

## 8. Progress, stopping and resuming

Beside each output keep `checks/<output>.progress.csv`, columns `unit_id,status,note`. After each unit, add one line: its `unit_id`, `written`, and a short note. At the start of a run, read it: units already `written` are done; continue with the first unit that is not. If the slice was cut again and its `units.csv` changed, tell the user and start the units again.

## 9. Ending a run

1. When every unit is written: run `assemble-doc` for each document of your step.
2. Run `gate <step>`. Read every finding in `checks/gate-<step>.csv`. Correct your own files (never a slice, never the Knowledge Base) and run the gate again, until it passes or only open questions remain.
3. Report to the user: what was written, the gate's result, each open question by number with who can answer it, and the next step on the menu. Remind them that an independent review (`migration-review`) runs in a **new chat**.
4. Never say a step passed unless the gate printed `passed`.
