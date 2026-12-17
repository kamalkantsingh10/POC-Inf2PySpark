---
title: Product Brief — Informatica and ODI to PySpark Migration Assistant
status: final
created: 2026-11-26
updated: 2026-11-26
---

# Product Brief — Informatica and ODI to PySpark Migration Assistant

**Owner:** Kamal · **Reader:** Kamal and whoever writes the PRD and architecture next · **Kind:** working brief, not a pitch

## Summary

Moving ETL from Informatica PowerCenter and Oracle Data Integrator (ODI) to Spark is slow for the same reason the OBIEE migration was slow. Before anyone can write the new code, someone has to work out by hand what each mapping does, column by column, and in what order the workflow runs the mappings.

This project uses the same method as the OBIEE to Power BI project (POC-OBIEE-2-PBI). The work goes in this order:

1. **XML exports.** We export the full PowerCenter estate and the full ODI 12c estate, each in one go. They are separate estates, in separate folders.
2. **Knowledge Base.** A plain Java program, delivered as a jar, reads each estate into its own **Knowledge Base**. This is a folder of CSV tables with a schema file that describes every table and column. No AI takes part.
3. **The migration and its stages.** On top of the Knowledge Base we build the migration one stage at a time, and run it **one group at a time**: the mappings, with their workflows and everything they need, that load one entity such as a dimension. For each group, agents write a source-to-target handout with the list of R12 tables and columns it reads, map those columns to Oracle Fusion HCM (the new source), and then write the **as-is**, the **to-be**, the design and the **PySpark**. A jar check and a review close each step. The steps are set out in `../../migration-plan.md`, which supersedes the stage table below.

**Phase 1 is finished when one group goes from its XML export to generated PySpark that passes the jar's structural checks.** Phase 1 does not compare any data.

## The problem

- Understanding a mapping is the expensive step. Expressions, lookups, filters, SQL overrides and update strategies are spread across transformations and sessions. In ODI, part of the logic sits in the knowledge modules, not in the mapping.
- A converter that only translates code gives no evidence that it understood the mapping. Nobody can review the result without redoing the analysis.
- The target system does not allow importing libraries, so anything built on third-party packages cannot run where the work happens.

## Who this serves

- **Kamal, as operator and builder.** He runs the jar, reads what it could not parse, runs the skills, and confirms what they propose.
- **The people who read the output:** ETL owners who confirm the as-is document, and the Data Engineering team who will run and maintain the PySpark on Fabric.

## The stages

| # | Stage | Done by | What comes out |
|---|---|---|---|
| 1 | **Export** | Source owner | The full PowerCenter repository as XML, and the full ODI 12c repository as XML, each in its own estate folder |
| 2 | **Extract** | The jar | The Knowledge Base, its schema file, an errors list and a list of content not read |
| 3 | **Slice** | The jar | The part of the Knowledge Base a stage needs, small enough for a skill to read. Cut whenever a stage needs data, by what it needs |
| 4 | **Describe the workflow as it is** | Skill, then a jar check | The as-is document: what the workflow loads, in what order, and every rule in plain language, each citing a Knowledge Base row |
| 5 | **Design the to-be** | Skill, then a jar check | For each target: the Fabric lakehouse table, how it is loaded (overwrite, append, merge, SCD2), and for every target column the source and rule behind it |
| 6 | **Generate PySpark** | Skill, then a jar check | The PySpark for the workflow; its exact shape is defined later (see open questions) |

The Knowledge Base is built once per estate and is never edited afterwards. Slices are cut from it as often as needed, each to the data one stage needs. Stages 4 to 6 repeat for each group.

**What the Knowledge Base captures** (the PRD sets the full list)

- **PowerCenter:** folders, sources, targets and their fields, mappings, mapplets, transformations and their ports, expressions, how ports are connected, lookups, filters, SQL overrides, sessions and their overrides, workflows and worklets, tasks and the links between them with their conditions, and parameters and variables.
- **ODI 12c:** models, datastores and columns, mappings and their components, attribute expressions, joins and filters, the knowledge modules and options each mapping uses, packages and their steps, scenarios, load plans, variables, sequences and user functions.
- **For both:** lineage from each target column back to its source columns, through every transformation in between.

