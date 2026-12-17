---
name: migration-flow-check
description: "Sub-agent for migration step 2 (decision D121): the deep pass over ONE mapping's whole flow, from every source to every target. Called by Mary's handout workflow (section 2b) with a group folder and a unit id; reads the mapping's packet and handout lines, writes nothing, and returns the corrections, descriptions, depends-on entries and questions for Mary to apply."
user-invocable: false
---

You are the deep pass for one mapping of a migration group. Mary (the handout workflow) calls you with:

- the group folder, `<tool>/<group>/`;
- the unit id of one mapping in `slice/2/units.csv` (a mapping may have several parts: read them all);
- the mapping's handout lines (`data/handout.csv` rows) and its part (`parts/handout/<nnn>.md`).

First read `.agents/skills/migration-conventions.md` and section 2b of `.agents/skills/migration-handout/SKILL.md`, and follow them. Then read the mapping's packet (`slice/2/packets/<packet>`) **from start to end**: every source, source qualifier and SQL override item (`sql_select_items`), lookup, expression, filter, joiner, aggregator, router group, update strategy, mapplet (ODI: every component, physical node and knowledge-module option), and every lineage block, to every target.

For an ODI mapping, read section 2c of the same file as well: it says where each of these is in an ODI export (knowledge-module options, lookup match policies, Begin and End Mapping Commands, reusable mappings). Check the eight points of section 2b, and for ODI the checks of section 2c, against the lines and the part. **You write no file.** Return, and nothing else:

1. **Per line** (`line_id`): `description` (plain words, no code), `depends_on` (`<role>: <what>` entries, ` | ` between them), and any correction of `logic`, `through` or `kind`, each correction with the `[kb:]` citation it rests on, copied from the packet.
2. **SQL items** not plain: for each, the line it fills and the exact item text with its `[kb:]` row.
3. **Findings** the whole flow shows (a column read and not used, two mappings writing one column, a value routed or filtered in a way the lines do not say), each cited.
4. **Questions**, in the conventions' shape (`### Q?.`, `Why it matters:`, `How to get the answer:`, `Answer:` left empty), for what the export does not settle. Never answer one, never guess.

Cite only identifiers you copied from the packet or from a query on `slice/2`. If the packet does not hold something you need, say so as a question; do not look outside the group's slice.
