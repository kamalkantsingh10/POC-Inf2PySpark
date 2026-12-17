# Review: ARCHITECTURE-SPINE.md (POC-Inf2PySpark phase 1): rubric and currency

- **Reviewed:** `../ARCHITECTURE-SPINE.md` (status draft, 2026-11-26), with `../.memlog.md` treated as the authoritative decision log. Neither file was edited.
- **Against:** the PRD (`prds/prd-POC-Inf2PySpark-2026-11-26/prd.md`), the accepted sister spine `POC-OBIEE-2-PBI/.../ARCHITECTURE-SPINE.md` (status final), the installed BMAD under `_bmad/`, `.claude/skills/`, `.agents/skills/` and `.github/agents/`, the sample estates under `estates/`, and web sources checked on 2026-11-26.
- **Date:** 2026-11-26

## Verdict

The spine is sound and at least as rigorous as its accepted sister spine. It carries every memlog decision faithfully, and all three mermaid diagrams render. It is not yet safe to hand to small story-building agents, for five reasons:

1. One rule contradicts the gates it governs: the common jar must not read native tables, yet several gates must check native rows (F-1).
2. The contract between each agent document and the gate that counts it is deferred, though it is the main point where the two can diverge (F-2).
3. Two of its BMAD extension points are silently dropped when `uv` is missing on the target system (F-3).
4. Group gate records fingerprint HCM files shared by the whole estate (F-4).
5. It goes against PRD NFR-2 without saying so (F-5).

Fix those, and the spine is ready to mark final.

## Severity legend

**High:** two units built from the spine will diverge, or a rule cannot be met. **Medium:** a gap a careful builder would have to ask about, or a contradiction inside the spine. **Low:** clarity, currency or hygiene.

---

## Part 1: Rubric

### 1.1 Divergence points fixed, and any missed

The spine fixes these well: the file boundary (AD-1), one writer per file (AD-2), jar packaging (AD-3), the shared layer (AD-4), estate isolation (AD-5), not-read lists found by observation (AD-6), exact source text (AD-7), identifiers (AD-8), the CSV contract (AD-9), self-describing folders (AD-10), packets (AD-11), `find` (AD-12), citations (AD-13), gate records (AD-14), the open-question shape (AD-15), the HCM writer (AD-16), agent workflow packaging (AD-17), review status (AD-18), the code ledger (AD-19), the command contract (AD-20) and the build (AD-21). Each AD names a real divergence. The writer table is complete for the files it lists.

The spine misses or leaves open these divergence points:

#### F-1 (High): The common jar must not read native tables, but its gates must check native rows

AD-3 says "The common jar never reads a native table: it reads only the shared layer (AD-4), work files and HCM files." Several gates, all run by the common jar, need native rows:

- **Citation existence (FR-24).** Citations point at native rows, because packets "carry native rows when an agent needs tool detail" (AD-4, AD-11). For example, `[kb:infa-sample::map::SALES.m_LOAD_SALES.EXP_CALC.TOTAL_AMT]` names a port, not a shared-layer row. Checking that it exists means reading native tables.
- **Gate 5 completeness (FR-19).** It must find every transformation, port, filter, lookup and link in the slice described, or listed with the reason. Those objects live only in native tables.
- **Gate 7 (AD-19).** It must find every transformation of the group either cited by a code block or listed in the design. That is native too.
- **Gate 1 (FR-12).** It fails when a mapping depends on an object outside the group. That is native dependency data.

The gate story will either break AD-3 or be unable to meet FR-19, FR-23 and FR-24.

**Fix:** pick one of these and write it into the spine:

- (a) Add a shared-layer table that indexes every row of the KB or slice (for example `objects`: `row_id, kind, native_table, name, parent_id, in_group`), and have the gates check existence and completeness against it.
- (b) Let the common jar read native tables generically, driven only by `schema_tables.csv` and `schema.csv`, with no compile-time knowledge of tool tables.

Option (a) keeps AD-3's intent and is the cheaper one for the gate stories.

#### F-2 (High): Nothing fixes what the gates read inside agent documents

