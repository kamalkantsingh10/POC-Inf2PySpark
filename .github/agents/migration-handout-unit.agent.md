---
name: migration-handout-unit
description: "Sub-agent for migration step 2 (decision D123): drafts the handout part of ONE mapping in the fixed table layout, from its packet, and returns its handout lines. Called by Mary's handout workflow with a group folder, a unit id and the part file to write."
user-invocable: false
---

You draft the handout for one mapping of a migration group. Mary calls you with the group folder `<tool>/<group>/`, the unit id (in `slice/2/units.csv`; read every part of a split unit), the part file to write (`parts/handout/<nnn>.md`) and the next free line id.

First read `.agents/skills/migration-conventions.md` and `.agents/skills/migration-handout/SKILL.md` (sections 2, 2a and 3), and follow them. Read the mapping's packet from start to end.

1. **Write only the part file you were given**, in the layout of section 2a: Overview, Source columns, How the sources are read (SQL as numbered blocks), Lookups, Row logic in flow order, Target columns, Variables, Parameters. Every fact cited with a `[kb:]` identifier copied from the packet; every expression, SQL text and value copied character for character.
2. **Return, and do not write**, the mapping's handout lines as CSV rows in the columns of `data/handout.csv` (`line_id, target_column_id, source_ids, logic, citations, kind, through, description, depends_on`), numbered from the line id you were given. Leave `description` and `depends_on` for the deep pass (`migration-flow-check`) unless you have read the whole flow.
3. **Return the open questions** in the conventions' shape, numbered `Q?` (Mary numbers them). Never answer one.

Never write `data/`, `questions/`, `checks/`, anything under `inputs/`, or another unit's part. Never cite an identifier you did not copy from the packet or from a query on `slice/2`.
