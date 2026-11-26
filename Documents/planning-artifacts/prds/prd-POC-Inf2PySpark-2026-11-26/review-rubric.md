# PRD Quality Review — Informatica and ODI to PySpark Migration Assistant, phase 1

- **PRD:** `Documents/planning-artifacts/prds/prd-POC-Inf2PySpark-2026-11-26/prd.md` (+ `addendum.md`)
- **Rubric:** `.claude/skills/bmad-prd/assets/prd-validation-checklist.md`
- **Decision log checked:** `.memlog.md` (authoritative), `../../migration-plan.md` (the PRD says the plan wins over the brief)
- **Calibration:** sister PRD `POC-OBIEE-2-PBI/.../prd-POC-OBIEE-2-PBI-2026-11-23/prd.md` (accepted, built). Same shape and register. This PRD is at least as rigorous in substance and somewhat stronger on scope and counter-metrics. It is weaker on internal reference hygiene, because it carries two step-numbering schemes.
- **Run at:** 2026-11-26

## Overall verdict

The PRD is substantive and close to ready for architecture. It has a clear thesis: a deterministic jar plus existing BMAD agents, "no agent guesses", and every statement cited. Its scope is honest, it names a counter-metric, and nearly every FR has a countable consequence the jar gate can enforce. Two things put the hand-off at risk. First, "step N" means two different things in the document: UJ-1 steps 1–9 in the "Realizes" lines, and migration-plan steps 0–7/6a in FR-10, FR-17, FR-24, FR-27, §4.6, §8 and the addendum. As a result "Step 4" points at the group-owner confirmation in one place and the HCM mapping in another. Second, FR-27 and FR-25 still assume a recorded confirmation and a review pass/fail, which the memlog's final decision (no approval or sign-off mechanism) removed. Both are cheap to fix, and both should be fixed before the architect source-extracts.

## Decision-readiness — adequate

Decisions are stated as decisions and match the memlog. Examples: §2 "Each step is started by hand ... No approval or sign-off mechanism is designed or built". FR-21 leaves the code shape to the design step, per group. FR-17 closes step 4 on HCM confirmation without the DBI or extract design. NFR-9 says "No agent guesses". The trade-offs are named with what was given up: §6 lists the deferred items one by one, including "so that 'no redesign' is a first step and not a permanent rule". §7's "Do not optimise" paragraph is a real counter-position, not decoration.

The weak spots are in where a step stops. §8 says "None of these blocks the architecture", yet open question 4 ("Does Copilot on the target system run terminal commands in agent mode?") directly decides the FR-10 design ("Each runs the jar's `slice` and gate commands itself"). The PRD also never says what passing a review means, although UJ-1 (line 50) makes each step wait for the step before it to have "passed".

### Findings
- **high** Review outcome and confirmation are undefined, and partly contradict the memlog (FR-25, FR-27, §2, UJ-1 line 50). FR-25 says an output is a draft "until its gate passes and its review has finished". "Finished" is not "passed", and nothing says what a review finding does to the step. FR-27 has the jar check that "nothing has changed since it was confirmed" and accepts "CONCERNS the Operator has accepted in writing". Both need a recorded confirmation or acceptance artifact. The memlog's last entry says "FR-27 and plan no longer check recorded confirmations", and §2 says no sign-off mechanism is built. *Fix:* pick one model and state it in FR-25 and FR-27. Option one: the Operator starting the next step is the only acceptance, and FR-27 drops "since it was confirmed" and "in writing". Option two: name the minimal artifact the jar reads, such as a confirmed-file hash in the answers file or a CONCERNS-accepted line, and say in §2 that this is a file, not a mechanism.
- **medium** Open question 4 is marked non-blocking but decides FR-10 (§8 Q4, FR-10 bullet 3). If Copilot agent mode cannot run local commands on the target system, the workflows cannot call `slice` or the gates themselves. *Fix:* state the fallback (the Operator runs the jar command the workflow prints, and the workflow reads its output file), or move Q4 to "blocks the workflow design, not the jar".

## Substance over theater — strong

