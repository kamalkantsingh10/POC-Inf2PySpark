# Adversarial review: ARCHITECTURE-SPINE.md (POC-Inf2PySpark phase 1)

- **Reviewed:** `ARCHITECTURE-SPINE.md` (draft, 2026-11-26), read against `prd.md` (final, 2026-11-26)
- **Method:** for each hole, two units one level down (stories, commands, agent workflows) that both obey every AD as written but still build things that do not fit together. Each hole names the AD to add or tighten and gives the rule text to use.
- **Severity:** **H** means the pair cannot both work and phase 1 (SM-2) breaks. **M** means it produces rework or silent wrong results. **L** means friction.

---

## Top holes (ranked)

| # | Sev | Units in conflict | Clash | Fix |
| --- | --- | --- | --- | --- |
| 1 | H | `slice` (re-run at each step) vs `gate --check` of the earlier step; group A gate-4 record vs group B `hcm-merge` | A single `slice/` folder and a per-estate `mapping-sheet.csv` are rewritten later, so earlier gate records stop matching their fingerprints | Slices per step; fingerprint scope fixed per step; cross-group files fingerprinted by group rows (AD-14, AD-11) |
| 2 | H | `gate 5` / `gate 7` / `ready` citation check vs AD-3 "common jar never reads a native table" | Most `[kb:]` citations point at native rows, and "every transformation" is native data. The common jar is not allowed to verify either | Add a shared `objects` index table (AD-4) |
| 3 | H | Winston's as-is `Q3` vs Mary's handout `Q3`; `[answer:Q3]` | The citation does not say which output's answers file it means. Numbering inside a document made of parts is not defined | `[answer:<output>#Q<n>]` and numbering per output, assigned at assembly (AD-13, AD-15) |
| 4 | H | Winston (writer of `as-is.md`) vs `assemble-doc` vs the review skill (sets the status line, fixes clear errors) | Three writers of one file. The status edit after the gate passes changes the fingerprint | `assemble-doc` writes the document, the review writes only `.review.csv` and a status file; fix the order of gate and review (AD-2, AD-18) |
| 5 | H | infa extractor story vs odi extractor story vs common-jar gates | AD-4 names the shared tables but not their columns, the identifier of a shared row (it is the same as its native row), or how a hop is identified | Fix the shared-layer column list and the shared row-id kinds in the spine (AD-4, AD-8) |
| 6 | M | `gate 6` (Winston + John) / per-story `gate 7` / `ready` vs `gate 6a` / step 3 | The step-token grammar is not defined. John can start against `gate --check 5` before the design passes. Story 2's record overwrites story 1's | Step tokens `1,2,3,4,5,6-design,6-stories,6a,7-<story>`; `ready` *is* `gate 6a` (AD-14, AD-20) |
| 7 | M | ODI extractor vs infa extractor vs `slice` packet file names on Windows | No qualified-name rule for parentless or global ODI objects, scenario versions, shortcuts, names containing `.`, or letter case. `:` in file names fails on Windows | Per-kind parent chain, escaping, case-exact matching, packet files named by sequence (AD-8, AD-11) |

The full list follows (H1 to H16).

---

## H1 [H]: Fingerprints go stale through no fault of the step (slice re-runs, cross-group files, answers added later)

**Pair A: tool-jar `slice` story vs `gate --check 2` run by Winston at step 5.**
FR-10 says each agent workflow "runs the jar's `slice`... itself". AD-11 says `slice` writes "`units.csv` (the work units *of the step*)". The Structural Seed has **one** `work/<e>/<g>/slice/` folder. Mary runs `slice` for step 2 and gate 2 records the SHA-256 of `slice/units.csv` and `slice/packets/*` (files the step read). Mary then runs `slice` for step 4 (an R12-list slice, FR-9), which rewrites `units.csv` and `packets/`. At step 5, `gate --check 4` passes, but `ready` and `audit` recompute every record of the group (AD-14) and gate-2's fingerprints no longer match. Both units obey AD-11 and AD-14 as written.

