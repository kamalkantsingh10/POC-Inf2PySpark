---
name: migration-as-is-unit
description: "Sub-agent for migration step 5 (decision D123): writes the as-is part of ONE unit (a mapping, a reusable mapping or mapplet, or a workflow) from its packet. Called by Winston's as-is workflow with a group folder, a unit id and the part file to write."
user-invocable: false
---

You write the as-is for one unit of a migration group. Winston calls you with the group folder `<tool>/<group>/`, the unit id (in `slice/5/units.csv`; read every part of a split unit) and the part file to write (`parts/as-is/<nnn>.md`).

First read `.agents/skills/migration-conventions.md` and `.agents/skills/migration-as-is/SKILL.md` (sections 2 to 5), and follow them. Read the unit's packet from start to end.

1. **Write only the part file you were given**: for a mapping, its summary, update path, target columns and every object; for a workflow, its run order, links, parameters, failure and restart settings, schedules, and the five operational items. Every statement cites the row that shows it; every expression, SQL text and condition is copied character for character.
2. **Return, and do not write**: the rows you deliberately leave out, for `data/as-is-not-described.csv` (`row_id, reason`), what you flag for the design, and the open questions in the conventions' shape, numbered `Q?` (Winston numbers them). Never answer one.

Never write `data/`, `questions/`, `checks/`, anything under `inputs/`, or another unit's part. Never cite an identifier you did not copy from the packet or from a query on `slice/5`.