## Rules

- No AI takes part in extraction or slicing. The same export always produces the same Knowledge Base.
- Expressions and SQL are copied character for character and never rewritten in the Knowledge Base.
- The jar never guesses. Anything it cannot read is listed, so a gap is visible.
- No agent guesses either, at any step. What the Knowledge Base, an earlier confirmed output or the user has not settled becomes an open question, and no step proceeds until every open question is answered.
- Every row has a stable identifier, so a document or a line of generated code can point at the exact row behind it.
- The Knowledge Base describes itself: a schema file lists every table and every column, with what it means and what it refers to.
- The workflow is the specification. Conversion is like for like: no redesign of the tables or the logic on the way.

**Platform and formats**

- The jar is built for Java 11 and uses nothing beyond the JDK.
- Every agent runs in GitHub Copilot. The agents are the existing BMAD agents, each given workflows for its steps.
- The Knowledge Base is a folder of CSV files.
- The generated code is PySpark for Microsoft Fabric / Synapse Spark.

## Phase 1 is done when

1. One command turns a full PowerCenter export, or a full ODI 12c export, into that estate's Knowledge Base with its schema file, using nothing beyond Java 11.
2. A second command cuts a slice of the Knowledge Base by what a stage needs, for example one group of mappings.
3. A skill writes the as-is document for that workflow, and every factual statement in it cites a Knowledge Base row.
4. A skill writes the to-be design, and every target column in it is traced to its source, or to a constant, or is listed as unresolved.
5. A skill generates the PySpark, and the jar check passes:
   - every target column is written by the code;
   - every transformation of the workflow is accounted for;
   - every generated block cites the rows it comes from.
6. Someone who knows the source tool has read one as-is document and one set of generated code and found them correct enough to build on.

Items 3 to 6 are done on one group of mappings.

## What we keep from the OBIEE project

- The shape: a jar with no libraries, a file folder as the boundary between the jar and the skills, one agent with several skills, and a check after every skill.
- The Knowledge Base conventions: CSV tables, a schema file, row identifiers with the estate name in front, and the errors and not-read lists.
- The document conventions: a status line, citations of Knowledge Base rows, and numbered open questions with an `Answer:` line.
- The build approach: a brief, a PRD, an architecture, epics, stories, then a build, step by step.

## Out of phase 1

- Running the generated code on Fabric and comparing its results with the legacy system.
- ODI 11g interfaces and Informatica cloud (IICS) exports.
- Moving the source data itself.

None of these is rejected. They are out of phase 1 so that phase 1 can finish.

## What we do not know

**Known gaps**

- **No export from our own estate yet.** Public samples exist for both formats, and some carry a licence (see the addendum). Development uses them until a real export arrives.
- **ODI's export format has no public schema.** The ODI reader is reverse-engineered from samples. The not-read list is what keeps it honest.
- **No Fabric workspace or database access.** Whether the generated code runs, and whether its numbers match, is untested in phase 1.

**Open questions**

- **The shape of the generated code.** To be defined later. Is it one notebook per mapping or per workflow? Does it write lakehouse Delta tables or the warehouse? Do the workflow's run order and conditions become a Fabric Data Pipeline in phase 1, or stay a document?
- **Logic that cannot be converted faithfully.** To be defined later. This covers stored procedures, Java or custom transformations, and SQL generated by an ODI knowledge module that the export does not hold. Is such logic listed as not converted with a reason, or converted as far as possible and flagged? The answer also decides what "accounted for" means in the code check.
- **Expression translation.** Who translates Informatica expressions (`IIF`, `DECODE`, `TO_DATE` formats, `:LKP` calls) and Oracle SQL in ODI into PySpark? The skill could do it each time. Or the jar could hold a fixed table of function equivalents that the skill must use, which would make the translation repeatable and checkable.
- **ODI knowledge modules.** How much of the loading logic lives in custom knowledge modules in our estate? A standard knowledge module (incremental update, SCD) maps to a known load pattern. A custom one may need reading by hand.
- **The Fabric target.** How are tables named, and how do connections and parameter files carry over?
- **Checking the code without libraries.** The jar can check the generated code's citations and coverage as text. Whether the target system has Python to check that the code at least parses is unknown.