**Pair B: group A's gate-4 record vs group B's `hcm-merge`.**
`mapping-sheet.csv` is **one file per estate** (AD-16, FR-18). Gate 4 for group A fingerprints it ("every file the step read and wrote"). Group B's step 4 runs `hcm-merge`, which rewrites the file and adds columns and rows. Group A's `ready` / `audit` now fail with no change to group A. The same applies to `rules/rules.csv` ("a change to a rule re-runs the rows it touched", FR-15), `picks.csv` if it is per estate (H9), and `kb/<estate>/` if the record covers it and the estate is re-extracted with a fixed extractor.

**Pair C: the gate story vs the agent workflow.**
"Every file the step read" is known only to the agent. It reads through `find` and opens `supplied/` files. The gate command has no list of these files. One gate story will fingerprint "the slice plus the outputs", another "every file in the group folder". The second breaks whenever `progress.csv` or `.review.csv` is touched.

**Pair D: `supplied/` changes.** The user drops a corrected procedure into `supplied/` after gate 5 passes. If the record covers only cited supplied files, the new file goes unnoticed and the as-is never uses it. If it covers the whole folder, an unrelated file added for step 7 invalidates gate 5.

**Pair E: an answer recorded after the gate passed.** The Operator answers handout `Q4` at step 6. `handout.answers.md` changes, so every record that covered it (gates 3, 4, 5, 6) fails `--check`. Nothing says whether that is intended (it should be: the answer may change the as-is) or which gates must be re-run.

**Tighten AD-14. Proposed rule text:**

> A gate record covers exactly the files in that step's *gate scope*, declared in code by the step's gate definition and printed in the record: (1) the step's own outputs, including their `.answers.md` and `.review.csv`; (2) the step's slice folder `slice/<step>/`; (3) the gate records of the steps it reads (by their own SHA-256, so a chain is checked one link at a time); (4) every file under `supplied/` cited by the outputs. `progress.csv` files are never in scope. A file shared across groups (`mapping-sheet.csv`, `rules/rules.csv`, `golden/golden.csv`, `picks.csv`) is not fingerprinted as a file. Instead the record holds the SHA-256 of the group's rows of it, serialised with the AD-9 writer and with only the columns that existed at gate time. Knowledge Base tables are fingerprinted by the group's rows in the slice, not by the `kb/` files. Adding an answer to an answers file invalidates the record of the step that owns the output and of every later step. `gate --check` names the first stale step and the files that differ.

**Tighten AD-11:**

> `slice` writes into `work/<e>/<g>/slice/<step>/` and never touches another step's slice folder. `<step>` is a step token (AD-14).

---

## H2 [H]: The common jar must check citations to native rows, but AD-3 forbids it to read native tables

**Pair: `gate 5` story vs AD-3; `gate 7` story vs AD-3; `ready` vs AD-3.**
AD-3 says "The common jar never reads a native table". But:
- FR-24 / AD-14: gates report "every citation of a row ... that does not exist". An as-is cites `[kb:infa-sample::exp::SALES.m_LOAD.EXP_CALC]`, a native transformation row, and an ODI as-is cites KM option rows. These rows are only in native tables.
- FR-19: the as-is "is complete: every transformation, port, filter, lookup and link in the slice is described". These are native objects.
- AD-19: gate 7 checks "every transformation of the group is either cited or listed in the design".
- FR-12: gate 1 fails "when a mapping in the group depends on an object not in the group". The dependencies are native.

The gate-5 story writer reads native tables, which breaks AD-3. The gate-7 story writer obeys AD-3 and checks only shared rows, so it misses transformations. The two gates now disagree on what "exists" means.

**Add to AD-4 (shared layer):**

> The shared layer includes `objects`: one row for every row of every native table, with columns `row_id, kind, native_table, name, parent_id, group_relevant` (`true` when the kind is one the completeness checks count: transformation, port, filter, lookup, link, KM, variable, step). It is the only index the common jar uses to check that a cited row exists, that it is in the group, and that each counted object is covered. Kinds are taken from the kind registry (AD-8). A slice carries the `objects` rows of the group.

**Tighten AD-3:** "...reads only the shared layer, *including `objects`* (AD-4), work files and HCM files."

---

## H3 [H]: `[answer:Q<n>]` cannot be resolved; numbering across outputs and parts is not defined

**Pair A: Mary's handout vs Winston's as-is.** Both raise `Q3`, which is valid because AD-15 says only "Numbers are never reused" (per document, apparently). The to-be cites `[answer:Q3]`. Gate 5 cannot tell whether that means `handout.answers.md` or `as-is.answers.md`. Gates built by different stories will pick different resolutions, for example "the nearest output" or "search all".

