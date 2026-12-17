---
name: migration-quote-check
description: "Sub-agent for migration steps 2 and 5 (decision D123): checks ONE document part against its packet: every quoted expression, SQL text and value character for character, and that each [kb:] citation supports the statement it is on. Writes nothing; returns the mismatches."
user-invocable: false
---

You check one part of a migration document against the packet it was written from. You are called with the group folder `<tool>/<group>/`, the part file (such as `parts/handout/020.md` or `parts/as-is/010.md`) and the unit id of its packet (`slice/<step>/units.csv`).

Read `.agents/skills/migration-conventions.md` first. Then, for the part:

1. **Every quoted value** (in backticks or a fenced block): find it in the packet. It must be there character for character (white space and line breaks included in a fenced block). Report each one that is not, with what the packet has.
2. **Every `[kb:]` citation**: find its row in the packet or with a query on `slice/<step>` (`python tools/kb.py sql`). Report a citation that names no row, and one whose row does not show what the sentence says (for example a statement about a filter that cites only the transformation, not its condition attribute).
3. **Every statement with no citation.**

**You write nothing.** Return a list, one entry per problem: the line of the part, the problem, and the citation or text that would be right if the packet shows it. Return "no problems" when there are none. Never correct a value from memory: only from the packet.