"The gates' exact checks per step" is Deferred, with the reason "AD-14 fixes how every gate records and blocks." But *what* a gate counts is the contract between two separately built units: the agent workflow story that writes a document, and the gate story that parses it. Four parts of that contract are unfixed.

**What a gate can count.**

- FR-13 needs one handout line per target column.
- FR-21 needs each program mapped to its mappings and its targets.
- FR-22 needs every design item traced to a story, and every filter or branch to a test case.
- FR-27 needs the design checklist items to be either settled or marked not applicable.

The spine fixes structured outputs only for `r12-list.csv`, `ledger.csv`, `picks.csv` and `units.csv`. For `handout.md`, `as-is.md`, `to-be.md`, `design.md`, `stories/`, `test-plan.md` and `readiness.md`, an agent workflow builder and a gate builder will each invent their own markup.

**Fix:** add one AD that fixes this per step. Either every agent document has a companion CSV the gate reads (for example `handout-lines.csv`, `programs.csv`, `checklist.csv`, `story-trace.csv`, `test-cases.csv`), or every countable item is a heading with a fixed anchor form. Keep the *checks* deferred. Fix the *inputs* now.

**Step identifiers.**

- Step 6 has two agents: Winston writes `design.md`, then John writes the stories and test plan.
- Step 7 runs once per story.

`gate <step>` and `gate-<step>.record.csv` cannot tell these apart. John's `gate --check` has no name for "design passed", and the step 7 records of different stories overwrite each other.

**Fix:** fix the step-identifier vocabulary, for example `1, 2, 3, 4, 5, 6-design, 6-stories, 6a, 7-<story-id>`.

**The `[answer:Q<n>]` citation is ambiguous across documents.** AD-13 and AD-15 number questions per output. A `to-be.md` that cites `[answer:Q3]` could mean Q3 of `handout.answers.md` or Q3 of `as-is.answers.md`. In the sister spine the citation never left its own document, so this did not come up there. Here citations cross steps (FR-11: "a statement that rests on an answer says so").

**Fix:** use `[answer:<output>#Q<n>]`, for example `[answer:handout#Q3]`.

**The answers file has no fixed shape.** AD-15 fixes the question block but not `<output>.answers.md`: it does not say how an answer is keyed to `Q<n>`, or what counts as answered. The gate's rule "fails while any open question … has no answer" depends on that format.

**Two smaller points.** The spine does not say who allocates `Q<n>` when a document is written in parts by `assemble-doc`, or when a run stops and resumes. The words "Numbers are never reused" do not stop two parts from both minting Q4. It also does not fix the shape of the `find` output (columns, cap, the "more matched" marker), which every agent workflow depends on. Both are Medium.

#### F-4 (Medium-High): HCM files shared by the whole estate are fingerprinted per group

`matches.csv`, `candidates.csv`, `picks.csv` and `mapping-sheet.csv` live under `new-sources/hcm/<estate>/`, one set per estate. The writer table gives `matches.csv` and `candidates.csv` no folder at all. The step 4 gate record of group A takes the SHA-256 of `mapping-sheet.csv`. When group B runs step 4, `hcm-merge` rewrites that file, so:

- group A's record no longer matches,
- `ready` and `audit` report group A as changed,
- John's `gate --check 4` fails for group A.

The same thing happens to `picks.csv`, which holds one row per column across groups.

**Fix:** either keep the step 4 working files per group (for example `work/<e>/<g>/hcm/`) and let `hcm-merge` fold them into the estate sheet, or have the gate fingerprint only that group's rows (a stable per-group digest) rather than the whole file. Also give the folder of every HCM file in the writer table.

#### Other gaps (Medium)