**Pair B: an agent writing parts vs `assemble-doc`.** AD-11 makes the agent write one part per unit. Conventions say "a long document is written as parts and joined by `assemble-doc`". Each part was written in its own chat without the other parts in context (NFR-7), so each part's `### Q1` collides with the others. AD-15 puts "Open questions" at the end of the document. Either the parts carry questions and `assemble-doc` renumbers them, which breaks "never reused" and every `[answer:Qn]` already written, or the agent tracks a counter, and no file holds it.

**Pair C: step 3 confirmations vs AD-15.** `handout.answers.md` holds "confirmations and corrections" of each handout *line* (FR-14). A line is not a `Q<n>`, so there is nothing to cite. The shape is undefined.

**Pair D: agent-written CSVs and code.** AD-15 covers documents only. Mary's unsure picks, an ambiguous `r12-list.csv` row and an unclear expression in Amelia's code have no place for an open question. Gate 4 and gate 7 cannot "fail while any open question... has no answer" because there is nowhere to look.

**Tighten AD-13 (citation form) and AD-15. Proposed rule text:**

> `[answer:<output>#Q<n>]`, where `<output>` is the output's file name without extension (`handout`, `as-is`, `stories/s-03`). Question numbers are per output, start at 1, and are allocated from `<output>.questions.csv` (`q, unit_id, part, question`), which the output's agent appends before writing the question. A part writes `### Q<n>` using the allocated number, and `assemble-doc` gathers every part's questions, in number order, into the final Open questions section without renumbering. `<output>.answers.md` contains, for each answered question, `### Q<n>`, then `Answer:` (the user's words, verbatim), `Given by:` and `Date:`. The group owner's confirmation of handout line `L<n>` is recorded as an answer to a question the handout raises for every line (`Q<n>: Is line L<n> correct?`). An agent-written CSV or code file keeps its open questions in `<file>.questions.md` in the same shape, and gates treat it like a document's section.

---

## H4 [H]: Three writers of one document; the status line changes after the gate passes

**Pair A: Winston (writer of `as-is.md`, per the writer table) vs `assemble-doc` (common jar).** If `assemble-doc` joins the parts into `as-is.md`, then `assemble-doc` is a writer of `as-is.md`. If Winston writes the file, `assemble-doc` writes some other file the table does not list. AD-2 is broken either way. The writer table also has no row for parts.

**Pair B: the agent vs the review skill.** AD-18: "Clear errors are corrected" and "the status becomes `Status: reviewed`". The review skill (a new chat, running `bmad-review` with a lens) edits the output, so it is a second writer. The next `assemble-doc` run then overwrites its corrections from the parts.

**Pair C: AD-18 order vs AD-14 fingerprint.** AD-18 says the status becomes reviewed "when the review has no open finding and the gate then passes". The sequence is: the gate passes and writes a record over `as-is.md`, then the review changes line 1, so the record is stale and `gate --check` fails at step 6. Running the gate after the status edit does not settle it, because no gate checks that the status is `reviewed`. Step 6 can start on a draft, which defeats AD-18.

**Pair D: "done" when the Operator answers after the gate passed.** The gate passes only with every question answered. The review then turns "unsettled points" into new open questions (AD-18), so the gate now fails and the output is back to draft. Once the Operator answers, nothing makes the agent re-run so that the text uses the answer. The gate sees the question answered and passes, while the body still says what it said before.

**Tighten AD-2 / writer table, AD-18. Proposed rule text:**

> An agent writes parts only, under `<output>.parts/<nnn>.md` (`nnn` = unit sequence). `assemble-doc` is the only writer of the assembled document and writes it whole from the parts and the questions file. The review skill writes only `<output>.review.csv` and never edits an output. A correction is a finding with action `fix`, and the output's agent applies it to the parts. The review status is not a line in the output. It is the last row of `<output>.review.csv` (`reviewed`, date, gate record SHA-256). The order is fixed: agent writes, `assemble-doc` runs, `gate <step>` passes, the review runs and writes `reviewed` against that gate record's hash. A step is **done** when its gate record is current and its review's last row names that record's hash. `gate --check` fails if the previous step is not done. When an answer is added, the output's agent must re-run every unit whose questions were answered. The gate fails if an answered question is never cited as `[answer:<output>#Q<n>]` and its answers entry has no `No change:` line.