There is no persona, innovation or NFR theater. One Operator plus three confirming groups (§2), each tied to a step. The NFRs are product-specific: Java 11 with the standard library only, a single jar, no network, the named model, no data seen by agents. The Vision (§1) could not be swapped into another PRD: it names the jar/agent split and the phase-1 exit condition. Addendum C (practice comparison) earns its place, because the memlog shows it changed FR-12, FR-17, FR-19, FR-21 and FR-27.

### Findings
- **low** FR-19 and FR-21 repeat the same incremental/orchestration/... list verbatim (FR-19 bullet 2, FR-21 bullet 4). This is defensible because one is coverage and the other is settlement, but two copies will drift. *Fix:* define the **design checklist** once (Glossary or FR-21) and have FR-19 say "covers every item of the design checklist the group has".

## Strategic coherence — strong

The thesis is explicit and every feature follows from it. A deterministic, AI-free extractor (NFR-3) makes a citable Knowledge Base. Short-context agents (NFR-7) work from jar-cut slices (FR-9). Countable gates (FR-24) and open questions (FR-11, NFR-9) stop plausible guessing. The SMs test that thesis: SM-4 spot-checks citations, SM-3 is expert correctness, and SM-1 marks the handout as the first result. They do not measure activity. The counter-metrics in §7 are well chosen: they say that HCM acceptance rate and gate speed reward a confident or gate-gaming agent. The MVP is problem-solving in kind: one group per tool, end to end.

### Findings
- **low** No SM isolates the HCM mapping (FR-15–FR-18). It is validated only through SM-2's "all FRs", and that runs on a hand-made fixture (§4.6, addendum A). This is acceptable for phase 1, but the PRD should say that SM-2's HCM leg proves the mechanism, not the mapping quality. *Fix:* add one sentence to SM-2, or an SM-5 such as "on the fixture, every golden mapping is reproduced and every grain-change row is routed to review (FR-17)".

## Done-ness clarity — adequate

Most FRs carry a countable consequence that a gate can check. Examples: FR-3's three-case text test, FR-5's non-zero exit code, FR-7's "identical files", FR-12's dependency-closure gate, FR-13's "every line cites a Row identifier", FR-17's review-file validation, FR-22's test case per filter, branch, no-match lookup and update path, and FR-24's CSV plus exit code. This matches the sister PRD's bar. The gaps are the few bounds the architect cannot invent.

### Findings
- **high** "Small enough for a short-context model" has no bound (FR-9 bullet 3, NFR-7). NFR-7 says workflows "never need a whole slice or a whole document in context" but gives no size: no token budget, row budget or context window for GPT-5.6 Sol. FR-9's slice splitting therefore cannot be tested, and the architect has nothing to design against. *Fix:* state a budget, for example "a slice part is at most N rows / ~K tokens", plus the model's context size, or mark it `[ASSUMPTION]` with a number to confirm on the first group.
- **medium** The test for FR-8 is open-ended (FR-8). "A parameter or variable whose name suggests a credential" has no pattern list, so neither a withheld value nor a leaked one can be shown wrong. *Fix:* name the patterns (for example `*PASS*`, `*PWD*`, `*SECRET*`, `*TOKEN*`, `*KEY*`, case-insensitive) or say they live in a versioned config file the jar reads.
- **medium** How the jar verifies the code is unstated (FR-23, FR-24, NFR-1). "Every target column of the story is written by the code" and "the ledger and the code agree" must be checked by a Java-only jar against PySpark. It is not said whether the check works by parsing Python, through citation markers in the code, or from the ledger alone. *Fix:* add a bullet to FR-23 saying what the gate reads, for example "each code block carries a marker naming the ledger row; the gate checks markers against the ledger and the ledger against the to-be".
- **low** A few adjectives or undefined parameters remain. FR-10 says "a clear message". FR-17 says "the confidence threshold" with no value or pointer into the note. FR-16 says "the pinned release" without saying where it is pinned. FR-12 says Mary proposes "an order" with no basis. FR-22 uses "design item", which is not defined. *Fix:* point each to its source (note section, config file) or define it.
- **low** FR-19 bullet 1 ("A developer can build from it without opening Informatica or ODI") is a goal, not a check. The completeness bullet and SM-3 carry the testable part. *Fix:* reword it as intent or move it to SM-3.

