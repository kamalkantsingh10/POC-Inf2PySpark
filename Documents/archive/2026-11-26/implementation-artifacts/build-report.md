# Build report: decisions, open points and testing

**For:** Kamal, to review. **Kept by:** the agent doing the build. **Started:** 26 November 2026. **Scope asked for:** Epics 1 and 2 (Stories 1.1 to 2.5).

Kamal asked for the stories to be built one after the other, each output confirmed against what the story expects, edge cases run after each story, and every call and every test recorded. This is that record. Raw test output is in `test-logs/story-<n>.log`.

How each story was checked:

1. `./build.sh` passes with every test passing (the count is given per story).
2. Each acceptance criterion is mapped to the test or the manual check that proves it.
3. Edge cases are run by hand where a unit test cannot show them (a deliberately failing test, a forbidden import, bad input), and their output is kept in the story's log.

Decisions are numbered D1, D2, … and open points O1, O2, … across the whole build.

## Read this first: Epics 3 to 5

*Written 27 November 2026, when Epics 3, 4 and 5 were built.*

**Built:** 23 stories of Epics 3 to 5. Epics 3 and 4 are `done`. In Epic 5, Stories 5.1 to 5.4 are `done` and Story 5.5 is `review`, because the first half of SM-3 needs a person. **132 tests**, all passing.

**What exists now**

- **Tool jars:** `slice` (with `--inventory`, `--r12-list`, `--rows`), cutting units and packets, and `find --step 1`.
- **Common jar:** `gate`, `gate --check`, `assemble-doc`, `audit`, `find` (also over one CSV file), and the five `hcm-*` commands.
- **Eight agent workflows** under `skills/`, copied to `.agents/skills/` and on the menus through `_bmad/custom/`:
  - Mary: M1 pick a group, M2 handout, M3 handout confirmation, M4 HCM mapping, MF reference facts;
  - Winston: W5 as-is, W6 to-be;
  - every migration agent: MV review.
- **The two phase-1 groups, through steps 1 to 5, reviewed:** `work/infa-sample/wf-nightly-sales/` and `work/odi-sample/account-d/`. Plus the step-4 fixture group `work/infa-r12-fixture/job-d/` (steps 1 to 4).
- **The first result of the plan (SM-1)** is reached on the sample: the handout is confirmed, reviewed and gated.

**How the agent steps were run.** The build stood in for Mary and Winston, following each workflow as written. Everything a person would have said (the choice of group, every answer, the group owners' responses, the HCM team's reviews) was written by the build and marked `TEST` in its first words. Redo any of it as you see fit. The workflows have not yet been run in Copilot by GPT-5.6 Sol (O18).

**Needs Kamal, most important first**

1. **The calls taken without you, all recorded in the planning documents:**
   - history (migration plan, open decision 7);
   - the landing layout (decision 6);
   - the ODI group (D74).
2. **Decisions D62 to D111**, especially:
   - D65 and D75: what a group slice holds;
   - D76: the R12 list rule;
   - D91: the confidence formula;
   - D93: learned rules supersede picks;
   - D94: final statuses;
   - D104: what the as-is must describe.
3. **Open points O16 to O25**, especially:
   - O17: re-confirming a corrected handout;
   - O22: whether spot checks need an HCM action;
   - O24: SM-3 needs a person who knows the source tools.
4. **The spot check** (`as-is-spot-check.md`): 15 of 20 statements on the first pass, 20 of 20 after correction. The lesson is now a rule in `migration-as-is`.
5. **Git:** nothing of Epics 3 to 5 is committed. The test-run folders `work/`, `new-sources/` and `estates/hcm/` are meant to be kept; slices and Knowledge Bases stay ignored.

## Read this first

*Written 26 November 2026, when Epics 1 and 2 were built.*

**Epics 1 and 2 are built.** 14 stories: 12 are `done`. Stories 1.9 and 2.5 are `review`, waiting for your confirmation of the two reports, and so are Epics 1 and 2.

**What exists**

- **Three jars** from one source tree (`./build.sh`; `build.cmd` written, not run), Java 11, no library: `build/inf2py-infa.jar` and `build/inf2py-odi.jar` (`extract`, `find`), and `build/inf2py-common.jar` (no command yet; Epic 3).
- **97 tests**, all passing (`test-logs/full-build.log`): 7,860 lines of code and 2,534 lines of tests.
- **Knowledge Bases** in `kb/` (git-ignored) for `infa-sample`, `infa-sample-2` and `odi-sample`, each with schema files, a manifest, coverage, errors, not-read rows, native tables, and the shared layer with column lineage.
- **Two confirmation reports:** `kb-confirmation-infa.md` and `kb-confirmation-odi.md`. Every object type's count is checked twice (by the parser and by a plain text count), every difference is explained, and reruns are byte-identical.
- **An independent code review of Epic 1** found 13 issues; all are fixed, each with a regression test (see "Independent review of Epic 1").

**Needs Kamal, most important first**

1. **Read and confirm the two reports**, filling in the confirmation section at the end of each: `kb-confirmation-infa.md` (Story 1.9) and `kb-confirmation-odi.md` (Story 2.5). Epics 1 and 2 close then.
2. **Decide O15:** no load plan or package in the public ODI sample reaches a dimension, so the agreed phase-1 ODI group ("a dimension with the load plan that runs it") cannot be taken as agreed. Options: take `Load CUSTOMER_D` without a load plan, or supply an export where the load plan's scenario exists.
3. **Confirm or change the decisions taken without you,** D1 to D60 below. The ones that change behaviour you will notice:
   - D17: an object exported again, identical, is written once.
   - D24: every native table has a `position` column.
   - D33 and D58: how lineage marks where a value starts, since AD-4 has no reason column.
   - D46: cipher text is recognised by its shape.
   - D50: ODI identifiers.
   - D52: three ODI classes are not read.
   - D53: ODI texts are placed in their owners' rows.
4. **Look at the sample faults** the extractors found, all reported and none hidden:
   - `wf_NIGHTLY_SALES` runs `s_m_FACT_INVOICE`, whose mapping is not in the export. Step 2 must ask for it; this is a planned test of the no-guessing rule.
   - Duplicate Union ports in `FINANCE_DW` (O7).
   - `infa-sample-2` has mappings without instances.
   - The ODI sample uses five sequences that are not in the export.
5. **Open points O1 to O15** are listed under each story.

**Not done or not proven**

- `build.cmd` has never been run (no Windows machine), and the jars have not been run on a Java 11 runtime (built with `--release 11` on JDK 21).
- The SHORTCUT format is from `powrmart.dtd`, not from a real export (O5).
- Most ODI field meanings are generic (O12), as ODI publishes no repository schema.
- Large exports need more memory, because each file is read whole: 1 GB for an 18 MB PowerCenter file, 2.3 GB for the ODI corpus (O6, O14).
- Nothing after Epic 2 is built.
- **Git:** the planning was committed on branch `build/epics-1-2` (`9fa3134`). The build itself is not committed; say when to commit.

## Story 1.1: Build three jars from one source tree

**Built:** `build.sh` and `build.cmd` (`javac --release 11`, `-Xlint:all -Werror`), the three jars `build/inf2py-infa.jar`, `build/inf2py-odi.jar`, `build/inf2py-common.jar`, the test runner (`TestRunner`, `Check`, `SkipException`), and a shared command-line contract (`core.Cli`, `Command`, `UsageException`, exit codes 0/2/3 of AD-21).

| Acceptance criterion | Proved by |
|---|---|
| `./build.sh` compiles with `--release 11`, writes the three jars, runs every test printing PASS/FAIL/SKIP | `BuildTest.testThreeJarsExist`; build output |
| The build fails if a test fails | Edge case: a deliberately failing test made `./build.sh` exit 1 |
| `./build.sh test <text>` runs only matching tests | Edge case: `./build.sh test BuildTest` ran 6 of 11 |
| Each jar holds only its own packages plus `core`, `shared`, `out`, `in.kb` | `BuildTest.test*JarHoldsOnlyItsPackages`, `testEveryMainPackageIsInAJar` |
| A test fails if a tool package imports the other tool or anything outside `java.base`/`java.xml` | `ArchitectureTest.testToolPackagesNeverImportTheOtherTool`, `testOnlyJavaBaseAndJavaXml`; edge cases: a `java.net` import and an infa→odi reference each made the tests fail |
| A test fails on network, script engine or process use (NFR-3, NFR-6) | `ArchitectureTest.testNoNetworkScriptEngineProcessOrReflection` |
| No arguments or an unknown command: prints the commands, exits 2, writes nothing | `CliTest.testNoArgumentsAndUnknownCommand` (runs each jar as a process in an empty folder) |

**Tests:** 11 passed, 0 failed. Log: `test-logs/story-1-1.log`.

**Decisions**

- **D1. A shared XML package `in.xml`.** AD-3 says only `in.powercenter` and `in.odi` know XML, but AD-6 asks for *one* recording wrapper used by both readers, and a tool package may not import the other tool. The wrapper therefore lives in `inf2py.in.xml`, compiled into the two tool jars and never into the common jar. A test keeps XML types inside `in.xml`, `in.powercenter` and `in.odi`. AD-3 is amended to say so (spine memlog entry).
- **D2. The test runner uses reflection.** The spine's Java convention says "no reflection"; the runner finds `*Test` classes by reflection, as in the sister project. Reflection is banned in `src/main` by a test and used only in `src/test`.
- **D3. One compile, three jars.** All sources compile once; each jar copies only its packages' classes. `build.sh` and `build.cmd` hold the same package lists, and a test compares them.
- **D4. The jars list "none yet" until a story adds a command.** The common jar has no command until Epic 3.
- **D5. `build.cmd` is written but not run.** There is no Windows machine here (open point O1).

**Open points**

- **O1. `build.cmd` has never been run** (no Windows machine). `BuildTest.testBuildScriptsListTheSamePackages` keeps its package lists and version equal to `build.sh`.
- **O2. Built and tested with OpenJDK 21 using `--release 11`,** which checks the Java 11 API at compile time. No Java 11 runtime is installed here, so the jars have not been run on one.

## Story 1.2: Write CSV one way, with a manifest and schema files