(The visible `Status:` first line can stay as a copy that `assemble-doc` writes from the review CSV. It is then outside the content hash, or `assemble-doc` is re-run before the gate.)

---

## H5 [H]: Shared-layer columns and shared row identifiers are not fixed

**Pair: infa extractor story vs odi extractor story (vs every common-jar story reading the shared layer).**
AD-4 names five tables and describes them in prose. The ER diagram says "at cold start (the code owns the columns from then on)", so whichever extractor is built first sets the columns. Concrete clashes, each AD-compliant:
- `column_lineage` "one row per hop": the infa story writes `hop_no` counting from the target, and the odi story writes `from_id`/`to_id` edges with no order. The gate 5 completeness walk works with one and not the other.
- "the native row it comes from": `native_row_id` vs `source_row_id` vs `native_table`+`native_key`.
- `entities` "complexity counts": separate count columns (`transformations, lookups, expressions, sql_overrides, custom_kms, parameters`) vs one `score`. "Custom KM" has no Informatica meaning, so the infa story drops the column. "Workflows behind it": ODI has packages, scenarios and load plans, so the column is `workflow_ids` in one jar and `package_ids` in the other.
- Multi-valued cells (the mappings behind an entity): `;`-joined, `|`-joined, or one row per pair? AD-9 does not say.
- A target column with no source (FR-4: a constant, a sequence or a variable) needs a reason column. Either `reason` or `kind=constant` with an empty `source_column_id`.

**Identifier clash (AD-8):** "A shared-layer row uses the identifier of the object it describes", so `target_columns.row_id` equals the native target-field row's `row_id`. Then:
- `[kb:<id>]` resolves to two rows. Which table does the gate check?
- `find --id` returns two rows. AD-8 says "Two objects with one identifier are... an `errors.csv` row of kind `duplicate_identifier`", and one story will raise it for every shared row while another will not.
- A `column_lineage` hop and a `group_members` row are not objects, so no identifier rule applies to them.

**Tighten AD-4. Proposed rule text (as a table in the spine, not deferred):**

> Shared-layer columns are fixed here, for both tools: `entities(row_id, target_table_id, name, mapping_ids, orchestration_ids, n_transformations, n_lookups, n_expressions, n_sql_overrides, n_custom_kms, n_parameters, native_row_id)`; `target_columns(row_id, entity_id, name, data_type, native_row_id)`; `source_columns(row_id, r12_key, owner, table_name, column_name, data_type, native_row_id)`; `column_lineage(row_id, target_column_id, hop, from_id, to_id, expression, no_source_reason, native_row_id)`, where `hop` is 1 at the target and increases towards the source; `group_members(row_id, group, member_id, member_kind, reason)`, where `reason` is `chosen` or `depends:<row_id>`; `objects` (H2). A list cell joins ids with ` ` (space), sorted. `orchestration_ids` holds Informatica workflows, or ODI packages, scenarios and load plans. A count that does not apply to the tool is `0`, never empty.

**Tighten AD-8:**

> A shared-layer row has its own kind, prefixed `s-` (`s-ent`, `s-tcol`, `s-scol`, `s-lin`, `s-grp`, `s-obj`). Its qualified name is that of the object it summarises, so `infa-sample::s-tcol::...` sits beside `infa-sample::tgtf::...`. A lineage hop is `<target column qn>.<hop>`. A group member is `<group>.<member qn>`.

**Also fix where `group_members` lives.** AD-4 says it is "written by `slice`", but it is listed as a Knowledge Base table, and `kb/` is written only by `extract` (writer table). State: "`group_members` exists only in `slice/<step>/`; `kb/` has none."

---

## H6 [M]: Step tokens and gate scope per step are undefined (step 3, step 6, step 7 per story, 6a vs `ready`)