## Scope honesty — strong

§6 is a real exclusion list, and each entry traces to the memlog or addendum C, for example "Out of phase 1 ... per column (mismatch counts per column, never the data itself)". The phase-1 limitations are stated where they bite: §4.6 says "No public sample reads R12 HR tables". §4.12 says "There is no earlier extractor to compare with". The open-item count is low for a build-ready PRD: four open questions, one `[ASSUMPTION]`, no `[NOTE FOR PM]`. §9 records which earlier assumptions Kamal confirmed. This is good practice.

### Findings
- **low** The FR-17 / plan conflict on DBI is unstated (FR-17 bullet 2 vs `migration-plan.md` §3 gate row 4). The plan's step-4 gate fails when "a Fusion table, column or DBI named does not exist". The PRD says the DBI lookup is not required in phase 1. These are consistent only if the gate checks a DBI only when one is named. Because "the plan wins" (§0), say so. *Fix:* add to FR-17 "the gate checks a DBI only where one is given".

## Downstream usability — thin

This PRD is chain-top: it feeds architecture, then stories. The IDs are contiguous (FR-1–27, NFR-1–9, SM-0–4), but two reference systems collide, and a central glossary term means two things.

### Findings
- **high** Two step-numbering schemes are used unmarked. UJ-1 numbers steps 1–9, and every "Realizes UJ-1 step N" line uses that numbering. All are correct: FR-1–8 → 1, FR-12 → 2, FR-13 → 3, FR-14 → 4, §4.6 → 5, FR-19 → 6, FR-21 → 7, FR-27 → 8, FR-23 → 9. Elsewhere the PRD silently uses the migration plan's 0–7/6a numbering:
  - FR-17 "**Step 4 is done when the HCM team has confirmed**". UJ-1 step 4 is the group-owner confirmation; the HCM mapping is UJ-1 step 5.
  - §4.6 closing paragraph, §8 Q1/Q3 and §9 say "step 4" for HCM. The addendum A says "Step 4 therefore needs a hand-made fixture".
  - FR-10 "Each step from 1 to 7 is a workflow" is wrong under both schemes. In plan numbering, step 3 is a human confirmation, not a workflow, and 6a (readiness) is a workflow. In UJ numbering, step 1 is the jar and step 4 is human.
  - FR-24 "Each step from 1 to 7 has a jar gate". Plan step 3 has no gate in the plan's gate table (§3), and readiness has its own command (FR-27).
  - FR-27 "outputs of steps 1 to 6" is correct only in plan numbering.
  - Only §6 qualifies its steps ("steps 8 and 9 of the plan").
  - UJ-1 line 52 "Step 5 reuses that decision" is UJ numbering.

  An architect or story writer will mis-assign at least FR-17's close condition. *Fix:* either renumber everything to UJ-1 steps, or keep plan numbers and add a mapping line under UJ-1 (UJ 1 = plan 0 … UJ 8 = plan 6a, UJ 9 = plan 7). Then qualify every bare "step N" as "plan step N" or "UJ-1 step N". Rewrite FR-10 as an explicit list ("the workflows in the table below"). Rewrite FR-24 as "every workflow step, plus FR-5 for extraction and FR-27 for readiness".
