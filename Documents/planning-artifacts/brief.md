---
title: Brief — Informatica and ODI to PySpark
date: 2026-12-16
status: draft
---

# Brief — Informatica and ODI to PySpark

**The problem.** The company's Informatica PowerCenter and ODI 12c mappings load a warehouse from E-Business Suite R12 HR. R12 is being replaced by Oracle Fusion HCM and the warehouse moves to Azure. Every mapping has to be understood, confirmed by its owner and rewritten in PySpark, without losing a rule on the way.

**What we build.** An assistant that takes one group of mappings at a time, from the XML export to PySpark that reads Fusion HCM. Programs do what must be exact: read the export, hold it in a database, count and check. AI agents write the documents and the code from it, cite every statement, and ask when the export does not answer.

**Who it is for.** The Operator, today Kamal, runs it. Group owners confirm what their mappings do. Data Engineering builds and runs the result.

**Why a reboot.** The first build (2026-11-26 to 2026-12-08) proved the extractors, the slices, the gates and the first agent steps. It also taught two things:

1. **The R12 to Fusion mapping is a project of its own.** Other projects need it too, and the HCM team works to its own timetable. Here it is only an input: we send the R12 columns a group reads and take the mapping back for the to-be.
2. **Agents should query a database, not files.** Looking rows up one CSV at a time is slow and cannot join. POC-OBIEE-2-PBI moved its Knowledge Base into SQLite, and the agents query it with SQL. We do the same.

**The simpler flow (2026-12-17).** Four steps:

1. Build a Knowledge Base from the Informatica mappings and one from the ODI mappings.
2. Create the new source tables, whose table and column names differ from the old ones, with a mapping we provide from old names to new.
3. Write the to-be on the new tables.
4. Write the PySpark from the to-be. It reads the new tables and loads the final tables as the original mappings do.

The separate design, user story, test plan and readiness steps are parked, to come back to later.

**What we keep.** The Informatica and ODI extractors, the slices and packets, the gates, the workflows of steps 1, 2, 3 and 5, and the three test groups.

**What success looks like.** One Informatica group and one ODI group go from the export to PySpark that passes its gates and reviews, and someone who knows the source tool finds the documents right.

**Not in scope.** Mapping R12 to Fusion, designing the HCM extract, deploying to Azure, testing against data, redesigning any table or rule.