- **John's stories vs Winston's design (both step 6).** AD-14 / AD-17: each workflow starts with `gate --check <previous step>`. For John, that previous step is 5, so he can start writing stories before `design.md` has passed anything. Gate 6 then fails on whichever finishes second, or a gate-6 story fingerprints only one of them.
- **Amelia story 1 vs story 2 (step 7).** `gate-7.record.csv` is one file. Story 2's pass overwrites story 1's record. `audit` can no longer prove story 1. If story 2 fails, the gate also leaves no record, so is story 1's record deleted or kept? AD-20 says only "rewrites only its own output files".
- **`ready` vs `gate 6a`.** AD-20 lists `ready` as a command and `gate <step>` as another. The writer table says `readiness.md` is John's and that `gate-<step>.record.csv` is written by `gate`. Amelia runs `gate --check 6a`. Is that the jar half (`ready`), John's verdict, or both? On CONCERNS, starting step 7 "is the decision", but the record is written only with "no findings", so CONCERNS can never produce a record and step 7 can never start.
- **Step 3.** It has no agent workflow, yet FR-24 requires a gate for steps 1 to 7. Step 4's workflow runs `gate --check 3`, so someone must run `gate 3`, and its outputs are only `handout.answers.md`.
- **Step 4.** It finishes only "when the HCM team has confirmed" (FR-17), after `review-<n>.csv` has come back, possibly several times. The spine does not say when gate 4 runs or what "confirmed" looks like in files.
- **File names.** Is `6a` lower-case? Is it `gate-06.csv` or `gate-6.csv`? Two stories will choose differently.

**Tighten AD-14. Proposed rule text:**

> Step tokens are exactly `1 2 3 4 5 6-design 6-stories 6a 7-<story-id>`. Each has one gate. Files are named `gate-<token>.csv` / `gate-<token>.record.csv`. The predecessor of each token is fixed in code: `6-stories` follows `6-design`; `7-<story>` follows `6a` and the `7-*` records of the stories it depends on. `gate 3` is run by the Operator and checks that every handout line has an answer. `gate 4` passes only when every group row of the mapping sheet has a final status (a verified rule above the threshold, or a review action `accept`/`change`), the last review file has no `needs_functional_input`, and the spot-check sample is reviewed. `ready` is `gate 6a`'s jar half. `gate 6a` writes a record when `ready` has no findings and `readiness.md` states `Verdict: PASS`, or `Verdict: CONCERNS` together with `Operator accepted: <yyyy-mm-dd>` added to `readiness.answers.md`. A failed gate run deletes that token's stale record.

---

## H7 [M]: Qualified names, kind words and letter case are underspecified

**Pair: odi extractor story vs infa extractor story vs `find` vs the gate.**
- **ODI objects with no natural parent.** These include topology (data servers, physical/logical schemas, contexts), global KMs vs project KMs, global vs project variables, sequences and user functions, scenarios (which have a name **and a version**), and load-plan steps nested to any depth. Story A uses the project as parent and story B uses `GLOBAL`. Scenario `LOAD_EMP` version `001` and `002` collide if the version is dropped, and AD-8 then reports `duplicate_identifier` on every real export.
- **Informatica.** Shortcuts (FR-1: "both are recorded") share their target's name in another folder. Non-reusable transformations live inside a mapping, while reusable ones live in a folder. Instance names differ from transformation names. Sessions sit inside worklets inside workflows. Mapplet ports appear inside a mapping instance. None of this has a parent rule, so the `SALES.m_LOAD_SALES.EXP_CALC.TOTAL_AMT` example covers only the simplest case.
- **Separator inside names.** ODI model, datastore and column names may contain `.` (schema-qualified resource names) and `$`. Informatica parameters are `$$Name`. `.` is the join character and `::` is a field separator, but AD-8 has no escaping, so `A.B` + `C` and `A` + `B.C` produce the same identifier.
- **Kind words.** "Declared with the table" means each jar declares its own. Both jars may declare `map`, which is fine across estates. But the infa story may use `src` for a source *definition* and also for a source *field*. Nothing forbids one kind word for two tables in one jar, and nothing forbids `map` clashing with the `[map:` citation family. A gate that wants "all transformations" needs a fixed list.
- **Case.** Oracle and Informatica names are usually upper-case, but ODI names are mixed-case and case-sensitive. `EMP` and `Emp` can both exist. One story lower-cases and the other preserves. On a Windows target (the OS is unknown, which is why there are two build scripts), packet or part files named from identifiers collide case-insensitively and fail on `:`.

**Tighten AD-8. Proposed rule text:**