- **medium** The glossary term "Workflow" collides with Informatica workflows (§3 Workflow vs Group, FR-1, FR-12, FR-19, §2). The glossary defines **Workflow** as "a skill added to an existing BMAD agent's menu". The same word means PowerCenter workflows in the Group definition, FR-1 ("workflows, worklets"), FR-12 ("mappings and workflows behind it"), FR-19 ("how the workflows run the mappings"), §2 ("The group owner, who knows the workflows") and addendum A (`wf_NIGHTLY_SALES`). This is exactly the drift the downstream slices will trip on. *Fix:* rename the BMAD concept (for example "agent workflow" or "step skill") and use it everywhere, or qualify the source-tool uses.
- **medium** The actor for HCM triage and the rule pass is ambiguous (FR-15 vs UJ-1 step 5, FR-16, NFR-3). FR-15 says each column "goes through triage, then the rule catalogue" with no actor. FR-16 has the jar rank candidates. UJ-1 step 5 says "Mary maps each R12 column". Whether triage and rule firing are jar code or agent work is an architecture boundary, and NFR-3 makes the difference matter. *Fix:* name the actor in FR-15 (for example "The jar applies triage and the rule catalogue").
- **low** Several terms are bolded or used across FRs but missing from the Glossary: **estate inventory** (FR-12), **design checklist** (FR-21, FR-27), **open question** / **answers file** (FR-11), **supplied material** (FR-11), **review CSV** and **golden mapping** (FR-17), **readiness check** (FR-27), **Operator** (§2 only). *Fix:* add one-line entries.
- **low** FR order in the document breaks the numbering: FR-27 sits in §4.9 between FR-22 and FR-23, and FR-26 comes last. "Keep their numbers" (§0) explains this. Readers scanning for FR-23 after FR-22 will still stumble. *Fix:* add "(added after FR-26; placed in flow order)" to FR-27's heading.

## Shape fit — strong

The shape is a single-operator internal tool with a capability spec, plus one end-to-end UJ that mirrors the sister PRD. The UJ is not overhead here: it is the step backbone the "Realizes" lines hang on. The SMs are operational, which fits. No consumer-style formality has been added. The PRD says it is not brownfield and has no reference extractor (§4.12, unlike OBIEE), which is accurate.

### Findings
- **low** UJ-1 line 50 over-generalises: "Each step ... closes with a jar gate and a review". UJ step 1 closes on FR-5/FR-26, not a review. Step 4 (group-owner confirmation) has neither a gate nor an AI review. Step 8 is itself a check. *Fix:* "Each agent step ...".

## Mechanical notes

- **FR / NFR / SM IDs** are contiguous and unique: FR-1–FR-27, NFR-1–NFR-9, SM-0–SM-4. §0's claim "FR-1 to FR-27" holds.
- **Section cross-references resolve:** §0 → 4.6 (HCM) ✓; §9 → §4.6, addendum A, §4.12, NFR-7, §2 ✓; FR-9 → NFR-7 ✓; FR-27 → FR-21 design checklist ✓; FR-14/FR-19/FR-20 → FR-11 ✓; FR-16 and FR-2 ↔ addendum B ✓; addendum B → "migration plan, section 5" ✓ (export commands are in plan §5).
- **"Realizes UJ-1 step N"** lines all match UJ-1 numbering (see Downstream finding). FR-20, FR-22 and FR-26 carry no Realizes line. They inherit from their section (6, 7 and 1 respectively), which is fine, but FR-26 sits in §4.12 away from §4.1. Consider "Realizes UJ-1 step 1".
- **SM → FR ranges:** SM-0 "FR-1 to FR-8" should also cite **FR-26**, because SM-0 *is* the FR-26 comparison report. SM-1 "FR-9 to FR-14" is right in range (FR-10 and FR-11 are cross-cutting and only partly exercised). SM-2 "all FRs" ✓. SM-3 → FR-19, FR-23 ✓. SM-4 → FR-19 ✓. FR-15–18, FR-20–22, FR-24, FR-25 and FR-27 are covered only by SM-2.
- **Assumptions Index roundtrip:** one inline `[ASSUMPTION]` (NFR-5) ↔ one index entry (§9) ✓. The confirmed-and-retired list in §9 matches memlog entries 24–26 ✓.
- **Memlog consistency:** the PRD reflects every memlog decision, except the residual "confirmed" / "in writing" wording in FR-27 noted above. The memlog line 18 counts (FR-26, NFR-8) are superseded by later entries (FR-27, NFR-9). The PRD is current.
- **Step-name drift:** FR-17 says "Step 4" and UJ-1 says "Step 5" for the same step. The memlog and plan use "step 6a" for readiness, which the PRD never mentions.
- **Plan alignment:** plan step 6a says the jar checks "every output of steps 1 to 6 ... its answers and supplied material", which matches FR-27. The plan table row 4 still lists DBI and extract design as outputs (see Scope finding).