- **The HCM file columns are only partly fixed.** `rules.csv` has full columns. `golden.csv`, `reviews/review-<n>.csv`, `matches.csv`, `candidates.csv` and the stage columns of `mapping-sheet.csv` do not. The fixture author (who writes the rules and golden set by hand, PRD §4.6) and the `hcm-*` stories will diverge.
- **The confidence score is unplaced.** FR-17 says the score combines the signals of the note's section 9, with a threshold set from the golden set. No AD says which command computes it, where the threshold is stored, or how the spot-check sample of rows above the threshold is drawn.
- **The pinned Fusion release is unnamed.** FR-16 checks that targets "exist in the pinned release". The spine does not say where that release is pinned, for example as a column in the mapping sheet or a file under `new-sources/hcm/<estate>/`.
- **The FR-26 comparison report has no owner.** The capability map says "tool jars, tests", but no command or output file (such as a `coverage.csv` written by `extract`) is named. The sister spine named its coverage tables.
- **The gate record's date breaks byte-identical reruns.** AD-14 puts a date in `gate-<step>.record.csv`, but AD-9 allows time stamps only in `manifest.csv`, and NFR-4 asks for the same result on every rerun. Either exempt record files explicitly or drop the date.
- **Who enumerates "every file the step read"?** The agent reads packets and `find` results, so the gate cannot observe them. The gate should derive the input set itself (slice files, earlier outputs and the answers files the step is allowed to read), and the spine should say so.

### 1.2 Are the rules enforceable, and do they prevent their stated divergence?