**Built:** `core.TableDef`/`ColumnDef` (the one place a table is declared), `core.Table` (rows filled by column name), `core.Kb` (a folder's tables in memory), `core.RunTables` (manifest, schema_tables, schema, errors, unparsed, coverage), `out.CsvWriter` (the one CSV writer), `out.KbWriter` (tables, schema files, manifest, the folder rule), `in.kb.CsvReader`.

| Acceptance criterion | Proved by |
|---|---|
| UTF-8 without byte-order mark, RFC 4180 quoting, `\n` line ends, header, declared column order | `CsvTest.testQuotingAndLineEnds`, `testNoByteOrderMarkAndUtf8`; inspection in the log (first bytes, no CR) |
| Rows sorted by Row identifier | `CsvTest.testSortedByRowIdentifierInCodePointOrder`, `KbWriterTest.testWritesTablesSchemaAndManifest` |
| `schema_tables.csv` and `schema.csv` generated from the same definitions; a test fails if a written table or column is missing or a reference does not resolve | `KbWriterTest.testSchemaDescribesEveryTableAndColumn` (with the reusable `SchemaCheck`), `testBrokenReferenceIsRefused` |
| `manifest.csv` lists every table, the jar, its version and the timestamp; no other table holds a timestamp | `KbWriterTest.testWritesTablesSchemaAndManifest`, `testTimestampOnlyInManifest` |
| Refuses a non-empty folder without our manifest; otherwise removes only its own top-level CSV files | `KbWriterTest.testRefusesForeignFolderAndTouchesNothing`, `testRewriteRemovesOnlyOwnTopLevelCsvFiles`. Exit code `2` is given by the command; proved in Story 1.4 |

**Edge cases run:** values that tools tend to change (leading and trailing spaces, `-1 + 2`, `=SUM(A1)`, commas, quotes, CR LF, tabs, backslashes, trailing blank lines) read back exactly (`testRoundTripKeepsEveryCharacter`); a null value, a short row and a repeated column are refused; a folder holding a foreign `precious.csv`, and a folder whose manifest names another tool, are left untouched; a rerun is byte-identical; an empty meaning and a duplicate column are refused when the table is declared.

**Tests:** 24 passed, 0 failed. Log with the written folder: `test-logs/story-1-2.log`.

**Decisions**

- **D6. Schema files are written in table-name order, columns in header order.** They have no Row identifier to sort by; this is the order a reader expects.
- **D7. The tables about the run have layer `run`.** AD-10 names the layers `infa`, `odi` and `shared` for data tables; manifest, schema, errors, unparsed and coverage are none of these.
- **D8. "Its own top-level CSV files" means the CSV files the folder's existing manifest lists.** Any other file, including an unlisted CSV and every subfolder, is kept.
- **D9. Every field is quoted**, the header and empty values included (a valid RFC 4180 choice, as in the sister project). It makes empty and missing values look the same in every tool.
- **D10. The manifest has three columns, `entry, name, value`.** Each row is one fact: the jar, version, timestamp, estate, each source file with its SHA-256, each source version, each table with its row count.

## Story 1.3: Build Row identifiers from one kind registry

**Built:** `core.Kinds` (the one registry: PowerCenter kinds, the ODI kinds with no natural parent, the shared-layer kinds), `core.Kind`, `core.RowId`; duplicate detection in `out.KbWriter`.

| Acceptance criterion | Proved by |
|---|---|
| `<estate>::<kind>::<qualified name>`, parent first, joined with `.`, exact case | `KindsTest.testFormatAndParentChain` |
| `\`, `.` and `:` inside a name written `\\`, `\.`, `\:` | `KindsTest.testEscaping` (and a dot in a name never collides with a parent boundary) |
| No natural parent: parent `_global` | `KindsTest.testGlobalParent` |
| A test fails if two kinds share a word, a kind has no parent chain, or an identifier is built from a GUID, file name, timestamp or hash | `KindsTest.testRegistryRules`: words unique ignoring case; every kind has parents that are declared; no name-part label is a GUID, UUID, file, timestamp, date or hash |
| Two rows with one identifier: both written, `duplicate_identifier` error | `KindsTest.testDuplicateIdentifiersAreAllWrittenAndReported` |

**Edge cases run:** wrong parent kind, wrong number of name parts, unknown kind and a non-root kind built as a root are each refused (`testRefusesWrongParentOrPartCount`).

**Tests:** 30 passed, 0 failed. Log: `test-logs/story-1-3.log`.

**Decisions**

- **D11. Folders are not placed under their repository.** An estate is one repository's export, so `folder::SALES_DW` is enough. Two repositories with the same folder name in one estate would be reported as `duplicate_identifier`, never silently merged.
- **D12. One kind per object type, whatever its parent.** A transformation is `transformation` whether it sits in a folder (reusable), a mapping or a mapplet. Its qualified name shows where it sits. A mapping and a mapplet of the same name in one folder, each holding a transformation of the same name, would produce one identifier twice; this is reported as `duplicate_identifier` (open point O3).
- **D13. A kind may add no name of its own** (`schedule`, `recurrence`, and the shared kinds `entity`, `tcol`, `scol`). It then takes its parent's qualified name, and the kind word tells the rows apart: `infa-sample::tcol::SALES_DW.DIM_CUSTOMER.CUSTOMER_KEY` is the shared row for `infa-sample::target_field::SALES_DW.DIM_CUSTOMER.CUSTOMER_KEY`.
- **D14. A lineage hop is `<target column>#<n>`** (AD-4). `#` and `@` are not escaped inside names, because AD-8 escapes only `\`, `.` and `:` (open point O4).
- **D15. "Never from a GUID, file name, timestamp or hash" is enforced on the registry.** Each kind declares the labels of its name parts, and a test refuses any label that is one of these. The extractors can only build identifiers through the registry.
- **D16. The three ODI kinds with no natural parent** (`odi_variable`, `odi_sequence`, `odi_user_function`) are declared now, to prove the `_global` rule. The other ODI kinds come with Epic 2.

**Open points**

- **O3.** A mapping and a mapplet with the same name in one folder would give duplicate transformation identifiers (D12). The duplicates are reported, not lost. If a real estate shows this, the fix is separate kinds for mapplet contents.
- **O4.** A name containing `#` or `@` is not escaped (AD-8 escapes only `\ . :`). Identifiers stay unique because the kind word differs, but a reader splitting a hop identifier on `#` must split on the last one.

## Story 1.4: Read a PowerCenter export and list what was not read

**Built:**
- `in.xml.RecordingXml`, the one recording wrapper. It parses with no network access (an external DTD is never loaded), marks every element, attribute and text node read, reports by observation everything not read, and finds attribute values whose raw line breaks XML turns into spaces.
- `infa.ElementSpec` and `infa.PcSpecs`, where each PowerCenter element is declared once; tables and schema files are generated from these declarations.
- `in.powercenter.PcReader`, `infa.Coverage`, `infa.Shortcuts`.
- `core.Estate` (estate folder, files in a fixed order, SHA-256), `core.Options`, `core.Timestamps`, `core.Credentials`.
- The command `java -jar build/inf2py-infa.jar extract <estate> [--out <folder>] [--timestamp <value>]`.

| Acceptance criterion | Proved by |
|---|---|
| `extract estates/infa-sample` writes `kb/infa-sample/` with repository, folder, source, source field, target and target field tables, and prints counts read, skipped, not-read, errors and the folder | `InfaExtractTest.testSampleEstateWritesTablesAndSummary` (runs the jar as a process) |
| Every attribute, element and text node not read is in `unparsed.csv` with a count, found by the wrapper | `testUnreadContentIsFoundByObservation`: an unknown element, its attribute and text, an unknown attribute on a known element, a comment |
| A file that does not parse, or a reference that does not resolve, is an `errors.csv` row; the run continues; exit `3`, else `0` | `testBadFilesBecomeErrorsAndTheRunContinues` (the good file beside the broken one is still read); `testShortcutsAreLinkedOrReported`; exit 0 on `infa-sample` |
| A shortcut and the object it points at are both recorded, with the link | `testShortcutsAreLinkedOrReported`: `ref_object_id` set for a source and a target shortcut; GLOBAL, missing and unsupported-type shortcuts each get an `unresolved_reference` error |
| `coverage.csv` per object type: found and written; `manifest.csv` records `REPOSITORY_VERSION` | `testCoverageAndRepositoryVersion` |
| Exit `2` on a wrong command line or a foreign output folder (Story 1.2) | `testUsageErrorsExitTwoAndWriteNothing` |

**Edge cases run** (log: `test-logs/story-1-4.log`)

- **DTD at an unreachable address:** a fixture with an `http://…invalid/` address parses cleanly, so the parser never tried to fetch it.
- **An empty estate:** 0 files, exit 0.
- **An ISO-8859-1 export with accented names:** the identifiers come out as `F.DÉPENSES.MONTANT_é`, checked cell by cell.
- **An 18 MB export** (the SALES_DW folder repeated 300 times): 13,801 rows in 1.3 seconds, 0.58 GB peak memory.
- **An attribute with a raw line break:** reported as `normalised_whitespace` at line 11.

**Tests:** 37 passed, 0 failed.

**Findings on the samples**

- **`infa-sample-2` exports the folder `SALES_ETL` in four files with different attributes.** Three say "Sales ETL Mappings" (one of them with permissions), one says "Sales ETL Workflows". The two identical ones are merged; the three that differ are all written, with one `duplicate_identifier` error. This is a fault in the sample, not in the extractor, and goes into the confirmation report (Story 1.9).

**Decisions**

- **D17. An object exported again, identical in every column, is written once.** Per-object exports repeat the repository and folder in every file: 8 `REPOSITORY` elements in `infa-sample-2`, all one repository. `coverage.csv` gains a `merged` column, and `difference = found − written − merged`. A repeat that differs in any column is still written twice with a `duplicate_identifier` error (AD-8).
- **D18. Column names are the XML attribute names in lower case** (`dbdname`, `fieldnumber`, `transformation_name`). An expert can match them to the export at once; the schema gives each one a plain meaning and names its XML attribute in the note.
- **D19. Each native row has `row_id` and `parent_id`.** The parent can sit in different tables (a transformation's parent is a folder, mapping or mapplet), so `parent_id` is resolved through the shared `objects` table (Story 1.7).
- **D20. A comment is reported in `unparsed.csv` as `comment`.** It is content the export holds, and the samples' comments describe what they test. Whitespace between elements is not content and is not reported.
- **D21. Files are read when they end in `.xml`.** A file whose root is not `POWERMART` is an error (`not_powercenter`). Other files are listed in the manifest as `skipped_file` (the LICENSE files).
- **D22. A missing name attribute still gives a row** (with an empty name part) and a `missing_name` error, so nothing is dropped.
- **D23. Values are kept as the XML parser gives them.** That is the XML meaning of the file, entities and character references resolved. XML itself turns a raw line break or tab inside an attribute into a space; each place this happens is an error row (`normalised_whitespace`), never a silent change. PowerCenter writes line breaks as `&#xD;&#xA;`, which are kept.

**Open points**

- **O5. The SHORTCUT attributes come from `powrmart.dtd`** (`OBJECTTYPE`, `FOLDERNAME`, `REFOBJECTNAME`, `DBDNAME`, `REFERENCETYPE`, `REPOSITORYNAME`). No public sample or corpus file holds a shortcut, so the fixture is hand-made and unverified against a real export.
- **O6. The reader holds each file in memory** (DOM): about 0.6 GB for an 18 MB file. A real export of several hundred MB may need `java -Xmx4g`, or a streaming reader later.

## Story 1.5: Read mappings, transformations and ports, with exact text

**Built:** declarations for mappings, mapplets, transformations (folder, mapping or mapplet level), transformation properties (`TABLEATTRIBUTE`), ports (`TRANSFORMFIELD`), port properties, port attributes, transformation groups, instances, instance sources, connectors, target load order and mapping variables. `infa.Instances` resolves what each instance uses and checks each connector's ends.

| Acceptance criterion | Proved by |
|---|---|
| Tables for mappings, mapplets, instances, transformations, ports and connectors, including expressions, filter and join conditions, lookup conditions and SQL overrides, router groups and update strategies | `InfaMappingTest.testTablesForEveryMappingObject`, `testExpressionsAreKeptExactly` (SQL override, source filter, filter condition, lookup condition and override, update strategy, router group condition) |
| An expression with leading spaces, one over several lines, one starting with `-` or `=`: the Knowledge Base text is identical to the source | `testExpressionsAreKeptExactly`; `testEveryExpressionEqualsTheSource` (all 7 port expressions of the fixture found verbatim in the raw file) |
| A transformation type no table carries yet (a Java transformation): the row is written with its type, and its unread content is in `unparsed.csv` | `testUnknownTransformationTypeIsWrittenAndItsContentReported` (its `INITPROP` element and `TEMPLATEID` attribute) |

**Edge cases run** (log: `test-logs/story-1-5.log`)

- **Independent cross-check:** every port expression and transformation property in both samples was read again with Python's ElementTree and compared with the Knowledge Base. 81 values in `infa-sample` and 101 in `infa-sample-2`: no mismatch, none missing.
- **Instance resolution:** a source, a local transformation, a reusable transformation, a mapplet, a target, and an instance inside a mapplet each resolve; an instance that uses nothing and a connector from an instance that does not exist are each reported (`testInstancesResolveToTheObjectsTheyUse`).
- **A credential-named mapping parameter** (`$$DB_PASSWORD`): the value is withheld, and the secret appears in no file of the Knowledge Base (`testCredentialNamedParameterIsWithheld`).

**Tests:** 44 passed, 0 failed.

**Findings on the samples**

- **`infa-sample`, `FINANCE_DW.m_GL_TOP_ACCOUNTS`:** in the Union transformation `UN_GL`, four input ports of group AU have the same names as the four output ports. This gives four `duplicate_identifier` errors; both rows of each pair are written. The phase-1 folder `SALES_DW` has no errors.
- **`infa-sample-2`:**
  - Its five mappings have **no `INSTANCE` elements**; their connectors name transformations directly. A PowerCenter export always holds instances, so the sample is simplified. Each such mapping gets one `no_instances` error, and its connectors are written as they are.
  - Its Router stores groups as repeated `TABLEATTRIBUTE` pairs ("Router Group" and "Router Group Condition", twice each) instead of `GROUP` elements. This gives two `duplicate_identifier` errors; both pairs are written, and `position` keeps which condition goes with which group.

**Decisions**

- **D24. Every native table has a `position` column:** the element's place among same-tag siblings, in export order. Rows are sorted by identifier, but order carries meaning in PowerCenter: Expression variable ports are evaluated top to bottom, and paired properties such as Router Group and Router Group Condition belong together by order. `position` is never part of an identifier.
- **D25. A mapping without `INSTANCE` elements gets one `no_instances` error,** not one error per connector (that was 236 rows on `infa-sample-2`). Its connectors are not resolved by guessing that instance names equal transformation names.
- **D26. Instance resolution order:** a transformation instance with `REUSABLE=YES` is looked up at folder level first, else in its own mapping or mapplet, then the other place, then a shortcut of that name. Sources are looked up by `DBDNAME` and name, then a shortcut.
- **D27. Three property tables:** `TABLEATTRIBUTE` under a transformation, `TABLEATTRIBUTE` under a port, and `TRANSFORMFIELDATTR`. Each has its own kind, so equal names never collide.
- **D28. The withheld rule applies to every name/value table:** transformation and port properties, port attributes, and mapping variables (name with default value). Story 1.6 adds the session and workflow tables.

**Open points**

- **O7. Duplicate port names inside one Union transformation:** are they valid in a real export? If they are, a port's identifier must include its group. Today both rows are written with an error, and lineage (Story 1.7) tells them apart by port type.

## Story 1.6: Read sessions, workflows, links and parameters, with credentials withheld

**Built:**
- Declarations for sessions, session instances (per-instance overrides), session extensions (readers and writers), connection references, configuration references, session configurations, attributes (the named settings of sessions, configurations, tasks, workflows and connections), tasks, task values, workflows, worklets, task instances, workflow links, workflow variables, schedulers, schedules, recurrences, and database and FTP connections.
- `infa.ParameterFiles` (`.prm` files) and `infa.Workflows` (what sessions and task instances run; link ends).

| Acceptance criterion | Proved by |
|---|---|
| Tables for sessions and their overrides (source filters, SQL overrides, connections), workflows, worklets, tasks, links with conditions, and parameters with their `.prm` values, each value exact | `InfaWorkflowTest.testTablesForSessionsWorkflowsAndParameters`, `testSessionOverridesAndConnections`, `testWorkflowsLinksAndTaskInstances`, `testParameterFilesKeptExactly` |
| A parameter, variable or connection attribute whose name contains a credential word: row kept, value empty, `withheld` `true` | `testCredentialsAreWithheldEverywhere`: a parameter-file value, a session attribute, a connection attribute, and a command value named `api_token`. A test reads every CSV and finds none of the five planted secrets. An undeclared `PASSWORD` attribute is listed as not read with the value `(withheld)` |

**Edge cases run** (log: `test-logs/story-1-6.log`)

- **A parameter file with CR LF line ends:** CR removed, trailing spaces kept.
- **Unusual parameter lines:** a value holding `=` is split at the first one only; a line before any section gets a `parameter_outside_section` error; a comment and a line that is not name=value go to `unparsed.csv`.
- **A Start task:** refers to nothing, and is not an error.
- **References that point at nothing:** a task instance that runs nothing and a link to nothing are each reported.
- **Three defects found by hand and fixed, with a regression test (`testParameterFileWithByteOrderMarkOrLatin1`):**
  - A parameter file starting with a byte-order mark lost its first `[Global]` heading.
  - A Latin-1 file was silently corrupted (`Köln` became `K�ln`).
  - Parameter files were not counted as files read in the summary.

**Tests:** 50 passed, 0 failed. On both samples, every `coverage.csv` difference is now 0.

**Findings on the samples**

- **`infa-sample`, `SALES_DW.s_m_FACT_INVOICE`:** the session runs the mapping `m_FACT_INVOICE`, which is not in the export; the session's own description says "mapping not in this export". One `unresolved_reference` error. This session is part of `wf_NIGHTLY_SALES`, the phase-1 group, so step 2 must raise it as an open question. That is a planned test of the no-guessing rule.
- **`infa-sample-2`:**
  - Five sessions of `WF_COMPLEX_FINANCE_ETL` run mappings that are not in folder FINANCE_ETL (`M_LOAD_BALANCES`, `M_LOAD_FX_RATES`, `M_RECONCILE_TOTALS` and `M_VARIANCE_REPORT` are not exported at all; `M_COMPLEX_MULTI_SOURCE` is in folder ADVANCED_ETL). Five `unresolved_reference` errors.
  - Its Assignment task repeats the pair "Assignment Variable" and "Assignment Expression" three times. This gives two `duplicate_identifier` errors; `position` keeps the pairs together.

**Decisions**

- **D29. A parameter file is any `.prm` file in the estate,** usually under `parameters/`.
  - A line is a heading (`[section]`), `name=value` (split at the first `=`), a comment (`#`, `;`, `//`), blank, or other text. Comments and other text go to `unparsed.csv`.
  - The name is trimmed; the value is kept exactly, except its line ending.
  - The identifier is the section and the name (AD-8 allows no file name), so the same section and name in two parameter files is a `duplicate_identifier` error: a person must say which file applies (open point O8).
- **D30. A parameter file that is not UTF-8 is read byte for byte as ISO-8859-1, with a `not_utf8` error.** Nothing is lost, and a person confirms the real encoding. A leading byte-order mark is dropped.
- **D31. Task-instance resolution follows D26:** reusable first at folder level, otherwise inside its workflow or worklet. A session's mapping is looked up in the session's own folder; a mapping in another folder is not searched for.
- **D32. `CONNECTIONREFERENCE.VARIABLE` and `CONNECTIONNAME` are kept as exported,** such as `$DBConnection_TGT`. The connection a variable stands for is set in a parameter file and is not resolved by the extractor.

**Open points**

- **O8. Two parameter files with the same section and parameter** (such as a dev and a prod file) are reported as duplicates. Which file a session uses is in its `Parameter Filename` attribute; linking the two is not done.
- **O9. Session attributes, task attributes and connection attributes share one `attributes` table** (one kind, `attribute`). This keeps one place to look for every setting; the parent's kind is in `objects` (Story 1.7).

## Story 1.7: Write the shared layer and column lineage

**Built:** `shared.SharedTables` (the six tables of AD-4, exactly), `infa.SharedLayer` (objects, dependencies, entities, target and source columns), `infa.Lineage` and `infa.Expressions` (column lineage), `core.Index`. Every native table's `parent_id` now refers to `objects.row_id`.

| Acceptance criterion | Proved by |
|---|---|
| `objects` (one row for every native row), `dependencies`, `entities` with complexity counts, `target_columns`, `source_columns`, `column_lineage`, with exactly the columns of AD-4 and layer `shared` | `InfaSharedLayerTest.testSharedTablesHaveExactlyTheColumnsOfAd4`, `testDependenciesAndEntities` |
| One row per hop from the target (hop 1) to the source columns, through every transformation and mapplet, with the expression and the native row at each hop | `testPassThroughToTheSourceColumn`, `testExpressionsVariablePortsAndLiterals`, `testRouterAndMapplet` |
| A target column fed by a constant, sequence or variable still has a row giving the reason | `testValuesThatStartWithoutASourceColumn`: a constant, a sequence, a mapping parameter, an unconnected lookup |
| Every `objects` row points at a native row, every native row has an `objects` row, every reference in the shared tables resolves | `testIntegrityOnEveryEstate`, on both samples and four fixtures: value by value for every declared reference (`RefCheck`), and for every member of `entities`' identifier lists |

**Edge cases run** (log: `test-logs/story-1-7.log`)

- **A running total** (`v_RUN = v_RUN + A`) ends, after one pass through the variable port, at `S.A`.
- **A Java transformation** ends the path with a `lineage_stops` error. **An input port nothing feeds** ends it with a `lineage_break` error. **A column nothing loads** has no rows.
- **The Union with duplicate port names in `infa-sample`:** each output is traced to the ports of both input groups.
- **The phase-1 folder `SALES_DW`:** of its 18 target columns, 16 reach a source column and 5 have a value that starts inside the mapping (a sequence, a lookup return, a Normalizer or Stored Procedure). A column loaded by two mappings can have both.
- **The 18 MB export:** 312,002 rows in 2.5 seconds, 1.0 GB peak memory.

**Tests:** 58 passed, 0 failed.

**Decisions**

- **D33. How lineage is followed:**
  - from a target field back along connectors;
  - through pass-through (input/output) ports;
  - from an output or variable port to the ports and mapping parameters its expression names;
  - from a Router output to its `REF_FIELD`;
  - from a Union output to the port at the same place in each input group;
  - into a mapplet through its Output transformation, and out through its Input transformation to the mapping's connector.

  A path ends at a source column, or where a value starts. The last row then has an empty `from_object_id`, and its `to_object_id` and `expression` show why: a constant, a sequence or Rank index, a lookup's return, or an input nothing feeds. AD-4 fixes the columns, so there is no separate reason column; the schema note on `from_object_id` says how to read it.
- **D34. Lineage stops, with a `lineage_stops` error, at transformations whose logic is not in their ports:** Java, Custom, Stored Procedure, External Procedure, XML parser, generator and source qualifier, HTTP, SQL, Unstructured Data, Normalizer, Web Service Consumer and Data Masking. Their logic must be described from their own definition (step 5). Normalizer is on the list to be safe (open point O10).
- **D35. A lookup's return value starts at the lookup port.** The lookup table is a property of the transformation (`Lookup table name`), not a source definition, so it is not a source column. An unconnected `:LKP.` call gives a row from the lookup transformation, and the call's arguments are followed like any other reference.
- **D36. Names in an expression** are the identifiers outside string literals and `--` or `//` comments.
  - They are matched against the same transformation's ports: exact case first, then any case, as PowerCenter ignores case.
  - `$$` names are matched against mapping parameters and variables.
  - Anything else (functions, keywords, built-ins such as `SESSSTARTTIME`) is not followed.
- **D37. `objects` has one row per distinct identifier.** A duplicate identifier in a native table is reported once, for that table. `objects.name` is the `name` column, or the naming attributes joined with `.` (a connector is `FROM.FIELD.TO.FIELD`).
- **D38. Dependencies:**
  - a mapping or mapplet `reads_source`, `writes_target`, `uses_mapplet` or `uses_transformation` (reusable transformations only; its own transformations are children);
  - a shortcut is `shortcut_to` the object it stands for;
  - a session `runs_mapping`, `uses_config` and `uses_connection` (when the connection object is in the export);
  - a workflow or worklet `runs_task`.

  One row per pair; several kinds for one pair are joined with `|`.
- **D39. Entity counts** cover the mappings that write the target and every mapplet they use, at any depth:
  - transformation instances;
  - lookups among them;
  - ports with an expression other than their own name;
  - non-empty SQL overrides, source filters, user-defined joins, lookup overrides and pre/post SQL, in the mappings and in the sessions that run them;
  - mapping parameters and variables.

  `custom_km_count` is 0 for Informatica.
- **D40. Lineage rows are numbered per target column**, across all the mappings that load it, in the order they are traced. The number is not zero-padded (AD-4 says `#<n>`); sort by the number after the last `#`.

**Open points**

- **O10. Normalizer lineage is not followed** (D34). Its output ports do map to input occurrences, so a later version could follow them.
- **O11. A Source Qualifier with a SQL override:** lineage follows the connectors, but the SQL decides what the values really are. `entities.sql_override_count` shows where this applies, and the as-is (step 5) must describe the SQL.

## Story 1.8: Look rows up with `find`

**Built:** `in.kb.FindCommand` (one command, compiled into every jar, reading any Knowledge Base or slice through its schema files) and `in.kb.Citations`. It is wired into the infa jar: `java -jar build/inf2py-infa.jar find <folder> <table> (--id <id> | --name <pattern> | --where <column>=<value>)`.

| Acceptance criterion | Proved by |
|---|---|
| `--id`, `--name` or `--where` prints CSV: a header, at most 50 matching rows each with a `citation` column (`[kb:<id>]`, escaped as in AD-13), and `more: <n>` when more matched | `FindTest.testById`, `testByNamePatternIgnoringCase`, `testByColumnValue`, `testAtMostFiftyRowsThenMore`, `testCitationEscapesBackslashes` |
| An unknown table or column: names those that exist (from the schema), exit `2` | `FindTest.testUsageErrorsNameWhatExists`, which also covers `--name` on a table with no name column, `--id` on a table with no Row identifier, no filter, two filters, `--where` without `=`, and a folder that is not a Knowledge Base; nothing goes to standard output on a usage error |

**Edge cases run** (log: `test-logs/story-1-8.log`): accented names printed correctly with `LANG=C` (output is always UTF-8); a `--where` value holding `=` is split at the first `=`; a multi-line expression stays one CSV record.

**Tests:** 64 passed, 0 failed.

**Decisions**

- **D41. `--name` matches the `name` column with `*` (any run) and `?` (one character), ignoring case.** An agent may not know a name's exact case; Row identifiers keep it. `--id` and `--where` are exact.
- **D42. A table with no Row identifier** (errors, unparsed, coverage, manifest, schema) gets an empty citation; `--id` on it is a usage error.
- **D43. `find` is one class in `in.kb`, compiled into all three jars,** so every jar answers the same way (AD-12). The rule from Story 3.1 (a whole Knowledge Base only with `--step 1`) is added there, when slices exist.

## Story 1.9: Confirm the Informatica extractor against the samples

**Built:** `./build.sh confirm-infa` (`ConfirmReport`). It extracts both Informatica samples, compares three counts per object type, explains every error and every not-read row, checks byte-identical reruns, and writes `Documents/implementation-artifacts/kb-confirmation-infa.md`. The three counts are:

- **raw:** a plain text count of start tags, made without an XML parser;
- **found:** what the parser saw;
- **written + merged:** what the Knowledge Base holds.

Both samples are also extracted into `kb/infa-sample/` and `kb/infa-sample-2/`, which are git-ignored.

| Acceptance criterion | Proved by |
|---|---|
| The report gives, per estate and object type, the source count and the Knowledge Base count, every difference with its explanation, and the errors and not-read rows | `kb-confirmation-infa.md`: 32 object types in `infa-sample` and 29 in `infa-sample-2`, every difference 0; 7 and 15 errors, each with a reason; 4 and 21 not-read rows, all comments |
| Every difference is explained or fixed | `ConfirmTest.testRawCountsEqualParserCountsAndEveryDifferenceIsZero`: the raw count equals the parser's for every type, `found = written + merged` for every type, and every element type in the files is in `coverage.csv` |
| The same estate extracted twice with the same `--timestamp` is byte-identical | `ConfirmTest.testRerunsAreByteIdentical` (51 and 52 files) and `testRerunIntoTheSameFolder` |
| The Operator's confirmation is recorded in the report; Epic 1 is not done until it is | **Waiting for Kamal.** The report ends with an empty confirmation section. Rerunning `confirm-infa` after a confirmation keeps it and adds a note to re-check |

**Tests:** 67 passed, 0 failed. Log: `test-logs/story-1-9.log`.

**Status:** `review` in `sprint-status.yaml`. Story 1.9 and Epic 1 close when Kamal confirms the report.

**Decisions**

- **D44. "Source count" is checked two ways:** the parser's own count, and a plain text count of `<TAG` start tags outside comments and CDATA. Two independent counts that agree are stronger evidence than one count compared with itself.
- **D45. The report generator is test code** (`src/test/java/inf2py/ConfirmReport.java`), run by `./build.sh confirm-infa`. It is not shipped in any jar; it uses the jars exactly as the Operator would.

## Independent review of Epic 1, and fixes

After Story 1.9, a separate reviewer (a subagent given the code, the stories, the spine and decisions D1 to D45, but not my conclusions) read the Epic 1 code and tried to break it on throwaway inputs. It reported 13 findings, 10 reproduced. All 13 are fixed. `ReviewFindingsTest` holds one regression test per finding, built from the reviewer's own inputs. Log: `test-logs/review-epic-1.log`.

| # | Finding | Fix |
|---|---|---|
| 1 | A credential value on an element the reader does not know (a NAME/VALUE pair named `db_password`, a `<PASSWORD>` element) was shown in `unparsed.csv` | An element is sensitive when its tag or its NAME attribute looks like a credential, and so is everything inside it. No value of a sensitive element is shown |
| 2 | Two repositories with the same folder name were merged silently (D11 says they must be reported) | The repository is part of the identical-repeat comparison (D17), so the folder and its contents are written twice with `duplicate_identifier` errors |
| 3 | Lineage lost the path through a second instance of the same mapplet | The walk's memory holds the full mapplet stack, not just its depth |
| 4 | Lineage lost an edge when two ports share one upstream port | The hop row is always written; the memory only stops the walk going further upstream twice |
| 5 | An undeclared entity (`&undeclared;`) was silently dropped from a value | Entities are no longer expanded, and a raw-text scan reports every named entity that is neither one of XML's five nor declared in the file (`xml_problem`) |
| 6 | A GLOBAL shortcut was linked to a local object of the same name | A GLOBAL shortcut is resolved only when its repository is in the estate; otherwise it is an `unresolved_reference` |
| 7 | A `:LKP.` call could resolve to a transformation in another folder, ignoring case | Only the mapping's own instances and transformations, then its own folder: exact case first, then any case |
| 8 | An undeclared `$$` name in an expression was dropped from lineage without an error | A row where the value starts, and a `lineage_break` error |
| 9 | Cipher text was never withheld (AD-7) | `Credentials.looksLikeCipher` withholds a value of 16 or more base64 or hex characters with no space and with upper case, lower case and digits (D46) |
| 10 | An output folder inside the estate made the next run read its own output | Refused with exit `2` |
| 11 | A row whose mapping or workflow could not be identified was skipped silently | An `unresolved_reference` error |
| 12 | The whitespace scan assumed UTF-8 | The raw text is read in the file's own encoding |
| 13 | `coverage.csv` named one table for both kinds of `TABLEATTRIBUTE` | Coverage is split by parent where a tag goes to several tables (`TABLEATTRIBUTE under TRANSFORMFIELD` and `TABLEATTRIBUTE under TRANSFORMATION`) |

**After the fixes:**
- 78 tests pass.
- Both samples give the same errors as before. `confirm-infa` still reports every difference explained and every rerun byte-identical, and the confirmation report was regenerated.

**Decisions**

- **D46. Cipher text is recognised by shape:** 16 or more characters with no space, only base64 or hex characters, and upper case, lower case and digits all present. A value wrongly taken for cipher text is withheld and flagged `withheld`, so a person sees it. A real secret is never shown. GUIDs (lower-case hex with dashes), paths, expressions and ordinary codes do not match.
- **D47. An element is sensitive when its tag or NAME attribute looks like a credential, and so is everything inside it.** Nothing inside a sensitive element is ever shown, whether it was read or not.

## Stories 2.1 to 2.3: Read an ODI estate (models, topology, mappings, knowledge modules, packages, scenarios, load plans)

The three stories share one reader, so they were built together and are reported together, criterion by criterion.

**Built:**
- `in.odi.OdiReader`, which reads `SunopsisExport` files through the recording wrapper.
- `odi.OdiFields`: the fields of the 62 ODI classes seen in real exports, generated once.
- `odi.OdiSpecs`: per class, its table, kind, parent links, name parts and links to resolve.
- `odi.OdiTables`, the 59 native tables.
- `odi.OdiModel`: identities, texts, links, the knowledge-module origin, and the load-plan step's scenario.
- `odi.OdiCoverage` and `odi.OdiShared` (the `objects` table, needed by every `parent_id`).
- The ODI kinds in `core.Kinds`, `Kinds.unresolved`, and the commands `java -jar build/inf2py-odi.jar extract` and `find`.

| Story | Acceptance criterion | Proved by |
|---|---|---|
| 2.1 | `extract estates/odi-sample` writes models, datastores, columns, keys and topology (data servers, logical schemas, contexts), and prints the counts and the folder | `OdiExtractTest.testSampleWritesModelsDatastoresColumnsKeysAndSummary` (27 files, 0 errors), `testTopologyTables` (the sample has no topology; the fixture does) |
| 2.1 | Every `Object class` and `Field name` is either carried by a table or listed in `unparsed.csv` with a count | `testEveryClassAndFieldIsCarriedOrListed`: an unknown class, an unknown field, a text nothing points at; on the sample, every coverage difference equals exactly what `unparsed.csv` lists |
| 2.1 | Bad XML and unresolved references are errors (exit `3`); `coverage.csv` per class; `OdiVersion` and `RepositoryVersion` in the manifest | `testErrorsExitCodeCoverageAndManifest` |
| 2.1 | A connection password, cipher text, or a credential-named field: row kept, value empty, `withheld` `true` | `testCredentialsAndCipherTextAreWithheld`: `Pass`, `JndiPwd`, `ConfPassw`, an encrypted text, the export's key vector; no planted secret in any file |
| 2.2 | Tables for mappings, reusable mappings, components, attributes, connections, expressions, and physical nodes with the knowledge module each uses | `testMappingTables`: the physical node reaches its knowledge module through its map reference; a knowledge module not exported is not linked, and its name stays |
| 2.2 | An expression or filter with leading spaces, several lines, a leading `-` or `=`: identical to the source | `testExpressionsAreKeptExactly`, which also finds every expression of the fixture verbatim in the raw file |
| 2.3 | Knowledge modules with their text and options, packages and steps (order, ok and ko links), scenarios, load plans and steps, variables, sequences, user functions; standard or custom only where the export says so | `testKnowledgeModulesProceduresAndTasks`, `testPackagesScenariosAndLoadPlans` |
| 2.3 | A global variable, sequence or user function has parent `_global`; a scenario is `<name>@<version>` | `testGlobalObjectsUseGlobalParent`, `testPackagesScenariosAndLoadPlans` |

**Edge cases run** (log: `test-logs/story-2-1-to-2-3.log`)

- **The public sample:** 27 files, 8,398 rows, 0 errors. Every difference is a class not read on purpose, listed with its count.
- **The wider test corpus `~/etl-corpus/checkmate-odi`** (no licence, read only, never copied):
  - 197 files, 27,191 rows, 6 seconds, 2.3 GB peak memory.
  - 2,872 `duplicate_identifier` errors. The corpus holds the same objects exported more than once, from different times or repositories: a column's duplicates differ only in `last_date` and `int_version`, and a map property's in internal numbers. They are reported, not merged.
  - 17 `unresolved_reference` errors: topology Actions exported without their action group.
- **Repeated objects across files:** `SnpProject` and `SnpFolder` appear in every file of the sample and are merged as identical repeats.
- **The sample's encoding:** its files declare ISO-8859-9 and are read in that encoding.
- **Three problems found while building and fixed before the tests:**
  - ODI writes "no value" as `<![CDATA[null]]>` for numbers, which made parent lookups fail (D49).
  - Text columns were misnamed with a leading underscore.
  - Adding objects one at a time rebuilt the index each time, which is quadratic.

**Tests:** 89 passed, 0 failed.

**Decisions**

- **D48. The field lists of the 62 ODI classes were generated once from the exports seen** (the public sample and the test corpus): class names, field names and Java types only. A field not in the list is reported as not read. Key fields have written meanings; the others say "the ODI field X (type), exactly as exported" and name the class and field in the schema note (open point O12).
- **D49. ODI's null:** a plain `null` means no value, for every type, and so does `<![CDATA[null]]>` for every type except `java.lang.String`, where the word null is kept as written. No value becomes an empty cell.
- **D50. ODI identifiers follow ODI's own parent chain by name; internal numbers are never used.**
  - Projects, models, technologies, data servers, logical schemas and contexts are roots.
  - A datastore is `<model code>.<name>`, which is also how mappings refer to it (`EDW.CUSTOMER_D`).
  - A task is its knowledge module plus its order number (`OrdTrt`), because task names repeat.
  - A package step and a scenario step are numbered by `Nno`; a scenario task by `Nno` and `ScenTaskNo`.
  - Expressions, map references and physical expressions have no name and are numbered among their siblings in export order.
  - A scenario is `_global.<name>@<version>`.
  - A function implementation is named by its technologies (`GENERIC_SQL+ORACLE`).
  - An object whose parent is not in the estate gets `_unresolved.<name>` and an error, never a guessed parent.
- **D51. The export's encryption key material** (`keyVect`, `exportKeySalt`, `exportKeyHash`) is read and never written. The manifest records `cipher_text` (`containsCipherText`) and the algorithm.
- **D52. Three classes are not read and are listed with their counts:**
  - `SnpFKXRef`: the export's own cross-reference bookkeeping. Its qualified names repeat across mappings and carry no logic; reading it produced 228 noise errors on the sample. **Amended by D110:** it is now read, not as a table, to resolve each file's internal numbers.
  - `SnpConvDt`: 43,334 technology data-type conversion rules in the corpus, not needed for migration.
  - `SnpOrigTxt`: which repository column a text came from.
- **D53. Texts are placed in their owners' rows** as `<field>_text` columns, such as a task's `def_text` or a column's `col_desc_text`. Master-repository (topology) owners read `SnpMtxt`; the others read `SnpTxtHeader`. An encrypted text (`Enc` not 0) is withheld. A text no object points at is listed as not read.
- **D54. ODI's internal numbers are kept as columns.** The links that matter are also given as Row identifiers (`<field>_id`, such as `i_ref_map_attr_id` or `i_tgt_comp_km_id`).
  - A map reference is resolved first by its internal number within the estate, then by its qualified name: a datastore by model code and name, a knowledge module only by a unique name, a context, a logical schema.
  - An object not in the estate is not linked, and its qualified name stays.
- **D55. `km_origin`** is `standard` for `IsSeeded` 1 and `custom` for `IsSeeded` 0; otherwise it is empty, and always empty for a procedure.
- **D56. Identical repeats** are merged by class, internal number and every field value (as D17).
- **D57. What ODI values are withheld:**
  - credential-named fields, `Pass`/`Passw` and encryption-key fields;
  - cipher-like values (D46), except in internal-number, hash and GUID fields, which never hold secrets.

**Open points**

- **O12. Most ODI field meanings are generic** (D48). ODI publishes no repository schema, and meanings were written only where they could be checked against the exports. Better meanings need ODI documentation or an ODI expert.
- **O13. Topology Actions without an action group** (17 in the corpus) are written under `_unresolved` with errors. A real topology export may show where they belong.
- **O14. The ODI reader holds each file in memory** (DOM): 2.3 GB for the corpus, because of 43,000 data-type rows. A real master-repository export may need `java -Xmx4g` (as O6).

## Story 2.4: Write the shared layer for ODI, and `find`

**Built:**
- `odi.OdiShared`: objects, dependencies, entities, target and source columns.
- `odi.OdiLineage`: column lineage through expressions, expression references and reusable mappings.
- The odi jar's `find`, the same class as the infa jar's (D43).

| Acceptance criterion | Proved by |
|---|---|
| `objects`, `dependencies`, `entities`, `target_columns`, `source_columns`, `column_lineage` with exactly the AD-4 columns; `mapping_ids` and `workflow_ids` hold the mappings and the packages or load plans that run them | `OdiSharedLayerTest.testSameShapeAsInformatica`, `testEntities` (the fixture's target: its mapping, the package that runs it, and the load plan that runs the package's scenario) |
| `dependencies` records package step → scenario, scenario → mapping, mapping → reusable mapping, mapping → knowledge module | `testDependencies`: all four, plus step → mapping, step → procedure, scenario → package, load plan step → scenario, and mapping → datastore (read or written) |
| One lineage row per hop through every component back to the source attributes, with the expression at each hop | `testLineageThroughExpressionsToSourceColumns`, `testLineageThroughAReusableMapping` (on the sample: target → staging component → reusable mapping output → its `CASE` expression → source attribute → source column, 7 hops) |
| Comparing an Informatica and an ODI Knowledge Base: columns and schema rows of the shared tables identical; every reference resolves | `testSameShapeAsInformatica`, `testIntegrityOnEveryOdiEstate` |
| The odi jar's `find` behaves exactly as the infa jar's | `testFindBehavesTheSameInBothJars`: same output, exit code and message for four queries, including an unknown table and the `more:` line |

**Edge cases run** (log: `test-logs/story-2-4.log`)

- **The sample:**
  - 810 lineage rows for 262 target columns; 236 reach a source column, and 8 have a value that starts inside the mapping (a constant or a sequence).
  - 18 entities.
  - Five `lineage_break` errors, each a sequence an expression uses but the export does not hold (`JUMP.CUSTOMER_KEY.NEXTVAL` and others). `COMPANY_D` uses the `CUSTOMER_KEY` sequence, a quirk of the sample worth a question at step 5.
- **The corpus:** 11,891 lineage rows with no lineage break, in 6 seconds.
- **Two problems found while building and fixed:**
  - References to user functions were reported as breaks; a function name is not a value.
  - The outputs of a `REUSABLEMAPPING` component were dead ends (24 breaks on the sample) until they were linked to the reusable mapping's `OUTPUTSIGNATURE` inputs.

**Tests:** 96 passed, 0 failed.

**Decisions**

- **D58. ODI lineage:**
  - A target column is an attribute, with an expression, of a written DATASTORE or FILE component; a component is written when its attributes have expressions. The column is found through the attribute's data map reference, else by name.
  - Each expression is followed through its references (`SnpMapExprRef`):
    - to the attribute named, and through that attribute's own expressions;
    - from a reusable mapping component's output into the reusable mapping's `OUTPUTSIGNATURE`, and from its `INPUTSIGNATURE` back out to the calling component's input of the same name;
    - to a source DATASTORE or FILE attribute, then its column.
  - What a reference stands for:
    - a variable or sequence ends the path at that object (with a `lineage_break` when it is not in the estate);
    - a user function or a component name is not a value and is not followed;
    - an expression with no reference is a constant.
- **D59. ODI dependencies:**
  - a package step `runs_mapping`, `runs_procedure` and `uses_variable` through its links, and `runs_scenario` when its command is `OdiStartScen -SCEN_NAME=… -SCEN_VERSION=…` (a version of -1, or none, links only when a single version exists);
  - a scenario is `scenario_of` its mapping, package, procedure or variable;
  - a load plan step `runs_scenario`;
  - a mapping `uses_mapping` (reusable), `uses_knowledge_module`, `reads_datastore` and `writes_datastore`.
- **D60. ODI entity counts:**
  - transformations are the components other than datastores, files and signatures;
  - lookups are LOOKUP components;
  - expressions are those other than a single bare reference;
  - `custom_km_count` is the knowledge modules used whose `km_origin` is `custom`;
  - `parameter_count` is the distinct `#VARIABLE` references;
  - `sql_override_count` is 0, because an ODI mapping has no SQL override (custom SQL lives in procedures and knowledge modules, counted separately).

  Counts cover the mapping and every reusable mapping it uses.

**Open points**

- **O15. In the public ODI sample, no load plan or package reaches `CUSTOMER_D`** (or any dimension). The load plan runs the scenario `TEST_PACKAGE`, which is not in the export, and the sample's package has no steps. The phase-1 ODI group agreed for Epic 3 onwards is "one dimension with the load plan that runs it", so Kamal needs to decide: take the dimension's mapping without a load plan, or supply the missing scenario.


## Story 2.5: Confirm the ODI extractor against the samples

**Built:** `./build.sh confirm-odi` (`ConfirmReport.odi`). It extracts `estates/odi-sample`, and `~/etl-corpus/checkmate-odi` when present, and writes `Documents/implementation-artifacts/kb-confirmation-odi.md`. Both samples are also extracted into `kb/odi-sample/`.

| Acceptance criterion | Proved by |
|---|---|
| The report gives, per estate and object class, source and Knowledge Base counts, every difference with its explanation, every not-read class and field with its count, and the errors | `kb-confirmation-odi.md`. On the sample: 34 classes, the raw count equal to the reader's for each, differences only for the classes not read by D52, no field not read, 5 errors explained. On the corpus: 62 classes, differences only for D52, errors summarised by kind and table |
| A missing `~/etl-corpus` is reported as skipped, not as a failure | Run with a home folder holding no corpus: exit 0, and the report says "not present on this machine: skipped (not a failure)" (log) |
| The same estate extracted twice with the same `--timestamp` is byte-identical | `OdiExtractTest.testRerunIsByteIdentical`; the report checks the sample (71 files) and the corpus |
| The Operator's confirmation is recorded; Epic 2 is not done until it is | **Waiting for Kamal.** The report ends with an empty confirmation section |

**Tests:** 97 passed, 0 failed (`ConfirmTest.testOdiRawCountsEqualReaderCounts` added). Log: `test-logs/story-2-5.log`.

**Status:** `review`. Story 2.5 and Epic 2 close when Kamal confirms the report.

**Decisions**

- **D61. The corpus section of the ODI report holds counts, class names and table names only.** The corpus has no licence, so no object name, value or example from it is written into the repository.

# Epics 3 to 5

*Started 27 November 2026. Kamal asked for Epics 3, 4 and 5 to be built with good testing, every call recorded, while he is away; he reviews on his return. Decisions go on from D62, open points from O16.*

Planning decisions taken before the build, recorded in the planning documents: HCM inputs moved to `estates/hcm/<estate>/` (Informatica and ODI kept separate); option B (BI Publisher export) is the main Fusion column list; governance approves Oracle content; landing layout written when step 4 closes; history like for like, with `history.csv` (migration plan, open decisions 3 to 7). These were Kamal's answers or calls he left to the build.

## Stories 3.1 and 3.2: Slice a group for a step; cut work units and packets

**Built:** `slice` in both tool jars (`inf2py.slice`: `SliceCommand`, `Selection`, `Units`, `Packets`, `SliceTables`), `in.kb.KbFolder` (reads any Knowledge Base or slice through its own schema files), and `find --step 1`.

```
java -jar build/inf2py-infa.jar slice kb/<estate> --step <step> --group work/<estate>/<group> [--r12-list <csv> | --rows <csv>] [--packet-limit <n>] [--timestamp <value>]
```

| Acceptance criterion | Proved by |
|---|---|
| `slice --step <step> --group` writes `slice/<step>/` with the Knowledge Base's file names and columns and only the group's rows, shared-layer rows and `group_members.csv` (`row_id, object_id, reason`) | `SliceTest.testGroupSliceHoldsTheGroupAndItsOrchestrationOnly`, `testSliceHasTheKnowledgeBaseNamesColumnsAndItsOwnSchemaAndManifest` |
| The slice has its own manifest recording the arguments, schema files listing exactly its tables, `errors.csv` and `unparsed.csv` limited to its rows | Same tests; the manifest has `slice` entries (step, selection, selection file and its SHA-256, packet limit, group, the Knowledge Base manifest's SHA-256). `errors.csv`: only the group's objects. `unparsed.csv`: see D62 |
| `--r12-list` or `--rows`: the slice holds those rows and what they depend on, its units per AD-11 | `testR12ListAndRowsSelections`: one unit per source table; a listed column is in the packet, an unlisted one is not; a row the Knowledge Base lacks is a `selection_not_found` error and exit code 3 |
| `find` on a slice answers from the slice only; on a whole Knowledge Base only with `--step 1` | `testFindAnswersFromTheSliceOnly`, `FindTest.testWholeKnowledgeBaseNeedsStepOne` |
| A rerun on unchanged input is byte-identical; other steps' slices are untouched | `testRerunIsByteIdenticalAndOtherStepsAreUntouched`, and by hand: 55 files identical |
| `units.csv` and one packet per unit under `packets/<nnnn>.txt`, each fact followed by its citation, files named by number | `testUnitsArePacketsOfTheirMappingSplitAlongStructure`, `testStepsCutTheirOwnUnits` |
| A unit over the limit is split along its structure, never inside a transformation; each part begins with a summary of the other parts | Same test, at a 20,000-character limit: `m_FACT_ORDER_DAILY` (68,156 characters whole) becomes several parts, none over 20,000, each with "Other parts of this unit"; the aggregator's ports stay with it |
| A test mapping larger than the limit: no packet exceeds the limit, and every fact of the unit is in exactly one packet | Same test: every heading line of the whole packet appears exactly once across the parts |

**Edge cases run by hand** (log `test-logs/story-3.1-3.2.log` holds the full test run):

- `wf_NIGHTLY_SALES`'s three mappings: 410 objects, 3 units (47,789 / 68,156 / 13,901 characters at the default limit). The slice carries the three Knowledge Base errors of its objects, including the session `s_m_FACT_INVOICE` whose mapping is missing.
- Step 1: one unit per entity loaded (`DIM_CUSTOMER`, `FACT_ORDER_DAILY`, `FACT_ORDER_DAILY_CANCELLED`). The `DIM_CUSTOMER` packet shows that `m_ORPHAN_EXPORT` also loads it and is not in the group.
- Step 5: the three mappings, then `wf_NIGHTLY_SALES` (15,159 characters) with its sessions, tasks, links and parameters.
- ODI `Load ACCOUNT_D`: 313 objects. Step 2 gives the mapping in 2 parts (81,539 + 36,799) and the reusable mapping `Extract ACCOUNTS` as a unit of its own (91,021); step 1 gives only `ACCOUNT_D`.
- An 8,000-character limit: a small mapping then needs so many parts that the summary of the other parts alone passes the limit. The slice still writes, reports each such packet as `oversize_unit_part` and exits with 3 (O16).
- Step 3 without `handout.csv`: refused, exit 2. A selection naming an unknown row: `selection_not_found`, exit 3. A group folder under another estate, a step not yet supported, a limit under 1,000, slicing a slice, a non-empty folder not written by these jars: each refused with exit 2, nothing written.

**Tests:** 107 passed, 0 failed (9 new slice tests, 1 new find test; `BuildTest` and `ArchitectureTest` updated for the new package). One test expectation was wrong (it named a port `TOTAL_AMOUNT`; the sample's port is `GROSS_AMOUNT`) and was corrected; the code was right.

**Status:** `done`.

**Decisions**

- **D62. A slice keeps every row of the Knowledge Base's `unparsed.csv`.** Unparsed rows describe source files, not objects (AD-6), and no table records which file an object came from, so they cannot be limited to the slice's objects honestly. They are few. `errors.csv` is limited to the slice's objects.
- **D63. One slicer for both tools, in package `inf2py.slice`, compiled into the infa and odi jars only.** It reads the Knowledge Base through its own schema files and the shared layer, so it needs no tool code, and AD-11's "the tool jar that wrote the Knowledge Base cuts slices" still holds. `ArchitectureTest` forbids the common jar from using it.
- **D64. `slice` exits with 3 only for its own problems** (a selection row not found, an oversize packet). Errors the Knowledge Base already had are carried into the slice for the agent to read, and are counted separately in the summary line.
- **D65. What a group slice holds.** The chosen mappings; everything they depend on; everything that runs a member (session, workflow, package step, load plan step), with the workflow's whole content; every part of a member; the parents of members (row only); PowerCenter parameters of the `Global` section and of sections naming a member workflow, worklet or session. A mapping is pulled in only when chosen or used as a reusable mapping, never because a member workflow also runs it. So `s_m_FACT_INVOICE` is in the group (the workflow runs it), and its missing mapping is reported, not silently dropped.
- **D66. `--group` is always given:** it is where the slice is written and where `group.csv` is. `--r12-list` and `--rows` replace the selection, not the location.
- **D67. A slice's manifest time is the Knowledge Base's,** unless `--timestamp` is given, so re-cutting on unchanged input is byte-identical (Story 3.1). The gate leaves the slice manifest out of fingerprints anyway (AD-14).
- **D68. `units.csv` has two more columns than AD-11 lists:** `object_id` (the unit's object, empty for handout batches) and `characters` (the packet's length). Both help the agent and the gate; the four AD-11 columns are there in AD-11's order.
- **D69. `group_members.row_id` is the object's own identifier,** with one row per object and the first reason found. No new kind is needed.
- **D70. Packet format.** One heading line per object (`==`, `===`, ... by depth) with its kind, name and `[kb:]` citation, then `column: value` for each non-empty column. A value with a line break sits between `<<<` and `>>>` lines, exact. Lineage hops and dependencies are one line each, with every object cited. A split part's summary lists each other part by unit id, with names and citations; a kind with more than 3 objects in a part is given as a count with its first and last.
- **D71. A reusable mapping a member uses is a unit of its own** in steps 2, 5 and 6-design, so its logic is in a packet. Step 1's units are the entities a chosen mapping loads, not the sources the group reads.
- **D72. Two rows with one identifier** (AD-8) both appear in the packet, each marked "row n of 2".
- **D73. Steps sliced in this version:** 1, 2, 3, 4, 5 and 6-design. 6-stories, 6a and 7 come with Epics 6 and 7; asking for them is a usage error.
- **D74 (closes O15). The phase-1 ODI group is `Load ACCOUNT_D`, without a load plan.** No load plan or package in the public sample reaches a dimension. `ACCOUNT_D` is a dimension and uses the reusable mapping `Extract ACCOUNTS`, so it also tests lineage across a reusable mapping. Kamal may change it.

**Open points**

- **O16.** At very small packet limits (8,000 characters on the sample) the summary of the other parts can pass the limit. Each such packet is reported as `oversize_unit_part`. At the 100,000 default this needs about 150 parts; tune when a real estate is sliced.

## Stories 3.3 and 3.4: Join document parts and keep questions and answers; gate a step, record it, check the record

**Built:** in the common jar (package `inf2py.gate`): `assemble-doc`, `gate`, `gate --check`, and `find` (the same command as the tool jars'). `Questions` parses open questions and answers, `Cites` the five citation forms, `GroupFolder` the fingerprint scope, `Records` the gate records, `Checks` the shared and per-step checks, `Steps` the step table of AD-15.

| Acceptance criterion | Proved by |
|---|---|
| `assemble-doc` joins `<output>.parts/<nnn>.md` in file-name order, the same bytes on every system, first line `Status: draft, not reviewed` | `GateTest.testAssembleJoinsPartsInOrderWithTheStatusLine`: a part with `\r\n` and one with no final line end give `\n` only; a second run writes the same bytes; a non-`.md` file in the parts folder is ignored |
| Each question has the form `### Q<n>. ...` with `Why it matters:`, `How to get the answer:`, `Answer:`, numbers unique; a malformed question is reported, exit 3 | `testMalformedQuestionsAreReported`: a missing line, a repeated number, a bad heading |
| Text after `Answer:` in the existing document that the answers file lacks is not overwritten; the question is printed | `testATypedAnswerIsNeverOverwritten` |
| `gate <step>` checks every citation (`[kb:]` against the slice, `[supplied:]` against `supplied/`, `[answer:]` against the answers file), fails while a question is open or an answered one is neither cited nor under `No change:`, runs the step's checks, writes `gate-<step>.csv` | `testOpenQuestionsAndCitationsStopTheGate` |
| No findings: `gate-<step>.record.csv` (`file, sha256`) for the fingerprint scope and `record-info.csv` (`step, gated_on, record_hash`); assembled documents, review files, `progress.csv` and the gate's own files never in scope; the same hash on another day | `testGatePassesWritesARecordAndCheckFindsOnlyChangesInScope` (gated on 2026-11-27 and 2026-12-31: same hash) |
| `gate --check` exits 0 only when the record exists and nothing changed; a change in scope is detected and one out of scope is not | Same test: `progress.csv` and the assembled `groups.md` changed, still valid; a part changed, exit 3 naming the file; record deleted, "not gated" |

**Tests:** `GateTest` (9 tests).

**Status:** `done`.

## Story 3.5: Add agent workflows to the BMAD agents' menus

**Built:** `skills/migration-conventions.md` (the shared conventions) and the workflows `skills/migration-pick-group`, `migration-handout`, `migration-confirm-handout`, `migration-review`; `./build.sh skills` (and `build.cmd skills`) copying them unchanged to `.agents/skills/`; menu overrides `_bmad/custom/bmad-agent-analyst.toml` (Mary: M1, M2, M3, MV), `bmad-agent-architect.toml`, `bmad-agent-pm.toml`, `bmad-agent-dev.toml` (MV, the review, on each; their steps come in Epics 5 to 7).

| Acceptance criterion | Proved by |
|---|---|
| `./build.sh skills` copies each workflow unchanged to `.agents/skills/<name>/`; a test fails if a copy differs | `SkillsTest.testEveryWorkflowIsCopiedUnchanged`; by hand, a copy edited on purpose makes it fail ("the copy equals its source"), `./build.sh skills` restores it |
| The menus show the migration items, each a `prompt` naming its workflow's file by explicit path; no agent file edited; nothing depends on Python or `uv` | `testMenusNameEachWorkflowByExplicitPath`; BMAD's own resolver merges Mary's menu to `BP MR DR TR TS CR UV CB WB PC M1 M2 M3 MV`. The agent files under `.github/agents/` and `.agents/skills/bmad-*` are unchanged. The agent loads its menu with the resolver when `uv` is present and by reading the three TOML files when it is not (its own Step 1) |
| Every workflow follows the conventions (gate check, slice, schema, units, packets, `find`, citations, parts, progress, questions, gate at the end, commands printed when they cannot be run) | `skills/migration-conventions.md` sections 1 to 9; each workflow names it (tested) |
| Every workflow file is under 600 lines and names no client-specific tool | `testWorkflowsAreShortNamedAndNameNoClientTool` (longest: the conventions, 140 lines) |

**Status:** `done`.

## Story 3.6: Review any output, and audit a group

**Built:** `skills/migration-review/SKILL.md`; the reviewed status line in `assemble-doc`; `audit` in the common jar.

| Acceptance criterion | Proved by |
|---|---|
| `migration-review` runs the gate, checks each citation against its row and that nothing is missing, writes only `<output>.review.csv`; its last row `reviewed` with the record hash only when no finding is open | The workflow; run on the handout in Story 3.9 (below), where it found two real errors |
| A `reviewed` last row whose hash matches gives `Status: reviewed <date>`; otherwise draft | `GateTest.testReviewedStatusFollowsTheRecordHash`: matching hash, another hash, a last row that is not `reviewed` |
| `audit` recomputes every record without rewriting, runs each gate's checks without writing gate files, writes only `audit.csv` with passed, changed since, failed, not reached | `testAuditReportsEachStepAndWritesOnlyAuditCsv` (every other file's hash unchanged by audit) |

**Status:** `done`.

## Stories 3.7 to 3.9: Steps 1 to 3 on wf_NIGHTLY_SALES

**How they were run.** The build followed each workflow exactly as written, standing in for Mary in Copilot. Everything a person would have said (the Operator's choice of group, the answers, the group owner's response, the DBA team's answer) was written by the build and marked `TEST` in its first words. Kamal can redo any of it. The outputs are in `work/infa-sample/wf-nightly-sales/` and `work/infa-sample/inventory/`.

**Step 1 (Story 3.7).** `slice --inventory` gave four entities. `proposal.md` proposes four groups in an order, and asks whether `m_ORPHAN_EXPORT` (which loads `DIM_CUSTOMER` and is run by no workflow) belongs. The test choice was the plan's group: the three mappings `wf_NIGHTLY_SALES` runs that the export holds. First gate 1: 2 open questions (`s_m_FACT_INVOICE` runs a mapping the export lacks; `m_ORPHAN_EXPORT`), and 2 citations of `m_ORPHAN_EXPORT` that named no row of the slice. That was a defect, fixed by D75. With the test answers applied and cited: **gate 1 passed** (59 files).

**Step 2 (Story 3.8).** 20 handout lines for the 18 target columns (`DIM_CUSTOMER` is written by two mappings) and an R12 list of 15 source columns. Four open questions, each a real gap of the export: the run value of `$$LOAD_FROM`, how the normalizer fills `EMAIL_OUT`, what the stored procedure `PKG_AUDIT.LOG_ROW` does (its "code" supplied as test material in `supplied/`), and which row's `CURRENCY` the aggregator keeps. With test answers applied and cited: **gate 2 passed** (64 files). Writing the handout found two gate defects, fixed by D76.

**Step 3 (Story 3.9).** The test response confirms 18 lines, corrects L0009 and leaves L0010 open. Gate 3 first failed on the open line and its unanswered question. With the DBA team's test answer recorded and cited: **gate 3 passed**.

**Review (Story 3.6 applied, SM-1).** The review compared all 24 quoted values of the handout with their cited rows. It found two real errors:
- the handout said the value of `$$LOAD_FROM` is not in the export, but its mapping-variable row holds the default `2020-01-01`;
- "sorted ascending" cited the sort-key row but not the sort-direction row.

Both were corrected. Correcting the handout invalidated gate 2's record, and gate 3 then detected that its predecessor and its own slice had changed (AD-14 working as intended). After re-gating, the review closed with a `reviewed` row: `handout.md` begins `Status: reviewed 2026-11-27`, and `audit` reports steps 1, 2 and 3 as passed. **The first result of the plan (SM-1) is reached on the sample.**

**Tests:** `StepGateTest` (5 tests, on copies of the run): the run passes gates 1 to 3; gate 2 finds a missing target column, a missing source column, a bad `already_mapped`, a column outside the group, an unknown column, a line with no citation, and gate 2 before gate 1; gate 3 finds a line with no row, a bad value, a correction without its answer, an answer no longer cited. Full run: **124 passed, 0 failed** (`test-logs/story-3.5-3.9.log`).

**Status:** `done`, all three.

**Decisions**

- **D75. A group slice also holds, as bare rows, the other mappings and workflows that load the group's entities** (reason `context: also loads <entity>, not chosen`). Nothing below them, no dependency followed, no unit. The step-1 packet names them, so they must be citable. Found by running step 1.
- **D76. Gate 2's R12-list rule.** Every source column that a lineage hop of a group target column starts from, or that the handout names in `source_ids`, must be listed. Every listed column must be a source column of the slice. A column used only in a filter, join or router condition (here `ORDERS.STATUS`) is allowed, because it must be mapped to Fusion too; whether it belongs is the review's judgement. Lineage starts at a lookup's output, so the lookup key (`CUSTOMERS.COUNTRY_CODE`) is "read" only through the handout. Found by running step 2.
- **D77. `[kb:]` resolves against the keys of every shared-layer table of the step's slice** (`objects`, `dependencies`, `entities`, `target_columns`, `source_columns`, `column_lineage`), not `objects` alone. Story 3.4 says "against the slice's objects", but target and source columns (`tcol`, `scol`) are cited too and are not objects. The common jar still reads no native table (AD-3).
- **D78. A failing gate removes the step's earlier record**, so a later `gate --check` can never pass on a record of files that no longer pass.
- **D79. Gate 1's own check.** Every dependency of the chosen mappings (transitively, with everything below them) must be in the group. An `unresolved_reference` or `lineage_break` on one of them stops the gate until an answered question in `groups.md` cites that object. A session of the workflow whose mapping is not chosen is not a dependency of a chosen mapping; it is raised as a question by the workflow, not by the gate.
- **D80. The `reviewed` row of a review file holds the review's date in `resolution`.** AD-19 fixes the columns but not where the date of `Status: reviewed <yyyy-mm-dd>` comes from. If it is missing, the gate's `gated_on` is used.
- **D81. The estate inventory is `slice --step 1 --inventory --group work/<estate>/inventory`:** one small packet per entity of the whole estate. `find` shows at most 50 rows, so it cannot list a real estate's entities. Mary's proposal is written there (`proposal.md`, not gated). Step 1's gated document is `groups.md` in the group's folder, recording the chosen group and its questions.
- **D82. `assemble-doc` writes the document even with malformed questions** (and exits with 3, as the story says), and removes a status line a part begins with, since the status line is its alone.
- **D83. The menu overrides `_bmad/custom/bmad-agent-*.toml` were written by the build.** The build rules say "do not edit `_bmad/`". AD-18 puts these overrides there, and BMAD designates `_bmad/custom/` for team overrides, so nothing else under `_bmad/` was touched.
- **D84. Menu codes:** M1, M2, M3 for Mary's steps, MV for the review on every migration agent's menu. MR is already Mary's market research.
- **D85. `gate --date <yyyy-mm-dd>`** sets `gated_on` (default: today in UTC). It is used by the test of "same record hash on another day".
- **D86. A progress file is named `<output>.progress.csv`,** one per output, so two outputs of one step never share one. AD-11 says "`progress.csv` beside its output". Neither is ever in a fingerprint scope.
- **D87. The group owner's response must be a file in `supplied/`** before step 3 records it: a confirmation must cite something the owner said.

**Open points**

- **O17.** The owner confirmed the handout before the review's two corrections, which changed a citation and a sentence, not the logic. The plan does not say whether a corrected handout must be confirmed again. The gates cannot tell a wording change from a logic change. Kamal to decide.
- **O18.** The workflows were run by the build, not by GPT-5.6 Sol in Copilot. Their first real run is the test of their wording and of the context budget (AD-11 `[ASSUMPTION]`).
- **O19.** The gate records under `work/` include the slices, which are git-ignored. After a fresh clone, cut each step's slice again before `gate --check`; the record is then valid again if the Knowledge Base is unchanged.

## Epic 4: The group's R12 columns are mapped to Fusion HCM and confirmed (Stories 4.1 to 4.7)

**Built:** package `inf2py.hcm` in the common jar:
- `hcm-import-fusion`, `hcm-match`, `hcm-candidates`, `hcm-calibrate` and `hcm-merge`, with the shared classes `HcmFiles`, `Inputs`, `Matcher`, `Scoring` and `GroupRun`;
- gate 4 in `inf2py.gate.Checks`, with step outputs that can live outside the group folder, and estate-wide files fingerprinted by the group's rows;
- `[map:]` and `[ref:]` citations checked from step 4 on;
- `find` over one CSV file;
- the workflows `migration-hcm-mapping` (menu M4) and `migration-reference-facts` (MF).

**The fixture (Story 4.1).** `estates/infa-r12-fixture/HR_DW.xml`: the mapping `m_DIM_JOB` reads `PER_JOBS`, `PER_GRADES` and `HR_ALL_POSITIONS_F` into `DIM_JOB`. It extracts with 0 errors. `estates/hcm/infa-r12-fixture/` holds the inputs; its `README.md` lists the case each of the 16 R12 columns tests. `estates/hcm/ref/test-job-notes.txt` is a hand-written test document. Everything is marked as test data.

| Acceptance criterion | Proved by |
|---|---|
| 4.1: the fixture covers an exact match, a table rename, a `_TL` rule, effective dates, a surrogate key, a flexfield segment, a lookup needing translation, a lookup covered by the code map, an HDL decision, a two-table join path, a split, a grain change and a "no equivalent" | `HcmTest.testEveryRuleCaseOfTheFixtureGivesItsExpectedRow`: one expected row per case |
| 4.1: the public groups get an identity mapping and go through the same commands and gate 4 | `wf_NIGHTLY_SALES`: `estates/hcm/infa-sample/`; all 15 columns matched by the exact-match rule; the test review accepted; **gate 4 passed** (75 files); `audit`: steps 1 to 4 passed. The ODI group follows in Epic 5 |
| 4.1: saved pages and Oracle documents are git-ignored | `.gitignore`; checked with `git check-ignore`. Only `estates/hcm/ref/README.md`, `documents.csv` and `test-*` are committed |
| 4.2: `hcm-import-fusion` writes `fusion/columns.csv` from the pages, the export or both; audit tables skipped; differences listed; a page it cannot read is an error and the run goes on | `testImportFromPagesAndFromBothSources`: export plus pages (a column only on the page kept, `only_in_pages` and `only_in_export` listed, an audit table skipped, an unreadable page reported, exit 3); pages alone (entities decoded); neither (exit 2) |
| 4.3: rules in precedence order, guards G1 to G5, lookup translation flags, keys, splits and grain changes recorded and routed, a human decision never overridden | the rule-case test; the second merge, where the learned H1 rules settle what the first review decided |
| 4.4: candidates only from real Fusion columns (the join path's tables), with score and margin; Mary picks only among them; a bad pick, a missing pick or a join path to a missing table and nothing is merged | `testCandidatesComeFromTheJoinPathAndPicksOnlyFromCandidates` |
| 4.5: the threshold from the golden set; confidence from several signals with the settings' weights, never the rating alone; a missing setting is exit 3; what is routed, plus a spot-check sample | the threshold is 0.90 on the fixture (4 of 7 golden columns matched by a rule, all agreeing); `testAMissingSettingStopsTheMerge`; the routing test (Mary's pick at 0.55 is reviewed even with her rating 0.85) |
| 4.6: reviews validated (actions, targets that exist, the group's rows) and an invalid file refused; review columns added; statuses set; accepted and changed decisions become rule H1; gate 4; `[map:]` checked; `find` over the mapping sheet | `testRoutingReviewsLearnedRulesLayoutAndGateFour`: an action `approve` and another group's row are refused; a change to a column that does not exist is refused; a valid review merges; `H1:PER_JOBS.EMP_RIGHTS_FLAG` is learned; gate 4 fails on missing reviews, join paths and history, then passes; the second run routes fewer rows. `find new-sources/hcm/infa-r12-fixture/mapping-sheet.csv --where r12_column=EMP_RIGHTS_FLAG` prints the row with its `[map:]` citation |
| 4.6: the fixture taken through steps 1 to 4 with test reviews; a second run uses the learned rules | `work/infa-r12-fixture/job-d/`: gates 1 to 4 passed (gate 4 on 84 files). First merge: 10 rows to review; after the review, the second merge routes 6 |
| 4.7: facts with word-for-word quotes; an altered quote or a name that does not exist is refused and never used; only accepted facts rank candidates and can be cited `[ref:]` | `testReferenceFactsAreCheckedAndOnlyAcceptedOnesCount` |

**Found by testing, and fixed:**
- **A refused fact was skipped.** The fact check removed a refused fact from the list it was walking, so the next fact was never checked.
- **Candidates used refused facts.** `hcm-candidates` used accepted facts that the quote check refuses; it now runs the same check.
- **Rerunning a reviewed group failed.** Mary's earlier picks were refused once the HCM team's decisions had become H1 rules (D93).
- **The matcher crashed when no rule fired** (an immutable empty list).

Two test-setup gaps were also corrected: the HCM test project lacked Mary's step-4 files, and the usage test still expected step 4 to be "not built".

**Tests:** `HcmTest` (6 tests); full run **130 passed, 0 failed** (`test-logs/epic-4.log`).

**Status:** Stories 4.1 to 4.7 `done`.

**Decisions**

- **D88. The HCM commands take the estate's name, not a folder,** and find `estates/hcm/<estate>/`, `new-sources/hcm/<estate>/` and `estates/hcm/ref/` under the project root (the working folder, or `--root`).
- **D89. `hcm-import-fusion` reads a saved page by its title (or first heading) for the table name, and by the first HTML table whose header has `Name` and `Datatype`** (also `Length`, `Not-null`, `Comments`, `Flexfield-mapping` when present). This is built from the note's description, not from a real Oracle page (O20). A page laid out otherwise is reported as unreadable, never guessed.
- **D90. The candidates.** Ranked by name token overlap (0.60), description overlap (0.25) and type compatibility (0.15), plus 0.30 for each accepted, checked `maps_to` fact backing the candidate. Drawn only from the Fusion tables of the column's join path, or from every Fusion column while the table has no join path. Top 10, with the margin between the first two.
- **D91. Confidence:** the weighted mean of the signals the row has (a rule row: the rule's base confidence; a pick: the margin, Mary's rating, and the fact when one backs it), minus `weight_guards` × the guard penalties (G2 0.20, G3 0.15). `weight_margin` and `weight_rule` must be above 0, so a pick never rests on the rating alone.
- **D92. Rule semantics.**
  - `match` keys: `r12_table`, `r12_column` (globs, `|` alternatives), `kind`, `enabled`, `profile`, `exists`, `role=key`, `grain=change`.
  - Targets: literal, `{same}` or `{segment}`.
  - Several rows sharing a `rule_id` make a split; status `route` sends the column to candidates.
  - When an X rule routes a flexfield column, the F rules are still tried first: a segment is never matched by name, but it may be matched by its segment.
- **D93. Learned decisions.** An accepted or changed review row becomes `H1:<R12 TABLE>.<COLUMN>` in `rules/learned.csv` (AD-17 says "rule H1"; the column makes the id unique). On a later run it settles the column before any rule, and an earlier pick for that column is set aside and counted, not refused.
- **D94. Final statuses.** Not routed: the stage-1 status. Accepted: the stage-1 status. Changed: `Direct`, or `Direct with filter` when the row has a filter, or `No equivalent` when the reviewer gives no target. Rejected or needing functional input: `Open`. `Open` is not final, so gate 4 fails on it. Every row in the review file, spot checks included, needs an action (O22).
- **D95. Threshold.** The golden set is left out of the matcher while calibrating, so it never answers itself. The threshold is the lowest confidence above every disagreeing row, or 1.01 (nothing automatic) when no agreeing row is above them. In a normal run the golden set is rule H1, so a group's own columns should not be golden, or the rules are never exercised on them.
- **D96. A landing-layout row with an empty `fusion_column`** stands for a Fusion table on an accepted join path. The layout is written once every row in the review file has an action.
- **D97. A fact's quote is compared after collapsing runs of white space, and with HTML tags removed for an `.html` document.** Its `location` is not checked (O21).
- **D98. A review file may name any row of the group,** not only those routed now, so an earlier review stays valid when learned rules shrink the routing.
- **D99. Gate 4's fingerprint scope** holds the group's HCM folder, every file under `estates/hcm/<estate>/` (other groups' review files too), the Fusion column list, the threshold, the group's review pack, and the group's rows of the mapping sheet, join paths and landing layout, each hashed by those rows only (`#group=<group>`).
- **D100. `picks.csv` is written with its header even when no column needs a pick;** gate 4 requires it, so "nothing to pick" is never mistaken for "not done".
- **D101. `find <file.csv>`** looks rows up in one work or HCM file (mapping sheet, join paths, picks), citing mapping-sheet rows as `[map:]`. It is in every jar, as AD-21's common `find` over "the mapping sheet and the group's work files".
- **D102. Hand-written test documents (`test-*`) and `documents.csv` in `estates/hcm/ref/` are committed.** `documents.csv` holds titles and links, never Oracle text; downloaded documents and `facts.csv` stay ignored.
- **D103. The fixture adds `HR_ALL_POSITIONS_F`**, to give a real exact-match table and a surrogate key, and invents the Fusion column `PER_JOBS_F.EMPLOYEE_RIGHTS_FLAG` for the "no rule fires, Mary picks" case. All of it is test data, said so in its README; nothing is claimed about a real Fusion release.

**Open points**

- **O20.** The page reader has not seen a real Tables and Views page. Option B (the BI Publisher export) is the main source, so this matters only for descriptions; check it on the first real page.
- **O21.** A fact's `location` (page or section) is not checked against the document; only its quote is.
- **O22.** The HCM team must give an action for spot-check rows too, since they are in the review file. Confirm that this is how they want to work, or spot checks could be kept without an action.

## Epic 5: A developer can understand the group without opening Informatica or ODI (Stories 5.1 to 5.5)

**Built:** gate 5 (`Checks.stepFive`); the workflows `migration-as-is` (Winston, W5) and `migration-to-be` (W6). The ODI group was taken through steps 1 to 4; both groups were taken through step 5, reviewed and spot-checked.

| Acceptance criterion | Proved by |
|---|---|
| 5.1: the as-is of each mapping, one part per unit, every statement cited, expressions quoted exactly, gaps as open questions, what is left out in `as-is-not-described.csv` | The two as-is documents, `work/infa-sample/wf-nightly-sales/as-is.md` (5 parts) and `work/odi-sample/account-d/as-is.md` (4 parts). 41 and 12 quoted values compared with their rows: 0 mismatches after the review. The open questions were real gaps: a rerun for the same `$$LOAD_FROM` doubles rows; the session `s_m_LEGACY_ADDRESS_NORMALIZE` is disabled; three ODI user functions and the knowledge module's options are not in the export |
| 5.2: how the workflows run the mappings: run order, link conditions, parameters, failure and restart, schedules; the five operational items, said explicitly when absent | Part 040 of the Informatica as-is, and the "Operational behaviour, item by item" sections of both. The ODI group has no package or load plan (D74), which is said |
| 5.3: the to-be against the confirmed mapping, every target column a rule or a constant, its sources cited `[map:]`, the expression it replaces; the landing layout's names; history | `to-be.csv` of both groups (18 and 9 rows). Every source in the landing layout. No history question arises: neither sample has a `held_from` (their mapping is the identity test mapping) |
| 5.4: gate 5 fails on a citation that does not resolve, an object neither cited nor listed as not described, a target column with no to-be row, a to-be row with no mapping-sheet row, an open question; it needs gates 3 and 4 | `StepFiveGateTest` (2 tests): a link removed from the as-is is caught and named; listed as not described with a reason it passes; without a reason it does not; a missing to-be row, a source not in the layout, a row with no `[map:]`, and gate 5 without gate 4 are each caught |
| 5.5: the ODI group through steps 1 to 4 with test confirmations and reviews; gates 1 to 4 pass | `work/odi-sample/account-d/`. Gate 1 first needed the missing sequence `:JUMP.ACCOUNT_KEY` answered; then gates 1 to 4 passed |
| 5.5: step 5 and `migration-review` on as-is and to-be; gate 5 passes for both; status lines `reviewed` | Gate 5 passed: `wf_NIGHTLY_SALES` 68 files, `account-d` 85 files. `audit`: steps 1 to 5 passed on both. All four documents begin `Status: reviewed 2026-11-27` |
| 5.5: a spot check of twenty as-is statements (SM-4), recorded | `Documents/implementation-artifacts/as-is-spot-check.md`. First result: 15 of 20 supported by the row they cite; 5 cited the object rather than the row showing what it does. After correction: 20 of 20 |
| 5.5: the as-is put to someone who knows the source tool (first half of SM-3) | **Not done:** it needs a person (O24) |

**How step 5 was run.** As in Stories 3.7 to 3.9, the build stood in for Winston:
- **Drafting.** Each as-is part was drafted by a script from the step-5 slice: every object of the unit with its citation and its logic quoted, each target column's lineage, and what the unit uses. Above that sits a summary written from the rows, with each sentence cited. The to-be was drafted from the confirmed handout, the mapping sheet and the landing layout. Answers were test answers, marked `TEST ANSWER`.
- **What the review found:**
  - 4 citation errors, where a name in backticks was cited to a row holding a different value (`$$LOAD_FROM` against the whole filter; `CUSTOMERS` against a join condition that does not name it; two ODI components cited by their expression rows);
  - a shortened expression in backticks, a violation of the conventions that I introduced while correcting and then removed.
- **What the spot check found:** 5 partial statements. A rule now in `migration-as-is` (step 4) says a statement about what an object does must cite the row that shows it.

**Tests:** full run **132 passed, 0 failed** (`test-logs/epic-5.log`).

**Status:** Stories 5.1 to 5.4 `done`. Story 5.5 `review`: SM-3's first half needs a person who knows PowerCenter and ODI (O24), and the documents are test drafts (O25).

**Decisions**

- **D104. What an as-is must describe** (Story 5.4's "every transformation, port, filter, lookup and link"): every member of kind `transformation`, `port`, `connector` or `workflow_link` (PowerCenter), `odi_component`, `odi_attribute`, `odi_connection`, `odi_step` or `odi_load_plan_step` (ODI), other than context rows. Each must be cited in the as-is or listed in `as-is-not-described.csv` with a reason. Filters and lookups are transformations, so they are covered.
- **D105. A to-be row with no source** (a sequence, a constant, a user function) needs no `[map:]` citation; a row with sources must cite at least one mapping-sheet row.
- **D106. One to-be row per target column,** describing every mapping that writes it (here `DIM_CUSTOMER.EMAIL` and `CUSTOMER_ID`, written by two mappings).
- **D107. Menu codes W5 and W6** for Winston's step-5 workflows.

**Open points**

- **O23.** The to-be review was the gate, the quote check (no quotes in the to-be) and the rules being taken from the confirmed handout lines. A person should read one to-be against its handout.
- **O24.** SM-3 (someone who knows the source tool finds an as-is correct enough to build on) needs a person: Kamal, or the owners of `wf_NIGHTLY_SALES` and the ODI project.
- **O25.** The as-is documents of the test run are long, because they list every object with its logic (`wf_NIGHTLY_SALES`: 520 lines). That makes gate 5 complete, but readability for a developer is untested. The first real run of `migration-as-is` in Copilot will show what Winston writes.

## After Epic 5: ODI load plans and scenarios (2026-11-27, Kamal's question)

**Checked:** the ODI extractor already followed a load plan to its mappings: a load plan step to its scenario (`scenario_id`, `runs_scenario`), a scenario to the mapping or package it came from (`scenario_of`), a package step to its mapping or scenario, and back again in `entities.workflow_ids`. The fixture test covers this, and so does the wider test corpus (`checkmate-odi`): its three run-scenario steps all resolve, and `ACCOUNT_D` traces back to load plan `LOAD_EDW` through package `Load_D`.

**Two gaps, fixed:**
- **A step whose scenario was not exported was left with an empty `scenario_id` and nothing reported.** It is now an `unresolved_reference` row in `errors.csv`, naming the scenario and version, for load plan steps and for package steps that start a scenario.
- **A load plan step with version `-1` (the latest) never matched.** It now matches when the estate holds one version of the scenario, as package steps already did. With several versions it is reported, because the export does not say which one is the latest.

**Effect:** `kb/odi-sample` now has 6 errors, not 5. The new one is `Test Load Plan` running `TEST_PACKAGE` version `001`, which is not in the public sample. `kb-confirmation-odi.md` was regenerated. The group `account-d` is unchanged, and gates 1 to 5 are still valid. Tests: 132 passed, 0 failed.

- **D108. An unresolved scenario is an error, never an empty field.** A load plan step or package step whose scenario is not in the estate gets an `unresolved_reference` row. Version `-1` is followed only when one version exists.
- **D109. The README asks for the scenarios with the load plans.** An ODI export must include the scenarios that the load plans and packages run, and the projects holding their sources (README, Step 1).

## After Epic 5: internal numbers across repositories, and load plans in a group's slice (2026-11-27)

Slicing a group from the wider test corpus (`checkmate-odi`) showed two faults. Kamal asked for both to be fixed.

**Fault 1: wrong links, with no error, when an estate holds exports of more than one repository.**
- **The symptom:** in the corpus, scenario `LOAD_ACCOUNT_D` was recorded as generated from mapping `Load SECURITY_D`, `LOAD_F@002` from package `Load_D`, and so on. Components of `Extract TRADES` sat under `TEST_GLOBAL_REUSABLE_MAPPING`, and user functions carried a knowledge module's description.
- **The cause:** ODI objects point at each other by internal number (`IMapping = 38`). The extractor took the first object with that number anywhere in the estate. Those numbers are unique only inside one repository. The corpus mixes exports of several repositories, so number 38 is `Load ACCOUNT_D` in one file and `Load SECURITY_D` in another.
- **What ODI itself uses:** each export file carries `SnpFKXRef` records saying what each number it uses stands for, for example `SNP_MAPPING.38` = global id `e45b…`, `JUMP.EDW Loads.Load ACCOUNT_D`. D52 had left them unread.

**Fault 2: a load plan never reached a group's slice.**
- The walk from a chosen mapping up to what runs it stopped at the package, because a scenario's link to its package (`scenario_of`) was not followed.
- The load plan came in only as a context row, with no unit and none of its steps, so the as-is could never describe it.

**Decisions:**
- **D110. An internal number is resolved per file, by the file's own cross-reference first** (in `OdiModel.resolve`, used for every reference by number: parents, names, `_id` columns, texts and map references). The order:
  1. The file's `SnpFKXRef` for that number names the object by global id. Take that object, or none when the estate does not hold it, never another object that shares the number.
  2. Otherwise, an object with that number in the same file.
  3. Otherwise, the object with that number elsewhere in the estate, when there is only one or all share one global id.
  4. Otherwise, none: an `unresolved_reference` row says how many different objects have the number.

  `SnpFKXRef` is read for this and written to no table. Coverage counts it as used. D52 is amended accordingly.
- **D111. A group's slice climbs through scenarios to the whole load plan.**
  - `scenario_of` counts as running its package or mapping.
  - A load plan step that runs a member's scenario brings in its whole load plan with every step, as a task instance brings its workflow.
  - A scenario is kept as its own row only. Its generated steps and tasks repeat logic the group already holds, and what another branch's scenario was generated from is not followed.

**Results:**
- **Public sample:** every data table of `kb/odi-sample` is byte-identical to before; only `coverage.csv` and `unparsed.csv` changed (28 → 1 not-read rows). Both groups' gate records 1 to 5 are still valid.
- **Corpus, extracted into scratch, never copied into the repository:**
  - all 23 scenarios link to the mapping or package they were generated from, with `LOAD_ACCOUNT_D` → `Load ACCOUNT_D` and `LOAD_F` → `Load_F`;
  - 87 attributes, 79 map references and 58 scenario tasks moved to their true owners (checked against the files they came from);
  - 20 references are now reported, where before they were linked to whichever object came first: their file has no cross-reference, and two objects share the number;
  - `duplicate_identifier` rows rose from 3644 to 3862, because repeated exports of the same mapping now resolve to the same identifiers instead of to wrong, different ones.
- **Slice of `Load ACCOUNT_D` on the corpus:** units are now the mapping, its reusable mapping, package `Load_D` and **load plan `LOAD_EDW`** with its root, serial and three run-scenario steps.

**Tests:** 134 passed, 0 failed. New:
- `OdiExtractTest.testInternalNumbersAreResolvedPerFileAndByCrossReference`, on a new two-repository test export `src/test/fixtures/odi-two-repos/`, marked as test data;
- `SliceTest.testOdiGroupClimbsToTheLoadPlanThatRunsIt`.

`kb-confirmation-odi.md` was regenerated; `SnpFKXRef` is now explained there.

**Open point O26.** The phase-1 ODI group (`account-d`) still has no load plan, because the public sample's only load plan runs an empty package (D74). A load-plan group has now been sliced only from the corpus, in scratch. It still needs a real export, from the client or from Kamal's own ODI (see the README, Step 1), to go through steps 1 to 5.

## After Epic 5: step 4's matching and confidence written down (2026-11-27, Kamal's request)

`docs/hcm-matching-and-confidence.md`, written from the code (`Matcher`, `CandidatesCommand`, `Scoring`, `CalibrateCommand`, `MergeCommand`) and the R12 note. It covers:
- the order H1 learned, H1 golden, H2, then the rules by precedence;
- the columns and `match` keys of `rules.csv`;
- the built-in X2-then-F and X4 handling;
- the note's seed rules;
- the guards with their penalties;
- the candidate score;
- the confidence formulas, with worked examples checked against the jar's rounding;
- the threshold and the routing.

It also says where the jar differs from the note: the "data-verified" signal is not built in phase 1, G3 penalises but does not route, and `weight_rule` cancels out for a rule row.

**Open point O27. A pick's margin is the column's margin, not the pick's.** `MergeCommand.fromPick` uses the margin of the column's first candidate over its second, whichever candidate Mary picked. So a pick of the third candidate gets the first one's lead. Not changed, because it changes routing. Kamal decides whether the margin should be the picked candidate's score minus the best other's.

**D112 (closes O27, Kamal: "yes make the change"). A pick's margin is the pick's own lead.**
- When Mary picks the first candidate, the margin is its lead over the second: the `margin` that `hcm-candidates` wrote, computed from unrounded scores.
- When she picks any other candidate, the margin is 0, because a better-scored candidate was passed over.
- The pick's confidence then rests on her rating, and on a fact if one backs it, so a lower-ranked pick scores lower and is more likely to go to review.
- This is `MergeCommand.pickMargin`. The test is in `HcmTest.testCandidatesComeFromTheJoinPathAndPicksOnlyFromCandidates`: on the fixture, the second candidate's pick scores below the first's.
- The one recorded pick in the test runs (`EMP_RIGHTS_FLAG`, first candidate) is unchanged, and the gate-4 records of all three groups are still valid.
- Tests: 134 passed, 0 failed. `docs/hcm-matching-and-confidence.md` is updated.

**Open point O28, seen while checking D112: a passed gate 4 is not yet a fixed point.**
- The fixture group `job-d` passed gate 4. When `hcm-merge` is re-run, one row (`BENCHMARK_JOB_FLAG`) changes from rule R2 (0.90) to its learned rule `H1:PER_JOBS.BENCHMARK_JOB_FLAG` (1.00).
- The cause: the merge writes `learned.csv` at its end, and learned rules are read only at the start of the next merge (D93). The target and status are the same; the rule and confidence differ.
- The test run's outputs were left as they were, so its gate record stays valid.
- To decide: should `hcm-merge` apply learned rules in the same run, or should gate 4 require a merge with no learned rule left unapplied?

## After Epic 5: the Operator's chosen mappings are the group, taken whole (2026-11-27, Kamal)

Kamal: "mary should not ask - it should pick all elements in that mapping".

**D113. The chosen mappings are the group, and Mary asks nothing about what was left out.**
- Everything inside the chosen mappings and everything they use comes with them, through the slice: transformations, ports, sources, targets, lookups, reusable objects, parameters, and the sessions and workflows (or packages and load plans) that run them.
- Another mapping that loads the same table, and another session of the same workflow, are listed in `groups.md` under "Not in the group", for information, not as questions.
- Mary still asks only what the export cannot settle for the chosen mappings themselves: a sequence, reusable object, knowledge module or lookup table they use that is not exported. Gate 1 already required exactly this, and nothing more. The questions about left-out mappings came only from the workflow text.
- A name matching mappings in two folders is still asked about, and a name matching none is reported.

**Shortcut.** When the Operator names the mappings up front ("pick m_DIM_CUSTOMER and m_FACT_ORDER_DAILY, call it sales-core"), Mary skips the proposal and records the group directly.

**Changed:** `skills/migration-pick-group/SKILL.md`, copied to `.agents/skills/`.

**Checked:**
- On the sample, a group of `m_DIM_CUSTOMER` and `m_FACT_ORDER_DAILY` was cut in scratch: 385 objects, 3 units (one per table loaded), the workflow `wf_NIGHTLY_SALES` with all its tasks, and no slice errors.
- With a record that lists `m_LEGACY_ADDRESS_NORMALIZE` and `s_m_FACT_INVOICE` as not in the group and asks no questions, gate 1 passes.
- Tests: 134 passed.

The `wf_NIGHTLY_SALES` test run keeps its earlier questions and answers; they were valid under the old text and change nothing.

D113 also applied to the handout (`skills/migration-handout/SKILL.md`): a session of the workflow whose mapping is outside the group, or not exported, is no longer an open question. It is mentioned in one cited sentence. Tests: 134 passed.

**Open point O29.** Gate 2 does not check that every `lineage_stops` or `lineage_break` row of the chosen mappings (a stored procedure, a normalizer, a Java or custom transformation, a missing sequence) is cited by an answered question. Gate 1 checks unresolved references and lineage breaks; the step-2 rule for `lineage_stops` rests only on the workflow text and the review. Proposed to Kamal: make gate 2 fail on such a row until an answered question in `handout.md` cites it.

**D114 (closes O29, Kamal: "yes ..thats a good idea"). Gate 2 needs every piece of logic the export does not hold to be asked about and answered.**
- For each `lineage_stops` or `lineage_break` row of `slice/2/errors.csv` whose object belongs to a chosen mapping or to what it uses, gate 2 reports `logic_not_captured` until an answered open question in `handout.md` cites that object. Such a row is a stored procedure, a normalizer, a Java or custom transformation, or a sequence not exported.
- An answered question of step 1 (`groups.md`) also counts, so a missing sequence settled at gate 1 is not asked twice.
- Code: `Checks.stepTwo` and `Checks.neededByChosen`.
- Test: `StepGateTest.testGateTwoNeedsMissingLogicAskedAndAnswered`. With the answer about `PKG_AUDIT.LOG_ROW` removed, gate 2 fails and names `SP_AUDIT.CUSTOMER_ID`, but not the normalizer, whose question is answered.
- All three test-run groups (`wf-nightly-sales`, `account-d`, `job-d`) still pass gate 2 with the same record hashes, and their records are unchanged.
- `skills/migration-handout/SKILL.md` lists the new check (copied to `.agents/skills/`). Tests: 135 passed, 0 failed.

## After Epic 5: the handout in tables (2026-11-27, Kamal: "i want logic to be more structured in tables", "we need source columns as well")

**D115. Every mapping's part of the handout has eight sections, in a fixed order, each a table.**
- The sections: Overview, Source columns, How the sources are read, Lookups, Row logic in flow order, Target columns, Variables, Parameters.
- A section with nothing to show says `None.`
- SQL (an override, a lookup SQL override) and long expressions are never put in a cell. They are numbered `SQL-<n>` and `EXPR-<n>` and printed exactly in a block under their table.
- The Source columns table gives each column read, its type and key, and every use: the line ids it feeds, source filter, join, lookup key, router, group by, sort key, or `read, not used`, citing where it stops.
- `handout.csv` gains `kind` (one of `direct`, `expression`, `lookup`, `sequence`, `aggregate`, `constant`, `normalizer`, `stored procedure`, `custom`, `unknown`) and `through` (the transformations that supply, change, group or pick the value).
- Gate 2 requires the two columns and checks `kind` against the list.

**Changed:** `Checks` (columns, `HANDOUT_KINDS`); `skills/migration-handout/SKILL.md` (section 2a, the layout), copied to `.agents/skills/`.

**Test runs rewritten** (TEST, by the build standing in for Mary), every `[kb:]` identifier checked against `slice/2` before writing:
- `wf-nightly-sales`: parts 010 to 030 in the new layout, 135 identifiers.
- `account-d`: part 010 in the new layout, 64 identifiers.
- `job-d` (the R12 test group): only the two new columns. Its layout is unchanged, because the group exists to test step 4.

**What the tables brought out:**
- `m_FACT_ORDER_DAILY` reads `CUSTOMERS.COUNTRY_CODE` (it stops at `JNR_ORDER_CUSTOMER`) and `ORDER_LINES.LINE_ID` (it stops at `SQ_ORDERS`), and uses neither.
- `m_LEGACY_ADDRESS_NORMALIZE` uses `CUSTOMERS.STATUS` only in the `WHERE` of its SQL override.
- `Extract ACCOUNTS` reads `BROKER_ID` and `CUSTOMER_ID`, which `Load ACCOUNT_D` does not use.
- **The ODI test run's handout had missed a question.** `BATCH_ID`, `EXPIRATION_DATE` and `IS_CURRENT` come from three user functions (`GET_BATCH_ID`, `GET_EXPIRATION_DATE`, `GET_CURRENT_IND`) that the export names but does not hold. Only the as-is (step 5) had asked about them. The handout now asks (Q1); its TEST answer is the same as the as-is's.
- The old ODI `STATUS` line listed its expressions out of order. The new one gives them in flow order, as EXPR-1 to EXPR-3.

**Gates:**
- All three groups re-gated: gates 2 to 5 for `wf-nightly-sales` and `account-d`, gates 2 to 4 for `job-d`. Slices 3 to 5 were re-cut first. Every gate passes, and `audit` shows steps 1 to 5 passed.
- The handout, as-is and to-be documents of both groups are back to `Status: draft, not reviewed`, because their records changed. They need a new review.
- Tests: 135 passed, 0 failed (`test-logs/after-epic-5-handout-tables.log`).

**Open point O30.** A user function that the export names but does not hold produces no `errors.csv` row, so the D114 check in gate 2 cannot catch a handout that skips one. The extractor should write a `lineage_break` row for it, as it does for a missing sequence.

**Open point O31, seen while listing `Load ACCOUNT_D`'s map references.** Several `IMapExpression` map references of `Load ACCOUNT_D` (numbers 43 to 49 and 59) resolve to expressions of `Load TRADE_F`, and 53 and 61 to the wrong attribute of `Extract ACCOUNTS`. Their qualified names say otherwise, for example `component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_STATUS.EXPRESSION0`. The handout does not rely on them: it cites the expressions directly. The extractor should resolve an `IMapExpression` reference by its qualified name when its number points outside the mapping. To investigate.

**Scope (2026-11-27, Kamal: "for now lets focus on informatica only in group").** Work continues on the Informatica group `wf-nightly-sales`. The ODI group and the ODI open points (O26, O30, O31, and the knowledge-module wording in `account-d`'s handout) are paused as they stand. Shared changes keep the ODI group passing its gates, but its outputs are not extended.

## After Epic 5: the group folder's layout (2026-11-27, Kamal: "yes go with this layout")

**D116. A group folder holds the four documents at the top, and everything else in folders named for who uses it.**
- `answers/`: answers and a CSV output's questions.
- `supplied/`: what people hand over.
- `data/`: the steps' CSV outputs.
- `parts/<output>/`: the agents' document parts.
- `checks/`: gate findings and records, reviews, audit, progress.
- `slice/`.

**Why:** Kamal asked what the many CSVs were for, and proposed separating them. Grouping by who uses a file keeps each document's data (`handout.md` and `data/handout.csv`) easy to pair, keeps gate fingerprints apart from step data, and keeps the parts, which a developer never opens, out of the way.

**Built:**
- `inf2py.core.Layout`: one place for every path.
- `GroupFolder.output` places a group-folder step's files by the layout. Step 4's own files under `new-sources/` are unchanged.
- Records, gate findings, audit, `assemble-doc` (parts, answers, review), `slice` (`data/group.csv`, `data/handout.csv`) and the HCM inputs (`data/r12-list.csv`) use it.

**Moved, contents unchanged:** `wf-nightly-sales`, the Informatica inventory, `account-d` and `job-d`. Then every slice was re-cut and every gate re-run: steps 1 to 5 (1 to 4 for `job-d`), all passed. The workflows (`skills/`, copied to `.agents/skills/`), the conventions (a layout section) and the README are updated. Tests: the path literals were moved to the layout; 135 passed, 0 failed.

**Operator documentation (2026-11-27, Kamal: "we should record this as a detailed step for sub-stage", "also add when to refer what folder").**
- The migration plan's step notes now give steps 2 and 3 as sub-steps 2.1 to 3.5, each with who does it, what happens and where it lands. Open questions are answered in the chat. The owner's reply to the handout is saved as a file in `supplied/`, because a confirmation must cite something the owner said. This behaviour is unchanged, as Kamal confirmed.
- The plan's folder tree shows the D116 layout.
- A "When to open which folder" table is in the README (after the group folder) and in the migration plan (section 5). Each situation names its folder, and the table says that the Operator writes only into `supplied/`.
- The README has a five-point Operator checklist for steps 2 and 3.

## After Epic 5: the source-to-target sheet (2026-11-27, Kamal: "can we create something like source to target mapping as csv?")

**D117. `assemble-doc` writes `source-to-target.csv` beside `handout.md` every time it assembles the handout.**
- Columns: `line_id, mapping, target_table, target_column, target_type, kind, source_table, source_column, source_type, through, rule, confirmation, owner_note`.
- One row per pair of a handout line and one of its source columns. A sequence, constant or function gets one row with no source.
- It is built only from `data/handout.csv`, the step-2 slice and, once step 3 has run, `data/handout-confirmations.csv` with its answers. Nothing in it is hand-written, so it cannot differ from the handout.
- Types come from each column's native row, with precision and scale: Informatica `source_fields`/`target_fields`, ODI `odi_columns`.
- `mapping` is the group mapping whose rows the line cites.
- `owner_note` is what the owner, or the person they named, said about the line.
- No gate reads it, and it is outside every fingerprint (like an assembled document), so writing it changes no record.

**Code:** `inf2py.gate.SourceToTarget`, called from `AssembleDocCommand`.

**On `wf-nightly-sales`:** 23 rows for 20 lines. `FULL_NAME` and `GROSS_AMOUNT` each have two source columns. `L0009` names `m_LEGACY_ADDRESS_NORMALIZE`, with `corrected` and the owner's correction. The gate 2 record is still valid.

**Test:** `StepGateTest.testAssemblingTheHandoutWritesTheSourceToTargetSheet`. Tests: 136 passed, 0 failed.

README, migration plan (sub-step 2.2, and the "which folder" table) and conventions updated.

## After Epic 5: SQL overrides, the deep pass, and lineage in the sheet (2026-11-27)

Kamal asked to add plain-language logic and to capture SQL overrides and lookups. The extractor captures the details; Mary does an additional pass over the whole flow ("make sure Mary do a deep pass"). Then: "add a column also depends on … tables/columns from lookup", "add lineage at the end … and in also depends on should have list of columns and table not lineage", "if there is a mapplet used - our logic will go there as well - right?"

**The gap found first.** Before this change, the extractor followed a source qualifier that has an SQL override by port name, as if the override were not there. PowerCenter binds the override's select list to the qualifier's output ports by position, and an item can be an expression. On `infa-sample-2`, `DECODE(STATUS, …) AS STATUS`, `NVL(CHANNEL, 'UNKNOWN') AS CHANNEL` and `NVL(DISCOUNT_PCT, 0) AS DISCOUNT_PCT` were being traced as plain copies, with no warning. Two SQL transformations (`SQLT_RISK_SCORE`, `SQLT_RANK_BY_DEPT`) compute their outputs in their query.

**Decisions:**
- **D118. The extractor records every SQL override's select list** in the new Informatica table `sql_select_items` (kind `sql_item`, cited as `[kb:]`), one row per item: its text exactly, the output port at its position, `plain`, and `note`.
  - It covers the mapping's `Sql Query` of source qualifiers and SQL transformations, and a session instance's `Sql Query`, which wins at run time.
  - Input ports are left out: they are a SQL transformation's parameters.
  - An item that is not a plain column of its port's name, a count that differs from the ports, or a select list that cannot be split (`SELECT *`, `WITH …`) is an `errors.csv` row of kind `sql_override`, quoting the item. Nothing is interpreted.
  - Gate 2 reports `sql_override_not_described` until a handout line cites the item, or an answered question covers it.
  - Classes: `inf2py.infa.SqlItems`, called in `PcModel.finish`.
  - Tests: `InfaSharedLayerTest.testSqlOverrideItemsAreRecordedAndComputedOnesReported` (the six computed items of `infa-sample-2`, and nothing else) and `testSelectListsAreSplitAtTheTopLevelOnly`.
- **D119. The deep pass.**
  - `data/handout.csv` gains `description` (plain words, no code) and `depends_on` (entries `<role>: <what>`, roles from a fixed list).
  - Mary's handout workflow has a new section 2b. After each mapping's part, she reads the mapping's whole packet again, source to target, and checks it against eight points: each line against its lineage, SQL items, lookups, rows, parameters, sequences, procedures and functions, descriptions, and what the whole view shows. The pass may be given to a sub-agent per mapping.
  - Gate 2 fails while a line has no description, a lookup line has no `lookup:` entry, or an entry has an unknown role.
  - The handout's Target columns tables gain Description and Also depends on.
- **D120. The source-to-target sheet** gains:
  - `description` (from the line);
  - `also_depends_on`: only the tables and columns its `depends_on` names, as `TABLE.COLUMN`, without the row's own source columns;
  - `sql_override`: the SQL items on the line's path, found through its lineage or through the connector from its source columns into the source qualifier;
  - `lineage`, last: the path from the row's source column to the target, hop by hop, each expression shown where it is applied.
  - A value that starts at a lookup's return or a sequence says `(starts here)`. Where the extractor stops following lineage (a normalizer, a stored procedure), it says `(lineage stops here: <why>)`.
  - A mapping's paths include the mapplets it uses, directly or through other mapplets. Test: `StepGateTest.testTheSheetFollowsLineageIntoAMapplet`, which goes through `mplt_CLEAN` on `infa-lineage`.

**Deep pass on `wf-nightly-sales` (TEST, by the build standing in for Mary).**
- Every line has a description and its depends-on entries.
- It found what the earlier, table-by-table handout had missed: `STATUS` reaches `RTR_STATUS` through `AGG_DAILY`, where it is neither grouped nor aggregated. So each customer and day is routed whole to `FACT_ORDER_DAILY` or `FACT_ORDER_DAILY_CANCELLED` on the status of one of its rows.
- This is new open question **Q5**, for the owner. Gate 2 of the group now fails on Q5 alone, and steps 3 to 5 show their records out of date until it is answered. The build does not answer it.
- Tests that need the whole chain answer Q5 in their own temporary copy, marked as written by the test (`StepGateTest.answerOpenQ5`).

**Other groups.** `account-d` and `job-d` got the two columns (TEST descriptions drawn from their handouts, unchanged documents) and pass gates 2 to 5 (2 to 4 for `job-d`).

**Knowledge Bases.** `kb/infa-sample` and `kb/infa-r12-fixture` were re-extracted with their original timestamps. Only `sql_select_items`, its object rows and the schema files are new.

Tests: 139 passed, 0 failed (`test-logs/after-epic-5-deep-pass.log`).

## After Epic 5: sub-agents in Copilot (2026-11-27, Kamal: "I want to give these agents ability to fire subagents")

**What the documentation says** (checked by a helper agent on the VS Code and GitHub pages, 2026-11-27):
- GitHub Copilot agent mode can run sub-agents, each with its own context. They run in parallel since VS Code 1.109, and on JetBrains since 2026-03-11.
- A custom agent with no `agents` field may call every agent. With no `tools` field it gets the tools ticked in the tool picker, so "Run Subagent" (`agent`) must be ticked.
- `user-invocable: false` hides a helper from the picker but not from delegation.
- Points the sources disagree on or leave open: whether `chat.customAgentInSubagent.enabled` is still needed; whether a sub-agent can use another model; whether sub-agents may start further sub-agents.

**D121. The BMAD agent files are not edited.**
- The installer writes them, and adding `tools:` would restrict them to the tools listed.
- A new helper agent, `.github/agents/migration-flow-check.agent.md` (`user-invocable: false`), does the deep pass (D119) on one mapping. It reads its packet with a fresh context, writes nothing, and returns the descriptions, depends-on entries, corrections, findings and questions for Mary to check and apply.
- Mary's handout workflow, section 2b, uses it when sub-agents are available, one per mapping, in sequence or in parallel, and otherwise does the pass herself.
- The README gives the one-time setup for VS Code and JetBrains.
- The gates are the same either way.

**Not yet tried in Copilot**, like every workflow (O24 and the first real run). Other steps that could use the same pattern, not yet done: Winston's as-is (a sub-agent per mapping), and `migration-review` (already "in a new chat").

## After Epic 5: lineage as code, and more helpers for Mary (2026-11-27)

Kamal: "lineage needs to be more details- just get everything as code - it is ok if this is not readable"; "you can create more subagents if that will help mary".

**D122. The sheet's `lineage` is JSON.**
- It is an array with one object per path: the paths ending at the row's source column, or every path when none does, as for a lookup or sequence.
- Each path is `{"end": "source" | "starts here" | "lineage stops here: <why>", "hops": [...]}`, from the source to the target.
- Each hop holds:
  - `hop_id`, `hop` and `via` (the connector);
  - `object_id`, `kind` and `name`;
  - `in`, `in_id` and `in_type` (the transformation and its type; for ODI, the component);
  - `expression`;
  - `native`: every non-empty field of the object's native row (data type, precision, scale, port type, expression, default, and so on).
- On `wf-nightly-sales` all 23 cells are valid JSON, at most 5,096 characters.
- Tests: the sheet test and the mapplet test now check the JSON.

**D123. Five more helper sub-agents** in `.github/agents/` (`user-invocable: false`), besides `migration-flow-check` (`migration-as-is-unit`, which writes one unit's as-is part for Winston, was added on Kamal's "do not push it but do not hesitate"):
- `migration-handout-unit` writes one mapping's part and returns its lines.
- `migration-quote-check` checks one part against its packet and writes nothing.
- `migration-hcm-table` proposes one R12 table's join path and picks, and writes nothing.
- `migration-fact-reader` reads one section of a reference document and returns facts, writing nothing.

The conventions gain a "Sub-agents" section. A helper never answers, never writes `data/`, `answers/` or `checks/`, and cites only its slice; the calling agent checks what it returns and writes the files. Each workflow says where to use its helper: handout step 3 and 2b, the HCM mapping's section 2, reference facts step 2, and the as-is before joining. The README lists them.

Tests: 139 passed, 0 failed.

## After Epic 5: lookup SQL overrides, the tables an override reads, pre- and post-session SQL (2026-11-27)

Kamal asked whether SQL overrides and complex lookups would be analysed. They were only partly analysed: the deep pass told Mary to read lookup overrides and an override's `FROM`, `JOIN` and `WHERE`, but gave her no prepared data and no gate checked it. Pre- and post-session SQL were nowhere. Kamal: "yes".

**D124:**
- **Lookup SQL overrides** are recorded item by item in `sql_select_items`, matched to the lookup's ports **by name** (alias or column), as PowerCenter does, not by position. An `sql_override` error is raised for:
  - a computed item;
  - an item no lookup port is named after;
  - a lookup port no item supplies.

  On `infa-sample-2` this finds `NVL(REASON, 'Unspecified') AS BLOCK_REASON`, `NVL(PRODUCT_NAME, 'Unknown')`, `NVL(CATEGORY, 'Uncategorized')`, the rename `ACCOUNT_ID AS BLOCKED_ACCOUNT_ID`, and `DEPT_NAME` (no such port).
- **The tables every override reads** (source qualifier, SQL transformation, lookup, session) go into the new table `sql_tables` (kind `sql_table`): the table as written, its bare name and its alias. A `FROM` that cannot be read (a subquery) is an `sql_override` error, never a guess. Gate 2 reports `sql_table_not_named` for a table that no line's `depends_on` names and that is not a source of the group. `DUAL` is ignored.
- **Pre- and post-session SQL** (session, target and source attributes) are `sql_pre_post` errors. Gate 5 reports `pre_post_sql_not_described` until the as-is cites each one.

**What it caught on `wf-nightly-sales`.** The test-run as-is had not described the session's post-load SQL, `ANALYZE TABLE FACT_ORDER_DAILY COMPUTE STATISTICS`. It is now in part 040 (TEST, the build standing in for Winston).

**Tests:**
- `InfaSharedLayerTest` covers lookup items by name, the tables, and the count of pre/post SQL.
- `StepFiveGateTest` checks that gate 5 fails when the post SQL is left out.
- `InfaExtractTest` expects the two pre/post SQL rows of `infa-sample`.
- Tests: 139 passed, 0 failed (`test-logs/after-epic-5-lookup-sql.log`).

**Workflows.** The handout's deep pass, point 3, explains lookup overrides by name, and its gate list includes the table check. The as-is requires pre- and post-session SQL.

**Not yet checked by a gate.** The `WHERE` of an override, meaning which rows it drops. It is in the packet with its tables, and the deep pass must describe it.

## After Epic 5: findings (2026-11-27, Kamal: "but as a process - what should happen in this case? should it become open point?", then "proceed")

**D125. A finding is behaviour the export shows completely that needs a person's decision before it is rebuilt.** It is a finding only when all three hold:
- it is fully described (otherwise it is an open question);
- it is in the group's logic (not an extractor or input fault);
- a reasonable person could decide either way.

Kinds: `nondeterministic`, `likely-defect`, `unreachable`, `unused`, `rerun-unsafe`, `conflict`, `other`. A finding is not a question, not a recommendation, and not a style remark. The conventions (section 7a) hold the definition.

**Where it is written and checked:**
- **Step 2:** the handout section `## Findings for the owner` (`parts/handout/980-findings.md`, `### F<n>.` with Kind, Lines, What happens, Why it matters, Verdict left empty) and `data/findings.csv` (`finding_id, kind, lines, what, why_it_matters, citations`). Gate 2 checks that each finding is complete (id, known kinds, existing lines, both texts, citations, and its section in the handout). **It never stops step 2.**
- **Step 3:** the owner's verdict goes into `data/finding-verdicts.csv` (`finding_id, verdict, decided_by, words, citations`):
  - `keep`: copy it; the owner gives a fixed rule when it is nondeterministic;
  - `change`: the owner says how; it becomes a recorded difference from today;
  - `design`: decided in the design, by a named person.

  It is recorded in the owner's words, citing their `[supplied:]` response. Gate 3 fails on a finding with no verdict, or with a verdict that is not one of the three, names no one, or cites no response.
- **Step 5:** a to-be row of a column a finding affects must cite `[finding:F<n>]`, a sixth citation form (AD-13, noted in the spine), and follow the verdict. Gate 5 fails otherwise.
- **The sheet** gains a `findings` column before `lineage`: `F1 (kinds; verdict: words)`, or "no verdict yet".
- **Later steps:** the difference register (the `change` verdicts, for the test step) and the design's decision on `design` verdicts.

**On `wf-nightly-sales`:**
- Q5 became **F1** (`nondeterministic | likely-defect`, lines L0011 to L0020). The lines and the deep-pass note say "see F1".
- The ten fact to-be rows cite `[finding:F1]`.
- Gate 2 passes. Gate 3 waits only for the owner's verdict on F1, which the build does not give.
- Tests record a TEST verdict in their own copies (`StepGateTest.recordTestVerdictOnF1`).

**Tests:**
- `StepGateTest.testFindingsAreCheckedAtEachStep` covers a bad kind and line at gate 2, and a missing or wrong verdict at gate 3.
- `StepFiveGateTest` covers a to-be row that drops `[finding:F1]`.
- The sheet test covers the `findings` column.
- Tests: 140 passed, 0 failed (`test-logs/after-epic-5-findings.log`).

**Workflows.** The handout's deep pass, point 7, records findings. The confirmation step records verdicts. The to-be, step 5a, follows them. The README and migration plan (sub-steps 3.1, 3.3 and 3.5) ask the owner for verdicts.

## After Epic 5: what the layout research changed, kept small (2026-11-27, Kamal: "do only that is worth doing")

A helper agent researched source-to-target mapping layouts: AWS reference architecture, Oracle Utilities data maps, Informatica Mapping Analyst templates, ODI concepts, and practitioner guides. Only the changes that bear on whether the new code is correct were made.

**D126:**
- **A `### Targets` table per mapping:** keys, load strategy (truncate, treat source rows as, update strategy; ODI: the integration knowledge module) and when it runs, all from the export.
- **`null_handling` in `data/handout.csv`:** what a column gets when its input is empty or a lookup finds no row, and any port default. It is required on lookup lines (gate 2) and shown in a "Nulls and defaults" column of the Target columns table. The sheet gains `null_handling` and `target_nullable`.
- **One rule in the deep pass:** a target written by several mappings says which writes last for each shared column, and whether its keys hold. If not, it is a `conflict` finding.
- **The as-is builds on the confirmed handout.** It cites handout lines for column logic, writes only what the handout does not hold, and gate 5 counts an object cited in the handout as described.

**Left out on purpose:** grain and slowly-changing-dimension type (not reliably in the export), a by-target index (the sheet filters by target), requirement links (there are none in a migration of existing code), version history (gate records and git already track it), and row counts (they belong to the test step).

**On `wf-nightly-sales`** (TEST, standing in for Mary):
- Targets tables were added for the three mappings.
- `null_handling` was set on the lookup lines (NULL when no country matches: the lookup ports have no default) and on three others.
- The "which mapping writes last" rule found **F2** (`conflict | likely-defect`, L0009 and L0010). `m_LEGACY_ADDRESS_NORMALIZE` runs after `s_m_DIM_CUSTOMER` and inserts `DIM_CUSTOMER` rows with only `EMAIL` and `CUSTOMER_ID`. `CUSTOMER_KEY`, the primary key, is NOT NULL and is not filled.
- The to-be rows of those two columns cite `[finding:F2]`. Step 3 now waits for verdicts on F1 and F2.

**Tests:** 140 passed, 0 failed (`test-logs/after-epic-5-handout-research.log`). The ODI and R12 test groups got the empty column and pass their gates.

**Next:** stop adding features, and run steps 1 to 3 for real in Copilot on `wf_NIGHTLY_SALES`.

## After Epic 5: the same work for ODI (2026-11-27, Kamal: "lets go to ODI piece now.. can we replicate for ODI?")

The ODI pause (scope note above) ends here. What the Informatica group gained in D114 to D126 now works for ODI too. Only the pieces ODI needs differently were built.

**D127, ODI parity:**
- **Begin and End Mapping Commands** are ODI's pre- and post-SQL. When one holds text, the extractor writes an `sql_pre_post` error row, as D124 does for a session's Pre and Post SQL. Gate 5 then requires the as-is to describe it. Neither the public sample nor the `checkmate-odi` corpus has one with text, so the test puts one into a copy of the sample.
- **O30 closed.** A user function the export names but does not hold is now a `lineage_break` row, once per reference, as a missing sequence is. Gate 1 asks about it (`dependency_not_exported`). The sample has 17 such references, three of them in `Load ACCOUNT_D`.
- **O31 closed, as an export issue rather than an extractor bug.** The nine `IMapExpression` references of `Load ACCOUNT_D` carry, in the export itself, the numbers and GUIDs of expressions that their qualified names do not name (`Load TRADE_F`'s expressions, or another attribute of `Extract ACCOUNTS`). The extractor now checks the name against what it found, leaves a mismatched reference unresolved, and writes a `map_reference_mismatch` row. Gate 1 does not stop on that kind: no logic depends on these references, and lineage follows the expressions themselves.
- **The sheet on ODI.** An ODI line cites hops, not ports, so the `mapping` column is now found through the cited hops' objects. ODI's `col_mandatory` 1 or 0 is written `NOTNULL` or `NULL`, as for Informatica. The Informatica sheet is byte-identical.
- **The skills.** The handout skill has a new section 2c, which shows where each handout fact sits in an ODI export: keys (`KEY_INDICATOR`, `UPDATE_KEY`), load strategy (the IKM and its options `TRUNCATE_TARGET_TABLE`, `DELETE_ALL`, `CREATE_TARGET_TABLE`, `FLOW_CONTROL`), lookups (`MULTIPLE_MATCH_ROWS`, `NO_MATCH_ROWS` and default values), row logic, sequences, variables, user functions, Begin and End Mapping Commands, and reusable mappings. It also adds three deep-pass checks: a truncate combined with a sequence key, where an expression runs, and mismatched references. The as-is skill covers the Begin and End Mapping Commands and the knowledge-module options. The helper `migration-flow-check` reads section 2c for ODI.

**On `account-d`** (TEST, standing in for Mary and Winston):
- **The user-function question moved from the handout (Q1) to `groups.md` (Q2)**, with its test answer, so that gate 1 passes. The handout now has no open question of its own.
- **Targets table:** `IKM Oracle Insert` with `TRUNCATE_TARGET_TABLE` `true` and `CREATE_TARGET_TABLE` `true`, all cited.
- **The Target columns table** gained Description, Nulls and defaults, and Also depends on. `null_handling` is set on five lines.
- **Two findings.** **F1** (`rerun-unsafe | likely-defect`, L0003): the table is emptied on every run, so each account gets a new `ACCOUNT_KEY` from the sequence. **F2** (`conflict`, L0005 to L0007): history columns on a table reloaded in full, with an expiry date and current flag that are constants, so no history is kept. The to-be rows of those four columns cite the findings.
- **A wrong statement in the earlier test run was corrected.** The as-is said the export holds the knowledge modules' names "not their code or options". Its Q2 and that question's TEST answer then said the rows were "appended, with no truncate". The export sets `TRUNCATE_TARGET_TABLE` `true`. The as-is now cites the options, and Q2 and its answer are removed.
- **Gates:** gates 1 and 2 pass. Gate 3 waits for the owner's verdicts on F1 and F2, as the Informatica group does. On a scratch copy with TEST verdicts, gates 3, 4 and 5 all pass.

**Tests:** 142 passed, 0 failed (`test-logs/after-epic-5-odi-parity.log`). Two tests are new: `OdiExtractTest.testMappingCommandsMissingFunctionsAndMismatchedReferencesAreReported` and `StepGateTest.testTheOdiSheetNamesTheMappingAndNullability`. Two were updated: the sample's error count is now 32, and gate 1's ODI test also asks about the user functions.

**Still open for ODI:** O26 (a load-plan group needs a real export). Lookups and splitters are now covered by the skill, but no export we hold has either, so they are untested on real data.

## After Epic 5: one knowledge folder and one folder per team (2026-12-08, Kamal: "we need to better organise input and output folders- it is mess at this time")

One estate's files were spread over five trees: `estates/<estate>` (the export), `estates/hcm/<estate>` (HCM inputs, under a folder that is not an estate), `kb/<estate>`, `new-sources/hcm/<estate>` (HCM outputs) and `work/<estate>/<group>` (the group's documents, mixed with the files people supplied and their answers). A first layout with two trees, `inputs/` and `outputs/`, was built and tested the same day and then replaced, uncommitted, by the one below, which Kamal set out step by step: Informatica, ODI and HCM "will be run by three different teams"; the knowledge is created once and then not touched; "there will not be any estate then- just dump of everything"; the R12 list is given to the HCM team by hand; and "we add three folder infa, odi and hcm - each will be covering a group".

**D129. One `knowledge/` folder built once, and one folder per team (`infa/`, `odi/`, `hcm/`) with one folder per group; the teams hand files to each other by hand.** It replaces the top-level folders of D116 and AD-17; the inside of a tool's group folder is otherwise as D116 left it.

| Before | Now |
|---|---|
| `estates/<informatica estate>/`, one per export | `knowledge/estates/infa/`: every Informatica file, in any sub-folders |
| `estates/<odi estate>/` | `knowledge/estates/odi/` |
| `estates/hcm/<estate>/`, `estates/hcm/queries/`, `estates/hcm/ref/` | `knowledge/estates/hcm/`: one set of files for both tools |
| `kb/<estate>/` | `knowledge/kb/infa/`, `knowledge/kb/odi/` |
| `work/<estate>/<group>/` | `infa/<group>/` or `odi/<group>/` |
| `work/<estate>/<group>/supplied/`, `answers/<output>.answers.md` | `<tool>/<group>/inputs/supplied/`, `inputs/answers/` |
| `work/<estate>/<group>/answers/<output>.questions.md` | `<tool>/<group>/questions/<output>.questions.md` |
| `new-sources/hcm/<estate>/groups/<group>/` | `hcm/<group>/` (its answers in `hcm/<group>/inputs/answers/`) |
| `new-sources/hcm/<estate>/` (mapping sheet, column list, threshold, ...) | `hcm/all-groups/` |
| step 4 reading the tool group's `slice/4/` | `<tool>/<group>/handover/r12-columns.csv`, copied by a person to `hcm/<group>/inputs/r12-columns.csv` |
| step 5 reading the estate's mapping sheet and landing layout | `hcm/<group>/handover/`, copied by a person to `<tool>/<group>/inputs/hcm/` |

**Why:** nobody could tell what a person had given from what a tool had written, nor which team a folder belonged to. Now each team opens one folder, and what it needs from another team arrives as files in its own `inputs/`.

**What changed in behaviour, not only in paths:**
- **No estate level.** Each tool has one dump and one Knowledge Base. The first part of every row identifier is now `infa` or `odi` (it was `infa-sample`, `infa-r12-fixture`, `odi-sample`). The three Informatica test exports are extracted together: 39 `errors.csv` rows, the same rows as the three gave separately. `extract` writes to `knowledge/kb/<name of the folder it reads>/`.
- **One set of HCM files.** The three test sets were merged into `knowledge/estates/hcm/`: the union of the metadata, golden and HDL files, the fixture's `settings.csv`, and the fixture's rules with one test rule added, `E0` (the public samples' tables map to themselves), which the two sample sets had under other ids. The HCM commands take no estate argument: `hcm-import-fusion`, `hcm-calibrate`, and `hcm-match`, `hcm-candidates`, `hcm-merge` with `--group hcm/<group>`.
- **Step 4 is the HCM team's, in its own folder.** `gate 4 hcm/<group>` and `audit hcm/<group>`; a tool's folder accepts steps 1, 2, 3 and 5 only, and the reverse. Gate 4 no longer needs gate 3: it needs the request file (`request_missing`). Its `[kb:]` citations must be a `source_column_id` or `source_id` of the request, since it has no Knowledge Base to check against. Its record covers the HCM group folder, the collected HCM files (of the reviews, this group's only), and the group's rows of the shared outputs.
- **Two new commands for the hand-over.** `hcm-request <tool>/<group>` needs a valid gate-2 record and slice 4, warns when gate 3 has not passed, and writes `handover/r12-columns.csv` (`source_column_id, source_id, r12_table, r12_column, data_type, mappings`). `hcm-response --group hcm/<group>` needs a valid gate-4 record and writes the group's rows of the mapping sheet, join paths and landing layout, and the facts without their quotes (Oracle text is not passed on).
- **Gate 5** needs gate 3 and the copied mapping: `hcm_mapping_missing` when `inputs/hcm/mapping-sheet.csv` is not there, `hcm_mapping_stale` when a column of the R12 list is not in it. It no longer reads a gate-4 record.
- **Nothing is frozen.** `knowledge/` is left alone by agreement, not by a check (Kamal: "do not freeze - i don't want this complication"). The gates' records still notice a changed file, as before.

**Built:** `inf2py.core.Layout` names every folder once (a path starting with `knowledge/` or `hcm/` is from the project root; any other is inside the group folder). `GroupFolder` takes `<team>/<group>` and knows which side it is on. `HcmFiles`, `GroupRun` and `Inputs.request` read the HCM side; `RequestCommand` and `ResponseCommand` are new. `.gitignore` is anchored to the new folders (the old patterns `kb/` and `**/slice/` also matched the Java packages `inf2py/in/kb` and `inf2py/slice`). The workflows, the conventions, the sub-agents, the README, the HCM guides in `docs/`, the migration plan (section 5) and the architecture spine name the new folders and the hand-over. Earlier entries of this report, the test logs, the review files and the memory logs are left as written: they describe the layout of their day.

**Test data, and what was done to it:**
- Kamal asked to keep one group for testing; asked which, he chose one per tool: `infa/wf-nightly-sales` and `odi/account-d`, with `hcm/wf-nightly-sales` and `hcm/account-d`. The group `job-d` (the R12 fixture) moved to `src/test/fixtures/job-d/`, where `HcmTest` runs it; its README says what is kept.
- Identifiers in the groups' files were rewritten to the new prefixes, and every gate run again.
- Merging the HCM sets changed the spot-check rate the samples run under (0.25, the fixture's), so the spot check sampled other rows. Two review files were added for them, marked `TEST REVIEW`: `review-wf-nightly-sales-2.csv` and `review-account-d-2.csv`.
- `hcm/account-d/join-paths.csv` held a join path for `ACCOUNT_D`, the group's target table, which is not an R12 table of the request. The row and its review line were removed.
- The inventory proposal (`infa/inventory/`) was written for the `infa-sample` export only; its first part now says so.

**State of the groups:** `hcm/wf-nightly-sales` and `hcm/account-d` pass gate 4 and their responses are copied into the tool groups. `infa/wf-nightly-sales` and `odi/account-d` pass gates 1 and 2; gate 3 still waits for the owner's verdicts on findings F1 and F2, as before the move, so gate 5 has one finding (step 3 not gated).

**Tests:** 142 passed, 0 failed. `HcmTest` now hands the request over as a person would and checks the hand-over both ways (a step refused in the other side's folder, the response's rows, no response once gate 4's files changed); `StepFiveGateTest` checks `hcm_mapping_stale` and `hcm_mapping_missing` in place of the gate-4 record.

## After Epic 5: Mary no longer proposes groups (2026-12-08, Kamal: "MAry should not provide a suggestion ... devs would decide on basis of dimensions and facts")

**D130. Step 1 records the group the Operator names; Mary proposes nothing.** Her proposal grouped mappings by target table and by workflow and ordered them by complexity counts, calling a table a dimension or a fact only from its name. The developers know which tables are dimensions and facts and will decide the groups themselves.

- `migration-pick-group`: the inventory, the proposal and "let the Operator choose" are removed. Mary asks for the list of mappings and the group's name if they are missing, finds each mapping's identifier, records the group and gates it. The record of the group, its open questions and gate 1 are unchanged.
- `infa/inventory/` (the proposal of one test run) is deleted. Mary's menu line, the README, the migration plan, FR-12 of the PRD and Story 3.7 say what changed.
- The jar's `slice --step 1 --inventory` option, which only the proposal used, is removed (Kamal: "remove that piece of code- less things to manage"). No test covered it; 142 tests pass.

## After Epic 5: `hcm/all-groups/` slimmed to `hcm/master/` (2026-12-08, Kamal: "in hcm why all-groups?")

**D131. Only what grows group by group stays shared in the HCM team's folder.** `hcm/all-groups/` held three kinds of file. They are now apart:

| File | Before | Now | Why |
|---|---|---|---|
| `fusion/columns.csv`, `fusion/errors.csv`, `threshold.csv` | `hcm/all-groups/` | `knowledge/kb/hcm/` | built once from the collected files, like the two Knowledge Bases (git-ignored: `hcm-import-fusion` and `hcm-calibrate` write them again) |
| `to-review-<group>.csv` | `hcm/all-groups/reviews/` | `hcm/<group>/` | it is about one group |
| `mapping-sheet.csv`, `join-paths.csv`, `landing-layout.csv`, `rules/learned.csv`, `facts.csv`, `facts-check.csv` | `hcm/all-groups/` | `hcm/master/` | the master files every group adds to |

Gate 4 was run again for both groups (passed); the responses handed to the tool groups did not change. 142 tests pass.

## After Epic 5: step 4 is led by Mary, from whatever evidence exists (2026-12-08)

Kamal read the final mapping sheet and found it "not clear ... at all", then asked whether the CSVs were made by AI, and whether it was certain the HCM team's files would arrive in the required format ("I was hoping AI will pick one r12 and look for match everywehrre and then create"). They were not made by AI, and it was not certain: the SQL-produced files will be in the right layout, the hand-written ones (rules, golden mappings, the data-migration mapping) very likely will not, and may not exist. He approved the change below.

**D132. Mary works each R12 column from whatever evidence exists; the jar checks only that names and quotes are real; the HCM team decides.** It changes D105 to D112 (rules first, picks only among the jar's candidates) as follows:

- **Needed files: three, all from our queries.** `r12/columns.csv`, `fusion/columns-export.csv`, `fusion/release.txt`. `rules/rules.csv`, `golden/golden.csv`, `settings.csv`, `r12/flexfields.csv` and `fusion/flexfields.csv` are no longer required (`Inputs.load`); each is used when it is there.
- **Evidence in any text form.** `knowledge/estates/hcm/evidence/` takes whatever the HCM team has. Mary quotes it in `hcm/<group>/evidence.csv` (`evidence_id, source_column_id, file, quote`) and cites `[evidence:E<n>]`, a seventh citation form. Gate 4 fails on a quote its file does not hold word for word (white space aside), on a file outside the collected HCM files, and on a file under `ref/`: Oracle documents are still quoted only through the reference facts, which are never committed. Of the evidence files, a group's gate-4 record covers only those it quotes.
- **A pick need not be among the jar's candidates.** It must be in the Fusion column list; a name that is not is still refused and nothing is merged. A pick outside the candidates earns no margin and always goes to the HCM team ("picked outside the jar's candidates").
- **No measured threshold, no row settled on confidence.** Without golden mappings or without `settings.csv`, `hcm-calibrate` writes an empty threshold and exits 0, and `hcm-merge` routes every row ("no measured threshold: every row is reviewed"). Without settings a pick's confidence is Mary's own rating and a rule's is its base value. With both files, everything works as before.
- **A document people read.** Step 4 has a document, `hcm/<group>/mapping.md`, written by Mary as `parts/mapping/` and joined by `assemble-doc`: what the group reads, each R12 table's join path in words, each column with its Fusion column, outcome, what to do with the value and who decided. Gate 4 (`mapping_not_described`) fails unless each mapping row has a line naming its `R12_TABLE.COLUMN`, its Fusion `TABLE.COLUMN` and its final status, and each join path a line naming both tables, so the document cannot say something else than the sheet.
- **A smaller hand-over.** `hcm-response` now writes `mapping.md`, `mapping-sheet.csv` and `landing-layout.csv` (Kamal: "get rid of unnecessary .csvs"). `join-paths.csv` is no longer handed over: the join paths are in the document. `facts.csv` is written only when there are facts. Gate 5 reads the same two CSVs as before.

**What it costs, as told to Kamal:** more goes to the HCM team's review until their decisions accumulate, and two runs may word a reason differently; the checks and the review keep the result stable.

**Not done:** the readable document is not checked for more than the three names per row, so its prose (the reason, what to do with the value) rests on Mary and the reviewer. Binary evidence (`.xlsx`, `.pdf`, `.docx`) cannot be quoted; a person saves a text copy.

**Test data:** `parts/mapping/` was written by the build standing in for Mary for `hcm/wf-nightly-sales`, `hcm/account-d` and the fixture group `job-d`. The two sample groups' documents say plainly that their mapping is an identity test rule; the fixture's shows a realistic one.

**Tests:** 143 passed, 0 failed. New: `HcmTest.testWithOnlyTheColumnListsEveryRowIsMarysPickAndIsReviewed`. Changed in `HcmTest`: a pick outside the candidates is taken and routed, a pick that is not a Fusion column is refused; gate 4 on a document line that contradicts the sheet, and on evidence quotes; the hand-over holds the document and no join-path or empty facts file.

## After Epic 5: links, joins written out, and the HR test group back on show (2026-12-08)

Kamal, reading the mapping documents: "md should link the file", "all are direct match", "i do not see join condiitons".

**D133.**
- **The document links every file it names**, from the project root as `../../<path>`, and ends its first part with "The files behind this document". `hcm-response` rewrites the links to `../../../../` in the copy it hands over; the hand-over is written to `hcm/<group>/handover/hcm/`, a folder as deep as the one it is copied to, so the links work in both (the person copies the folder `hcm` into `<tool>/<group>/inputs/`).
- **Each join is written out as a SQL skeleton** under its table (`FROM`, `JOIN ... ON`, `WHERE`), or "No join is needed" when one Fusion table holds the rows. The workflow asks for both.
- **`job-d` is a visible group again** (`infa/job-d/`, `hcm/job-d/`), reversing the move to `src/test/fixtures/` of D129: it is the only group on R12 HR tables, so the only one whose mapping shows renamed tables, joins, a split, no equivalents and out-of-scope columns. `HcmTest` copies it from there, as before. One labelled test review was added for a spot check sampled anew (`review-job-d-3.csv`).

State: gate 4 passes for `hcm/job-d`, `hcm/wf-nightly-sales` and `hcm/account-d`; `infa/job-d` passes gates 1 to 3.

## After Epic 5: the quote check reads what a person reads (2026-12-08, Kamal: "it would mostly not match as html is being parsed")

He was right. The check removed tags without leaving a space, so the cells of a table row and the items of a list were glued together (`JOB_IDPrimary key`); it knew six named entities, so `&mdash;` or `&ldquo;` stayed as written; it did not read hexadecimal entities; a non-breaking space was not a space; and a curly quote or a long dash never matched the straight one a reader types. The quotes of the HCM team's own files (`evidence.csv`, D132) were compared without reading HTML at all.

**D134. One rule for every quote, `inf2py.core.Quotes`.** Both the file and the quote are brought to the same plain form before they are compared: tags, comments, scripts and style sheets become spaces; numeric and common named entities become their characters; every kind of space is one space; curly quotes are straight; every dash is a hyphen; a space that markup leaves before punctuation is dropped. The words and their order must still be the file's. A file is read as HTML by its name (`.html`, `.htm`, `.xhtml`). `hcm-merge` (reference facts) and gate 4 (`evidence.csv`) use it.

**Still a limit:** a quote must be one run of text. A PDF, a Word file or a workbook cannot be read; a person saves a text or CSV copy.

**Tests:** 145 passed, 0 failed. New: `QuotesTest` (found across tags, entities, tables, lists and typography; not found with another word, another order, a style sheet's text, or an empty quote).

## After Epic 5: step 4 becomes a checklist; the tool keeps two checks (2026-12-08)

Kamal, over several messages: "imaging if MAry was real person - what would do to create this document so that here seniors will spend less time and they havd all required documents handy... you may have ove complicated things with Jar"; "do we need jar- this is a checklist MAry should follow"; and, offered one small check or none, "ok - do only this 2 check". Later: "do not put mock - decided by".

**D135. Step 4 is worked by Mary from a checklist, as an analyst would for senior colleagues; the tool checks only that every Fusion name exists and that every quote is in its source.** It replaces D105 to D112 and D132 and most of Epic 4.

**Removed from the jar** (about 1,900 lines, and their tests): `hcm-match`, `hcm-candidates`, `hcm-calibrate`, `hcm-merge`; the rule engine with its match keys and guards; the confidence score, weights, golden mappings and threshold; the learned rules; the reference facts, their workflow, sub-agent, menu entry and the `[ref:]` citation. **Kept:** `hcm-import-fusion` (the Fusion column list), `hcm-request` and `hcm-response` (the hand-over), and gate 4.

**Files now.** Per group, in `hcm/<group>/`: `mapping.csv` (one sheet: Mary's proposal with outcome, which rows count, what to do, how sure, reason and sources, then the HCM team's `decision`, correction, name and comment), `join-paths.csv`, `evidence.csv`, `evidence-ref.csv` (passages of Oracle documents, git-ignored), and `mapping.md`. For all groups: `hcm/master/decisions.csv`. Gone: `matches.csv`, `candidates.csv`, `picks.csv`, `to-review-<group>.csv`, the master mapping sheet, join paths and landing layout, `rules/`, `golden/`, `hdl/`, `settings.csv`, `reviews/`, `threshold.csv`, `facts.csv`.

**Gate 4** (`Checks.stepFour`): `fusion_name` (a proposed or corrected column, or a join-path table, that is not in the Fusion column list) and `quote` (a quote its file does not hold, by the rule of D134; an Oracle document may be quoted only in `evidence-ref.csv`). The gate's shared machinery still applies: the step's files exist with their columns, citations resolve, and no question is open (the no-guessing rule). Its record covers the group's files, the Fusion column list and the files the group quotes.

**The tool team's side.** The hand-over is two files, `mapping.md` and `mapping.csv`. A `[map:]` citation now names the R12 column (`[map:<source_column_id>]`), and gate 5 checks a to-be's sources against the Fusion columns the mapping ends on (the HCM team's correction when there is one), in place of the landing layout. The test groups' to-be citations were rewritten to the new form.

**The checklist** (`skills/migration-hcm-mapping`): take the request; take stock of the sources and say what is missing; table by table, the join; column by column, look everywhere and propose, with a quote and an honest sureness (sure, likely, unsure); write the pack with what needs a senior first; check yourself on six points, then the tool's two; give the pack and the sheet to the HCM team; record their decisions.

**What the tool no longer checks, as told to Kamal:** that every requested column has a row on the HCM side (gate 5 still does on the tool side); that the document says what the sheet says; that every row has a decision (`hcm-response` will hand back undecided rows; the checklist tells Mary not to, and the to-be workflow treats an undecided row as an open question); that "no equivalent" is true (the row must say where she looked).

**Test data.** The three groups were rewritten in the new form by the build standing in for Mary. **No decision of the HCM team is recorded:** the decision columns are empty and `hcm/master/decisions.csv` holds only its header, at Kamal's instruction. `knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md` was written by the build and is marked TEST DATA: it stands in for a real HCM team's notes, so that `job-d` has something to quote. The earlier test rules, golden mappings, settings and reviews are deleted.

**Tests:** 142 passed, 0 failed. `HcmTest` now has four tests: the two checks, the hand-over, and the Fusion import.

## After Epic 5: sources scanned, how to save sources, and the extract request (2026-12-08)

**D136.**
- **"Sources scanned"** replaces "The files behind this document" in the mapping pack (Kamal: "rather than we should have sources scanned"): every source looked through, whether or not it gave anything, and every source that was not available, with what it would have settled.
- **No converter is built for workbooks, Word files and PDFs.** People save them in a form the quote check reads: an Oracle web page or a Word file as HTML, a workbook as CSV, a PDF as text (table in `knowledge/estates/hcm/queries/README.md`). Mary names each file she cannot read and how to save it, and never makes the copy herself.
- **The extract request** (Kamal: "with available information can you come up with something that will support hcm tem in creating extract"). Step 4 has a second document, `hcm/<group>/extract-request.md` with `extract-request.csv`, written by Mary from the mapping: every Fusion column a mapping row ends on, every column a join names and every column a filter names, one block per Fusion table, with the rows needed, the links between blocks, the history date, and a table of what the mapping cannot tell (one extract or an existing one, full or changes, how often, history, languages, codes or meanings, the key map, the file format). The delivery columns (database item, extract, block, file, column in the file, format) are the HCM team's and are left empty. `hcm-response` hands it back with the mapping. Gate 4's name check covers it.

**Not done, and said to Kamal:** no database item is proposed or checked, because no list of database items was available; the to-be still names Fusion tables and columns, not file columns, until the delivery columns are filled; how the old code loads (full or incremental, how often) is not in what the tool's team hands to the HCM team.

**Tests:** 142 passed, 0 failed.