> Kinds come from one registry in `core` (`Kinds.java`). Each kind has a word, its owning tool or `shared`, its native table, and its parent kind. A test fails if two kinds share a word or a table. The qualified name is the chain of parent names given by the registry, then the object's name. A missing parent uses the reserved name `_global`, and a scenario's name is `<name>@<version>`. Inside a name, `\` is written `\\`, `.` is written `\.` and `:` is written `\:`. Names keep their exact source case and identifiers compare byte for byte. A shortcut is its own row (kind `scut`) under its own folder, with `target_id` pointing at the object. The estate name is lower-case. Nothing in an identifier ever becomes a file name: packets, parts and per-story files are named by zero-padded sequence (`0007.txt`), and `units.csv` maps sequence to identifier.

---

## H8 [M]: `units.csv`, the packet format and `progress.csv` are not fixed

**Pair: infa `slice` story vs odi `slice` story vs one agent workflow (Mary's handout runs on both tools).**
- `units.csv` columns are undefined (`unit_id`? `seq`? `packet_path`? `part_of`?). The infa story writes `seq,unit_id,packet` and the odi story writes `unit,file,lines`. Mary's single SKILL.md (under 300 lines, no branching per tool) cannot read both.
- **Split units.** "A larger unit is split". Is each piece a unit with its own row and its own progress line, or one unit with several packets? If the agent marks the unit done after the first piece, the rest are skipped silently.
- **Packet text.** "each fact followed by its citation". Is that one fact per line, `fact [kb:id]`, a markdown table, or `key: value [kb:...]` blocks? The agent can copy citations only if the form is predictable. The odi packet adds KM option text with embedded newlines (AD-7 keeps them exactly), so one "line" of a fact is many lines, and the 400-line count is ambiguous.
- **`progress.csv` "beside an output".** Winston writes `as-is.md` and `to-be.md` into the same folder at step 5, and John's `test-plan.md` sits beside Winston's `design.md` in step 6. That gives one `progress.csv` with two writers (AD-2) or two runs that clobber each other.
- **Units of the step.** Does each step's unit list (target column, mapping, R12 column, story) come from the slice command's `--step` flag, and are the unit kinds per step fixed?

**Tighten AD-11. Proposed rule text:**

> `units.csv(seq, unit_id, unit_kind, part, parts, packet)`: `seq` is zero-padded, `unit_id` is a Row identifier, and `part`/`parts` number the pieces of a split unit. Each piece is its own row and its own progress entry. The unit kind per step is fixed: step 2 `s-tcol`, step 4 `s-scol`, step 5 `s-tcol` then `s-ent`, step 6 `map`, step 7 `story`. A packet is UTF-8 text. Each fact is a block that starts with `## <fact label>`, followed by the value as written (verbatim, any number of lines), followed by the line `cite: [kb:<id>]`. The 400-line limit counts physical lines. Progress is kept in `<output>.progress.csv(seq, status, date)`, one per output, never shared.

---

## H9 [M]: HCM files: picks, candidates, the mapping sheet key, and two owners of rules

- **Mary's picks vs `hcm-merge`.** `picks.csv` says "candidate chosen". Is that a candidate id from `candidates.csv` (format undefined) or `target_table, target_column`? "sources" is multi-valued with no delimiter. Mary's `confidence` and the jar's combined confidence (FR-17, "the agent's rating is never used alone") need two columns. If they share one, `hcm-merge` overwrites Mary's value or Mary writes the final one.
- **Location and scope.** AD-16 puts `picks.csv` under `new-sources/hcm/<estate>/`, one file per estate. The writer table lists `matches.csv`, `candidates.csv` and `picks.csv` with no path. Mary's run for group B either overwrites group A's picks or appends to them. The first breaks A, and the second means the file is no longer "her step 4 output for the group". The same question applies to `reviews/review-<n>.csv`: `n` is per estate, but one review file could hold rows of two groups.
- **The mapping-sheet key vs Knowledge Base identifiers.** `source_columns` ids carry Informatica folder and source-definition names (`infa-x::src::HR.PER_ALL_PEOPLE_F.PERSON_ID`). The same R12 column read through a source definition in another folder has another id. Rule H1 ("a column mapped for an earlier group is reused") then never fires, and FR-13's "marks the ones an earlier group has already mapped" depends on how each story keys the sheet.
- **`[map:<row identifier>]`.** The AD-8 grammar needs a kind, and `map` is already the example kind for an Informatica *mapping*. A mapping-sheet row id is never defined.
- **Two writers of rules and golden.** FR-17: "Accepted and changed rows become human-decision rules and golden mappings." AD-16 says people write `rules/rules.csv` and `golden/golden.csv`. If `hcm-merge` writes the human-decision rules into `rules.csv`, the file has two writers. If people do it, a human decision depends on someone copying it by hand.