- **AD-3 vs PRD NFR-2 (F-5, Medium).** NFR-2 says "The jar is one file". AD-3, which lists NFR-2 under Binds, builds three jars, as Kamal decided (memlog). The memlog's first constraint line still says "one jar". The spine should state that it departs from NFR-2 and why, and the PRD should get an amendment, or NFR-2 should be reworded as "each jar is one self-contained file". As written, a builder reading NFR-2 is told one thing and AD-3 another.
- **The dependency diagram contradicts the layer table (Medium).** The table says the tool core (`infa`, `odi`) may depend only on `core` and `shared`. The diagram draws `infa & odi --> out`, so the core depends on an outbound adapter, which inverts ports and adapters. It also draws `in_pc --> infa` and `in_odi --> odi`, so the inbound adapter depends on the tool core; the table says it may depend only on `core` and `shared`. The common steps have no edge to `out`, although they write CSV and AD-3 says `out` is compiled into each jar that uses it. The tool jars' `slice` and `find` have no edge to `in.kb`, although they read a KB back. An agent enforcing the import rules will follow whichever of the two it reads first. Make them agree. The usual shape is `cli → in.* / out / core-of-tool`, with the adapters depending inward.
- **AD-6 of the sister spine is missing here (Medium).** The sister spine had "formats are understood only in inbound adapters: `core` holds no XML, zip or file-path types". This spine has no equivalent, so `infa` and `odi` could take `org.w3c.dom` types. Adopt it, as the other sister ADs were adopted.
- **AD-18's "migration lens" means two different mechanisms (Medium).** `bmad-review` extends through `[[workflow.lenses]]`, keyed by `code`. `bmad-code-review` has no lenses; it extends through `[[workflow.review_layers]]`, keyed by `id`, and each layer is a context-free subagent that reviews a diff. The spine should name both extension points, and should say what "diff" means for step 7's generated code (for example, the story's commit, or the files against an empty tree).
- **AD-17 does not stop a silent loss of the overrides (High, F-3; see Part 2, item 6).**
- **These rules are enforceable as written:** AD-8, AD-9, AD-11 (test the packet limit), AD-13 (characters reserved, citations copied), AD-16, AD-19, AD-20 and AD-21.

### 1.3 Could anything under Deferred let two units diverge?

| Deferred item | Safe? |
| --- | --- |
| Native table lists | Yes. Agents learn them from the schema, and the shared layer is the contract. If F-1 is solved with option (b), this becomes a runtime contract, which is still safe. |
| Shape of the generated PySpark | Yes. It is decided per group in the design, and AD-19 is shape-neutral. |
| HCM DBI lookup and CSV layer | Yes. It is out of phase 1. |
| **Gates' exact checks** | **No**, as far as the gate *inputs* go (F-2). Moving the input contract out of Deferred makes it safe. |
| Linking estates | Yes (AD-5). |
| Spreadsheet-safe CSV | Yes. |
| Copies for Claude | Yes, but note that a Claude copy would differ in discovery (see Part 2, item 7). |
| Chaining the steps | Yes. |
| Steps 8 and 9 | Yes. |

### 1.4 PRD coverage

All of FR-1 to FR-27 and NFR-1 to NFR-10 appear in `binds`. The capability map lacks rows for NFR-3, NFR-5, NFR-6, NFR-8, NFR-9 and NFR-10. These are covered implicitly by AD-1, AD-9, AD-15 and AD-18, but the map should name them. Uneven coverage:

- **FR-25 audit "runs the review".** `audit` is a jar command with no AI, so it cannot run the review. Say that the audit is a jar part (`audit`) plus a review run by hand.
- **FR-27, John's check "built on the existing readiness gate of bmad-sprint-planning".** The spine says nothing about how. `bmad-sprint-planning` has no menu or lens extension point: its `customize.toml` has only activation steps and persistent facts. Fix the mechanism, for example a `prompt` menu item on John that runs the readiness intent with the group's files as persistent facts, and keep F-3 in mind.
- **FR-8, credentials withheld:** covered (AD-7). **FR-1 `.prm` files:** not mentioned. Name the file location (beside the export) in the stack or the seed.
- **NFR-8, no agent sees data.** No rule keeps data out of `supplied/`. Add one line to AD-1 or AD-15: supplied material is code or documents, never data extracts.
- **FR-11, no step proceeds while a question is open:** covered by AD-14.

### 1.5 Dimensions at feature altitude, including the operational envelope

Decided: paradigm, packaging, data contracts, identifiers, citations, gates, review, build, the development and target environments, and Azure being out of scope.

Missing, or neither decided, deferred nor listed as an open question (Medium):

- **Version control policy.** The sister spine says which folders are git-ignored and which are committed. This spine does not say whether `estates/`, `kb/`, `work/` and `new-sources/` are committed. That matters because gate records and fingerprints are meant to be audited later.
- **Jar version provenance.** `manifest.csv` should record the jar's name and version, plus the source export's `REPOSITORY_VERSION` (already stated) or ODI `OdiVersion`/`RepositoryVersion`. Otherwise `audit` cannot tell which build wrote a KB.
- **Copilot on the target system.** GPT-5.6 Sol needs Copilot Pro+, Max, Business or Enterprise, and an admin must turn on its policy on Business and Enterprise, where it is off by default (Part 2, item 8). Terminal command execution is PRD open question 4; AD-17's fallback of printing the commands covers it. Skill discovery is covered in Part 2, item 7. All three belong in the deployment table or as an open question.
- **Java 11 runtime on the target system.** Who supplies it, which vendor, and what happens when its updates stop (Part 2, item 1).
- **How the jars reach the target system** ("copied as files": by whom, and checked how, for example a SHA-256 next to each jar).

### 1.6 Comparison with the sister spine

The rigor is comparable or better. This spine adds gate records (AD-14), `find` (AD-12), the HCM writer contract (AD-16) and four citation forms, and its ADs are as concrete as the sister's. It falls short of the sister in four places:

- it has no "formats only in adapters" rule,
- it has no version-control line,
- its dependency diagram and layer table disagree (the sister's agree),
- it does not mark its own inferences as `[ASSUMPTION]` beyond the packet limits, although the sister did. For example, "Copilot loads from `.agents/skills`" deserves the marker.

The status is `draft`, which is right until F-1 to F-5 are closed.

### 1.7 Mermaid diagrams

All three blocks were extracted and rendered with `mmdc` 11.12.0 (mermaid-cli). Each exits 0 and produces an SVG with no syntax-error text.

1. **Flowchart LR (system).** It is valid but incomplete as a picture. It has no edge from `kb/` or `slice/` to the common jar, though gates count against the KB (FR-24). `supplied/` does not reach John. The slice is drawn as coming from the KBs directly, not from the tool jars.
2. **Flowchart TD (dependencies).** It is valid but contradicts the layer table (section 1.2).
3. **erDiagram (shared layer).** It is valid. Consider adding the row-index table from the fix for F-1.

---

## Part 2: Currency (checked on the web 2026-11-26, and locally where noted)

| # | Claim in the spine | Finding | Status |
| --- | --- | --- | --- |
| 1 | Java 11 target runtime | Java 11 is still an LTS, but it is late in its life. Eclipse Temurin 11 end of availability is "at least Oct 2027" ([Adoptium](https://adoptium.net/support)), and Red Hat ELS-1 runs to 31 Oct 2027. Oracle Java 11 Extended Support runs to Jan 2032. This is a PRD constraint (NFR-1), so it stays, but the operational envelope should note that public Java 11 updates for the target system end in about 11 months. | OK, add a risk note |
| 2 | OpenJDK 21 builds with `--release 11` | Java 21 is still a supported LTS in Nov 2026: Temurin 21 "at least Dec 2029"; Oracle Premier Support to Sep 2028, Extended to Sep 2031 ([Oracle roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)). Note that Oracle JDK 21 updates moved from the free NFTC licence to the OTN licence from the Oct 2026 CPU, so the spine's word "OpenJDK" matters: name a vendor build (Temurin, or the distro's OpenJDK). Verified locally: `javac 21.0.13.1 --help` lists supported releases 8 to 21, and a test class using `MessageDigest` SHA-256 plus `javax.xml.stream` and `javax.xml.parsers` compiled with `--release 11` gave class major version 55 (Java 11). | OK |
| 3 | Is a newer LTS available? | Yes. JDK 25 has been an LTS since Sep 2025, with Oracle Premier Support to Sep 2030 and Temurin "at least Sep 2031". The JDK 25 javac page says `--release` supports "the current Java SE release and a limited number of previous releases, detailed in the command-line help" ([javac 25](https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html)). No retirement of 11 (or even of 8, which only warns) has been announced, so `--release 11` on JDK 25 is expected to work. **I could not confirm that from an official page listing the values**; check with `javac --help` on a JDK 25 install before switching. Recommendation: keep 21 (supported to 2028/2029 and verified), or move to 25 after that check. Either is defensible; the spine should say which and why. | Open: verify before moving to 25 |
| 4 | `java.xml` in Java 11 | Present. `javax.xml.parsers` and `javax.xml.stream` (StAX) are in module `java.xml`; checked locally (`XMLInputFactory.class.getModule()` gives `java.xml`). | OK |
| 5 | SHA-256 via `java.security.MessageDigest` in `java.base` | Correct: `MessageDigest` is in module `java.base`, checked locally, and SHA-256 is an algorithm every Java SE implementation must provide. A small wording point: AD-21 lists "`java.base` and `java.xml` (and `java.security` …)". `java.security` is a package, not a module, so the sentence is right but could confuse a builder writing `module-info` or `--limit-modules`. | OK, wording |
| 6 | BMAD 6.12, menus via `_bmad/custom/` | `npm view bmad-method dist-tags` gives `latest: 6.12.4`, which matches `_bmad/_config/manifest.yaml` (6.12.4, installed for claude-code and github-copilot). The override path `_bmad/custom/<skill-name>.toml` (team) and `.user.toml` (personal) is confirmed in the installed `SKILL.md` files. Menus merge by `code`, and each item has either `skill` or `prompt` (`bmad-agent-analyst/customize.toml`). **F-3 (High):** customization is resolved by `uv run _bmad/scripts/resolve_customization.py`. When that fails, the **agents** (Mary, Winston, John, Amelia) and `bmad-code-review` fall back to merging the three files by hand, so their overrides survive. But **`bmad-review` and `bmad-sprint-planning` fall back to "read `{skill-root}/customize.toml` directly and use defaults"**, which drops the `_bmad/custom` overrides entirely. AD-17 has the workflows run on a target system with no Python or `uv`. There, the AD-18 migration lens for document reviews, and any readiness customization for FR-27, would **silently vanish**, and the review would pass without the migration checks. **Fix:** put the migration lens in a skill of its own (for example `skills/migration-review/`) that each agent's menu calls, which then runs `bmad-review` with the lens passed through forwarded activation. `bmad-review` supports "forwarded activation … pre-resolved customization fields". Alternatively, add a check step that fails when `uv` is missing and the lens was not loaded. Also name both extension mechanisms (`lenses` versus `review_layers`, section 1.2). | Verified; fallback gap (High) |
| 7 | Copilot loads custom agents from `.github/agents`, skills from `.agents/skills` | **Agents:** confirmed. VS Code documents workspace agents as `.github/agents/<name>.agent.md` ([VS Code custom agents](https://code.visualstudio.com/docs/copilot/customization/custom-agents)), and the repo's BMAD wrappers live there and load `{project-root}/.agents/skills/<agent>/SKILL.md` by explicit path. **Skills:** GitHub's docs list the project locations as "`.github/skills`, `.claude/skills`, or `.agents/skills`", and add that support depends on the surface ([GitHub, about agent skills](https://docs.github.com/en/copilot/concepts/agents/about-agent-skills)). VS Code's docs list **`.github/skills/`** as the Copilot harness's project location. They say `.agents/skills/` is read by the Local harness, which is feature-flagged, and by the Codex integration ([VS Code agent skills](https://code.visualstudio.com/docs/agent-customization/agent-skills.md)). So discovery of `.agents/skills` by name is **not guaranteed** in every Copilot surface or version. The agents still work, because their wrappers use explicit paths. But a menu item `skill = "inf2py-handout"` depends on discovery (Medium-High). **Fix:** make each migration menu item a `prompt` that loads `{project-root}/.agents/skills/<name>/SKILL.md` explicitly, matching the BMAD wrappers, or also copy to `.github/skills/` under the AD-17 copy test. Mark this as an `[ASSUMPTION]` to check on the target system, next to PRD open question 4. Skill names must be lowercase letters, digits and hyphens, at most 64 characters, and match the directory name; worth one line in the conventions table. | Partly verified; risk |
| 8 | GPT-5.6 Sol in Copilot | Verified. The GitHub changelog of 2026-07-09 says "OpenAI's GPT-5.6 Sol, Terra, and Luna are now available in GitHub Copilot" ([changelog](https://github.blog/changelog/2026-07-09-openais-gpt-5-6-sol-terra-and-luna-are-now-available-in-github-copilot)). It is available in VS Code, Visual Studio, JetBrains, the CLI and the cloud agent. Sol is limited to the Pro+, Max, Business and Enterprise plans, and **Business and Enterprise admins must turn on the policy, which is off by default**. The context window differs between third-party sources (272k or 1.05M tokens, unconfirmed), so the "short context" framing is conservative rather than literal. The packet limits stay valid as a quality measure. | Verified; add plan and policy to the operational envelope |
| 9 | PowerCenter `powrmart.dtd`, `REPOSITORY_VERSION` in the manifest | The PowerCenter 10.5 Repository Guide confirms that exports conform to `powrmart.dtd` ([Informatica docs](https://docs.informatica.com/data-integration/powercenter/10-5/repository-guide/exporting-and-importing-objects/the-xml-and-dtd-files.html)). I found no web page naming the attribute, but the local samples confirm it: `<!DOCTYPE POWERMART SYSTEM "powrmart.dtd">` in 10 files, and `REPOSITORY_VERSION="186.90"` (8 files) and `"188.97"` (2 files). Context: Informatica gives PowerCenter 10.5.x end of standard support as 31 Mar 2026 ([download page](https://www.informatica.com/download.html)). That does not affect the format, but it explains the urgency. The spine should state that both repository versions seen are supported (two are already in the samples). | Verified (local) |
| 10 | ODI 12.2.1 `SunopsisExport` | Confirmed locally: the ODI sample files are `SunopsisExport` documents with `<Admin RepositoryVersion="05.02.02.07" OdiVersion="12.2.1" …>` in 27 files. Oracle publishes no export schema, which matches AD-6's rationale. **Currency note:** Oracle Data Integrator **14.1.2** (14c) exists ([ODI 14.1.2 release notes](https://docs.oracle.com/en/middleware/fusion-middleware/data-integrator/14.1.2/odirn/index.html)). The PRD scopes out only 11g, so a 14.1.2 export is neither in nor out of scope. Add it as Deferred or as an open question ("real estate is 12.2.1.x; 14c exports untested"). Record `OdiVersion` and `RepositoryVersion` in the manifest, as is done for PowerCenter. | Verified (local); scope note |

## Findings summary

| ID | Severity | Finding |
| --- | --- | --- |
| F-1 | High | AD-3 forbids the common jar from reading native tables, but gate 1, gate 5, gate 7 and the citation-existence checks need native rows. Add a shared-layer row index, or allow schema-driven generic reads. |
| F-2 | High | The contract for what gates read in agent documents is deferred, so gate and workflow stories will diverge. Step IDs are ambiguous (6-design or 6-stories, and 7 per story). `[answer:Q<n>]` is ambiguous across outputs. The answers-file shape is unfixed. |
| F-3 | High | `bmad-review` and `bmad-sprint-planning` drop the `_bmad/custom` overrides when `uv` fails, which is likely on the target system. The migration lens (AD-18) and the readiness customization (FR-27) would vanish silently. |
| F-4 | Medium-High | Per-group gate records fingerprint HCM files shared by the whole estate. Each new group's step 4 invalidates the earlier groups' records. Several HCM files have no folder or columns. |
| F-5 | Medium | Three jars go against PRD NFR-2 ("one file"), unflagged. The dependency diagram contradicts the layer table. The sister's "formats only in adapters" rule is missing. |
| F-6 | Medium-High | `.agents/skills` discovery is not guaranteed in VS Code's Copilot harness (`.github/skills` is the documented location). Use explicit-path `prompt` menu items, or a second copy. |
| F-7 | Medium | Operational envelope gaps: git policy, jar version provenance, the Copilot plan and Sol admin policy, the Java 11 runtime end of life (Oct 2027), and delivery of the jars to the target system. |
| F-8 | Medium | HCM confidence, threshold and pinned release are unplaced. The `golden.csv`, `review-<n>.csv`, `matches.csv` and `candidates.csv` columns are unfixed. The FR-26 report has no command. Q-number allocation across parts, and the `find` output shape, are unfixed. |
| F-9 | Low | The gate record date conflicts with AD-9 and NFR-4. The `java.security` wording. ODI 14.1.2 is unscoped. JDK 25 is the current LTS: decide between 21 and 25, and verify `--release 11` on 25 first. Diagram 1 is missing the KB-to-common-jar edge. The capability map lacks rows for some NFRs. |

## Sources

- [Oracle Java SE Support Roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)
- [Adoptium Temurin support](https://adoptium.net/support)
- [javac, JDK 25](https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html)
- [GitHub Docs: About agent skills](https://docs.github.com/en/copilot/concepts/agents/about-agent-skills)
- [VS Code: Agent skills](https://code.visualstudio.com/docs/agent-customization/agent-skills.md)
- [VS Code: Custom agents](https://code.visualstudio.com/docs/copilot/customization/custom-agents)
- [GitHub changelog, 2026-07-09: GPT-5.6 Sol, Terra and Luna in Copilot](https://github.blog/changelog/2026-07-09-openais-gpt-5-6-sol-terra-and-luna-are-now-available-in-github-copilot)
- [Informatica PowerCenter 10.5: the XML and DTD files](https://docs.informatica.com/data-integration/powercenter/10-5/repository-guide/exporting-and-importing-objects/the-xml-and-dtd-files.html)
- [Informatica download page (PowerCenter 10.5.x end of support)](https://www.informatica.com/download.html)
- [ODI 14.1.2 release notes](https://docs.oracle.com/en/middleware/fusion-middleware/data-integrator/14.1.2/odirn/index.html)
- Local checks: `npm view bmad-method dist-tags`; `javac --release 11` test build on OpenJDK 21.0.13; `mmdc` 11.12.0 renders of the three diagrams; `grep` over `estates/` for `powrmart.dtd`, `REPOSITORY_VERSION` and `<Admin … OdiVersion>`; the installed `SKILL.md` and `customize.toml` files under `.claude/skills/`.