**Tighten AD-16. Proposed rule text:**

> Per group, under `work/<e>/<g>/hcm/`: `matches.csv`, `candidates.csv(row_id, r12_key, rank, candidate_id, fusion_table, fusion_column, score_name, score_desc, score_type)` and Mary's `picks.csv(row_id, r12_key, candidate_id | no_equivalent, agent_confidence, reason, sources)`, where `sources` holds space-joined citations. Per estate, under `new-sources/hcm/<e>/`: people write `rules/rules.csv` and `golden/golden.csv`. `hcm-merge` writes `rules/human-decisions.csv` and `golden/from-reviews.csv`, which `hcm-match` reads as rule group H with precedence over every other group. The mapping sheet is keyed by `r12_key = <OWNER>.<TABLE>.<COLUMN>` (upper-case, from the source definition's database name), with `kb_source_ids` and `groups` as list columns. Its row id is `<estate>::hcmrow::<r12_key>`, cited as `[map:<estate>::hcmrow::<r12_key>]`. Review files are `reviews/<group>-review-<n>.csv`.

---

## H10 [M]: Gate 7 and Amelia do not share a code-marker grammar

**Pair: Amelia's implement workflow vs the `gate 7` story.**
- "A code block" is undefined: a function, a statement, or a `.withColumn` chain? Amelia stacks three markers above one `select` covering ten columns, while gate 7 expects one marker per block, so whether coverage passes depends on the reader.
- `ledger.code_marker` may be the citation text (`[kb:...]`), but ten columns cite the same lineage row, so "every ledger row's marker is in the code" proves nothing. It may be a line number, which goes stale on any edit, or a free-form tag.
- The code shape is deferred to the design (notebook vs `.py`). In a `.ipynb`, markers sit inside JSON strings, so `\` becomes `\\` and `"` becomes `\"`. This clashes with AD-13's escaping, and a text gate reading raw JSON finds `[kb:...\\]...`. One design picks notebooks and gate 7 breaks for that group only.
- `ledger.status` has no enumerated values. `original_expression` must be verbatim (AD-7), but the spine does not say whether gate 7 compares it with the Knowledge Base or trusts Amelia's copy.
- `target_column` in the ledger: the Azure name from the to-be, or the Knowledge Base target-column id? These differ whenever the to-be renames.

**Tighten AD-19. Proposed rule text:**

> Generated code is always `.py` source. A notebook, if the design wants one, is built from it and never read by a gate. Each code block is preceded by one anchor line `# col: <target_column_id>` (or `# step: <row_id>` for a non-column transformation), followed by one line per citation `# [kb:<id>]`. The block runs to the next anchor or the end of the function. `ledger.csv(target_column_id, azure_column, row_id, original_expression, code_file, code_marker, status)` sets `code_marker` to the anchor text, and `status` is one of `implemented`, `constant`, `covered_by_design`, `open`. Gate 7 compares `original_expression` byte for byte with the Knowledge Base expression at `row_id`.

---

## H11 [M]: `group.csv` semantics, and whether gate 1 can ever fail

**Pair: Mary's pick-a-group workflow vs the tool-jar `slice` (and gate 1).**
- The writer table describes `group.csv` as "the mappings the Operator chose", without columns. Is it identifiers or names? For ODI, are the roots mappings, packages, load plans or scenarios? Can the Operator choose an *entity* and let the jar expand it?
- FR-12: "The jar then adds everything the chosen mappings depend on." If `slice` adds the closure, gate 1's check that "a mapping in the group depends on an object not in the group" can never fail, because the slice is the closure by construction. If `group.csv` must already *be* the closure, Mary must compute dependencies, which goes against AD-1's spirit (the jar does lineage) and NFR-9.
- Two groups may share a mapplet, KM or reusable mapping, and both slices include it. Does group B's as-is re-describe it? Does gate 5 for B require it? Must B's code duplicate it?
- Changing `group.csv` after step 2 (an extra mapping found at step 3) has no stated path: re-slice, then the steps to re-run.

**Add to AD-11 (or a new AD). Proposed rule text:**

> `group.csv(row_id, member_id, member_kind, chosen_by, date)` lists only the roots the Operator chose. For Informatica these are mappings or workflows. For ODI they are mappings, packages or load plans. `slice` computes the closure into `group_members`, with `reason = depends:<id>`. Gate 1 fails when the closure contains a *mapping* or *target* that loads a table outside the group's entities (a dependency that is really another group's work), or a reference that does not resolve. A member shared with another group is marked `shared_with:<group>` and is described in full in each group. A change to `group.csv` invalidates every gate record of the group.

---

## H12 [M]: `find` output contract

**Pair: three `find` implementations (infa, odi, common) vs every agent workflow.** AD-12 sets the behaviour but not the shape. That leaves open the row format (CSV? `key: value` blocks?), how "more rows matched" is reported (a trailer line? exit code 3?), the cap, the filter flag names (`--id`, `--name`, `--where col=val`), and whether name patterns are globs or regex and case-sensitive. A skill written against the infa `find` misreads the odi one. AD-20 fixes the exit codes, but "done with findings" (3) for "truncated" would make agents treat a normal lookup as a failure.

**Add to AD-20:**

> `find --table <t> (--id <id> | --name <glob> | --where <col>=<value>) [--limit n]`. The glob matches the name exactly, `*` and `?` only, case-sensitive. Output uses the packet fact-block format (H8), one block per row with its `cite:` line, followed by a last line `more: <k>` when matches were cut. Exit 0 whether or not rows are found. Identical in all three jars, and implemented once in `in.kb`.

---

## H13 [M]: The agent is required to stay off "other writers' files", but the review lens and gates read across groups

AD-1 bars agents from writing `slice/`. FR-10 says each agent workflow runs `slice` itself. That is not a conflict, since the jar is the writer, but it means *which* slice an agent reads depends on which flags it passed. Two runs of the same step with different flags produce different slices, and nothing records the flags. Add to AD-11: "`slice` writes the exact command line into `slice/<step>/manifest.csv`. `gate --check` fails if a step's slice was cut with flags other than those its gate definition expects."

---

## H14 [L]: Common jar reading HCM files vs `in.kb`

The dependency diagram has `gate`, `hcm` and `ready` reaching files only through `in.kb` ("reads a Knowledge Base, slice or work file back"). HCM inputs (Oracle Tables and Views, rules, reviews) are none of those. Without a named package, the `hcm` story adds `in.hcm` and the gate story reads `mapping-sheet.csv` through `in.kb`, which gives two parsers of one file. Fix: "`in.kb` reads every CSV these jars or people produce, including HCM files. No other package parses CSV."

---

## H15 [L]: `manifest.csv` and AD-20's "refuses to empty a folder"

AD-9 requires a `manifest.csv` in "every output folder". `work/<e>/<g>/` holds agent outputs. Who writes its manifest? If `assemble-doc` or `gate` writes it, the folder gains a jar-owned file that every agent run makes stale. If nobody does, `ready`/`audit` cannot "take the table list from it". Fix: "`manifest.csv` is required only in folders written wholly by one jar command (`kb/<e>/`, `slice/<step>/`, `hcm/`). Gates locate work files by the fixed names of the writer table."

---

## H16 [L]: "The characters `[kb:` ... are written nowhere else" vs the jar's own outputs

`gate-<step>.csv` findings and `<output>.review.csv` have to quote the bad citation, and packets and `find` output contain citations by design. A gate that greps the group folder for stray `[kb:` flags its own findings files. Fix: "No *agent-written* file contains these characters except as a citation. Jar outputs quote a citation without the brackets (`kb:<id>`)."

---

## ADs that held up

AD-6 (observation-based unread detection), AD-7 (verbatim text), AD-9 (one CSV writer), AD-17 (one source for skills, plus a copy test) and AD-21 (no build tool) did not produce an incompatible pair at this level. Their weaknesses (for example the counting of AD-7 multi-line text against AD-11's line budget) come from the holes above, not from these ADs.
