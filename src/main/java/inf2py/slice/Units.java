package inf2py.slice;

import inf2py.core.Text;
import inf2py.in.kb.Citations;
import inf2py.in.kb.CsvReader;
import inf2py.in.kb.KbFolder;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The units of a step and their packets (AD-11). Units per step: 1 one per entity the group loads; 2 and 6-design
 * one per chosen mapping; 3 one per batch of at most 50 handout lines; 4 one per source table of the R12 list;
 * 5 one per chosen mapping, then one per workflow, worklet, ODI package or load plan of the group.
 *
 * <p>A unit is a list of blocks. When its packet would pass the limit, it is split into numbered units along the
 * blocks, in order; a block (an object with everything below it) is never split. Each part's packet begins with a
 * summary of the other parts of the same unit: their unit ids and what they hold, by name and citation, no content.
 */
final class Units {

    static final int HANDOUT_BATCH = 50;
    /** In a summary, a kind with more objects than this in one part is given as a count with its first and last. */
    static final int SUMMARY_LIST = 3;

    /** One unit of work: its number, order, title, object and packet text. */
    static final class Unit {
        String id;
        int position;
        final String title;
        final String objectId;
        String text;
        /** For a part of a split unit, every part of that unit, so its summary can name them by unit id. */
        List<Unit> partsOfSameUnit;

        Unit(String title, String objectId) {
            this.title = title;
            this.objectId = objectId;
        }
    }

    private static final class Draft {
        final String title;
        final String objectId;
        final List<Packets.Block> blocks = new ArrayList<>();

        Draft(String title, String objectId) {
            this.title = title;
            this.objectId = objectId;
        }
    }

    private final KbFolder kb;
    private final Selection selection;
    private final Packets packets;
    private final int limit;
    private final String estate;
    private final String group;
    private final String step;

    Units(KbFolder kb, Selection selection, Packets packets, int limit, String estate, String group, String step) {
        this.kb = kb;
        this.selection = selection;
        this.packets = packets;
        this.limit = limit;
        this.estate = estate;
        this.group = group;
        this.step = step;
    }

    List<Unit> cut(String stepToken, Path handout) throws IOException {
        List<Draft> drafts = new ArrayList<>();
        switch (stepToken) {
            case "1":
                drafts.addAll(entityUnits());
                break;
            case "2":
            case "6-design":
                drafts.addAll(mappingUnits());
                break;
            case "3":
                drafts.addAll(handoutUnits(handout));
                break;
            case "4":
                drafts.addAll(sourceUnits());
                break;
            case "5":
                drafts.addAll(mappingUnits());
                drafts.addAll(runnerUnits());
                break;
            default:
                throw new IllegalArgumentException("no units for step " + stepToken);
        }
        List<Unit> units = new ArrayList<>();
        for (Draft d : drafts) {
            units.addAll(split(d));
        }
        int n = 1;
        for (Unit u : units) {
            u.id = String.format("%04d", n);
            u.position = n;
            n++;
        }
        // Each packet names its own unit id, and a part's summary names the other parts by theirs.
        for (Unit u : units) {
            u.text = resolveParts(u).replace(PLACEHOLDER, u.id);
        }
        return units;
    }

    // ---- units per step -------------------------------------------------------------------------------------

    private List<String> sortedMembersOfKinds(Set<String> kinds, boolean chosenOnly) {
        List<String> out = new ArrayList<>();
        for (String id : selection.members.keySet()) {
            if (kinds.contains(selection.kind(id)) && (!chosenOnly || selection.chosen.contains(id))) {
                out.add(id);
            }
        }
        out.sort(Text::compare);
        return out;
    }

    private List<Draft> mappingUnits() throws IOException {
        List<Draft> out = new ArrayList<>();
        // The chosen mappings first, then the reusable mappings they use (an ODI REUSABLEMAPPING), each a unit of
        // its own, so its logic is in a packet too.
        List<String> mappings = sortedMembersOfKinds(Set.of("mapping", "odi_mapping"), true);
        for (String m : sortedMembersOfKinds(Set.of("mapping", "odi_mapping"), false)) {
            if (!mappings.contains(m) && !selection.members.get(m).startsWith(Selection.CONTEXT)) {
                mappings.add(m);
            }
        }
        for (String m : mappings) {
            String used = selection.chosen.contains(m) ? "" : " (" + selection.members.get(m) + ")";
            Draft d = new Draft(selection.kind(m) + " " + packets.name(m) + used, m);
            Set<String> inside = packets.subtreeIds(m);
            d.blocks.add(packets.objectRow(m, 0));
            for (String child : packets.orderedChildren(m)) {
                d.blocks.add(packets.subtree(child, 1));
            }
            addDependencies(d, inside);
            addLineage(d, inside);
            addErrors(d, inside);
            out.add(d);
        }
        return out;
    }

    private List<Draft> runnerUnits() throws IOException {
        List<Draft> out = new ArrayList<>();
        for (String w : sortedMembersOfKinds(Set.of("workflow", "worklet", "odi_package", "odi_load_plan"), false)) {
            if (selection.members.get(w).startsWith(Selection.CONTEXT)) {
                continue;
            }
            Draft d = new Draft(selection.kind(w) + " " + packets.name(w), w);
            Set<String> inside = packets.subtreeIds(w);
            d.blocks.add(packets.objectRow(w, 0));
            for (String child : packets.orderedChildren(w)) {
                d.blocks.add(packets.subtree(child, 1));
            }
            addDependencies(d, inside);
            addParameters(d);
            addErrors(d, inside);
            out.add(d);
        }
        return out;
    }

    private List<Draft> entityUnits() throws IOException {
        List<Draft> out = new ArrayList<>();
        List<String[]> entities = new ArrayList<>();
        // The entities the chosen mappings load: an entity whose mapping_ids names a chosen mapping.
        for (String[] e : kb.rows("entities")) {
            boolean loaded = false;
            for (String m : e[2].isEmpty() ? new String[0] : e[2].split("\\|")) {
                loaded |= selection.chosen.contains(m);
            }
            if (loaded) {
                entities.add(e);
            }
        }
        entities.sort(Text.byColumn(0));
        for (String[] e : entities) {
            Draft d = new Draft("entity " + packets.name(e[1]), e[1]);
            d.blocks.add(packets.tableRow("entities", e, "entity " + packets.name(e[1]), 0));
            d.blocks.add(packets.objectRow(e[1], 1));
            StringBuilder mappings = new StringBuilder("== mappings and workflows of this entity\n");
            for (String list : List.of(e[2], e[3])) {
                for (String id : list.isEmpty() ? new String[0] : list.split("\\|")) {
                    mappings.append(selection.kind(id)).append(' ').append(packets.name(id)).append("  ")
                            .append(Citations.kb(id)).append(selection.members.containsKey(id) ? "  (in the group)" : "  (not in the group)").append('\n');
                }
            }
            d.blocks.add(new Packets.Block("mappings and workflows of this entity", "", mappings.toString()));
            out.add(d);
        }
        return out;
    }

    private List<Draft> sourceUnits() throws IOException {
        Map<String, List<String[]>> bySource = new LinkedHashMap<>();
        List<String[]> scols = new ArrayList<>();
        for (String[] s : kb.rows("source_columns")) {
            if (selection.chosen.contains(s[1])) {
                scols.add(s);
            }
        }
        scols.sort(Text.byColumn(0));
        for (String[] s : scols) {
            bySource.computeIfAbsent(s[2], k -> new ArrayList<>()).add(s);
        }
        List<String> sources = new ArrayList<>(bySource.keySet());
        sources.sort(Text::compare);
        Map<String, List<String[]>> hopsFrom = new LinkedHashMap<>();
        for (String[] h : kb.rows("column_lineage")) {
            hopsFrom.computeIfAbsent(h[3], k -> new ArrayList<>()).add(h);
        }
        List<Draft> out = new ArrayList<>();
        for (String source : sources) {
            Draft d = new Draft("source " + packets.name(source), source);
            d.blocks.add(packets.objectRow(source, 0));
            for (String[] s : bySource.get(source)) {
                StringBuilder text = new StringBuilder(packets.tableRow("source_columns", s, "source column "
                        + s[3], 1).text);
                text.append(packets.objectRow(s[1], 2).text);
                List<String[]> hops = new ArrayList<>(hopsFrom.getOrDefault(s[1], List.of()));
                hops.sort(Text.byColumn(0));
                if (!hops.isEmpty()) {
                    text.append(packets.hopsBlock("where this column goes (the hop leaving it, per target column)", "",
                            hops, 2).text);
                }
                d.blocks.add(new Packets.Block("source column " + s[3], Citations.kb(s[0]), text.toString()));
            }
            out.add(d);
        }
        return out;
    }

    private List<Draft> handoutUnits(Path handout) throws IOException {
        List<String[]> rows = CsvReader.read(handout);
        List<Draft> out = new ArrayList<>();
        if (rows.isEmpty()) {
            return out;
        }
        String[] header = rows.get(0);
        List<String[]> lines = rows.subList(1, rows.size());
        for (int start = 0; start < lines.size(); start += HANDOUT_BATCH) {
            int end = Math.min(lines.size(), start + HANDOUT_BATCH);
            Draft d = new Draft("handout lines " + (start + 1) + " to " + end, "");
            for (String[] line : lines.subList(start, end)) {
                StringBuilder text = new StringBuilder("== handout line ").append(line.length > 0 ? line[0] : "").append('\n');
                for (int i = 0; i < header.length && i < line.length; i++) {
                    if (!line[i].isEmpty()) {
                        String v = line[i];
                        text.append(header[i]).append(v.indexOf('\n') >= 0 ? ":\n<<<\n" + v + "\n>>>\n" : ": " + v + "\n");
                    }
                }
                d.blocks.add(new Packets.Block("handout line " + (line.length > 0 ? line[0] : ""), "", text.toString()));
            }
            out.add(d);
        }
        return out;
    }

    // ---- blocks shared by several unit kinds --------------------------------------------------------------------

    /** The objects the unit depends on, each with what is below it, and the dependency rows themselves. */
    private void addDependencies(Draft d, Set<String> inside) throws IOException {
        List<String[]> deps = new ArrayList<>();
        Set<String> targets = new LinkedHashSet<>();
        for (String[] dep : kb.rows("dependencies")) {
            if (inside.contains(dep[1])) {
                deps.add(dep);
                targets.add(dep[2]);
            }
        }
        if (deps.isEmpty()) {
            return;
        }
        deps.sort(Text.byColumn(0));
        d.blocks.add(packets.dependenciesBlock("what this unit depends on or runs", deps, 0));
        List<String> sorted = new ArrayList<>(targets);
        sorted.sort(Text::compare);
        for (String t : sorted) {
            if (inside.contains(t) || !selection.members.containsKey(t)) {
                continue;
            }
            String kind = selection.kind(t);
            boolean whole = !kind.equals("mapping") && !kind.equals("odi_mapping");
            d.blocks.add(whole ? packets.subtree(t, 1) : packets.objectRow(t, 1));
        }
    }

    /** For each target column the unit's objects feed: the lineage hops through them, in hop order. */
    private void addLineage(Draft d, Set<String> inside) throws IOException {
        Map<String, List<String[]>> byTcol = new LinkedHashMap<>();
        for (String[] h : kb.rows("column_lineage")) {
            if (inside.contains(h[3]) || inside.contains(h[4])) {
                if ((h[3].isEmpty() || selection.members.containsKey(h[3])) && selection.members.containsKey(h[4])) {
                    byTcol.computeIfAbsent(h[1], k -> new ArrayList<>()).add(h);
                }
            }
        }
        List<String> tcols = new ArrayList<>(byTcol.keySet());
        tcols.sort(Text::compare);
        for (String tcol : tcols) {
            List<String[]> hops = byTcol.get(tcol);
            hops.sort((a, b) -> {
                int c = Long.compare(parse(a[2]), parse(b[2]));
                return c != 0 ? c : Text.compare(a[0], b[0]);
            });
            d.blocks.add(packets.hopsBlock("lineage of target column " + tcolName(tcol), Citations.kb(tcol), hops, 0));
        }
    }

    private void addParameters(Draft d) throws IOException {
        if (!kb.has("parameters")) {
            return;
        }
        List<String[]> params = new ArrayList<>();
        for (String[] p : kb.rows("parameters")) {
            if (selection.members.containsKey(p[0])) {
                params.add(p);
            }
        }
        if (!params.isEmpty()) {
            params.sort(Text.byColumn(0));
            d.blocks.add(packets.rowsBlock("parameters of the group (Global and the sections naming its workflows and sessions)",
                    "", "parameters", params, 0));
        }
    }

    private void addErrors(Draft d, Set<String> inside) throws IOException {
        List<String[]> errors = new ArrayList<>();
        for (String[] e : kb.rows("errors")) {
            if (inside.contains(e[3]) && !e[0].equals("duplicate_identifier")) {
                errors.add(e);
            }
        }
        for (String[] e : kb.rows("errors")) {
            if (inside.contains(e[3]) && e[0].equals("duplicate_identifier")) {
                errors.add(e);
            }
        }
        if (errors.isEmpty()) {
            return;
        }
        StringBuilder text = new StringBuilder("== what the extractor could not capture for this unit (errors.csv)\n");
        for (String[] e : errors) {
            text.append(e[0]).append(": ").append(e[4]).append("  ").append(Citations.kb(e[3])).append('\n');
        }
        d.blocks.add(new Packets.Block("errors of this unit", "", text.toString()));
    }

    private static String tcolName(String tcol) {
        int i = tcol.lastIndexOf("::");
        return i < 0 ? tcol : tcol.substring(i + 2);
    }

    private static long parse(String n) {
        try {
            return Long.parseLong(n);
        } catch (NumberFormatException e) {
            return Long.MAX_VALUE;
        }
    }

    // ---- packets and the split --------------------------------------------------------------------------------

    private static final String PLACEHOLDER = "\u0000UNIT\u0000";

    private String header(String title, String part) {
        return "Packet " + PLACEHOLDER + ", step " + step + ", group " + group + ", estate " + estate + "\n"
                + "Unit: " + title + part + "\n"
                + "Every fact below is followed by its citation in [kb:...]. Copy citations from here or from find;"
                + " never type one. A value between <<< and >>> lines is exact, line breaks included.\n\n";
    }

    private List<Unit> split(Draft d) {
        StringBuilder whole = new StringBuilder(header(d.title, ""));
        for (Packets.Block b : d.blocks) {
            whole.append(b.text);
        }
        if (whole.length() <= limit || d.blocks.size() <= 1) {
            Unit u = new Unit(d.title, d.objectId);
            u.text = whole.toString();
            return List.of(u);
        }
        // Pack the blocks into parts with some room; if a part's packet (with the summary of the other parts) is still
        // over the limit, pack again with less room. A single block larger than the room stays whole.
        int room = limit - header(d.title, " (part 999 of 999)").length();
        List<Unit> out = null;
        int bestOver = Integer.MAX_VALUE;
        for (int attempt = 0; attempt < 50; attempt++) {
            List<Unit> tried = pack(d, room);
            int over = 0;
            for (Unit u : tried) {
                over = Math.max(over, u.text.length() - limit);
            }
            if (over < bestOver) {
                bestOver = over;
                out = tried;
            }
            if (over <= 0 || room <= limit / 10) {
                break;
            }
            room = Math.max(limit / 10, room - over - 200);
        }
        relink(out);
        return out;
    }

    /** Packs the unit's blocks in order into parts of at most {@code room} characters of blocks each. */
    private List<Unit> pack(Draft d, int room) {
        List<List<Packets.Block>> parts = new ArrayList<>();
        List<Packets.Block> current = new ArrayList<>();
        int size = 0;
        for (Packets.Block b : d.blocks) {
            if (!current.isEmpty() && size + b.text.length() > room) {
                parts.add(current);
                current = new ArrayList<>();
                size = 0;
            }
            current.add(b);
            size += b.text.length();
        }
        parts.add(current);
        List<Unit> out = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            String partLabel = " (part " + (i + 1) + " of " + parts.size() + ")";
            Unit u = new Unit(d.title + partLabel, d.objectId);
            StringBuilder text = new StringBuilder(header(d.title, partLabel));
            text.append("Other parts of this unit, which this packet does not hold:\n");
            for (int j = 0; j < parts.size(); j++) {
                if (j != i) {
                    text.append(summary(parts.get(j), j));
                }
            }
            text.append('\n');
            for (Packets.Block b : parts.get(i)) {
                text.append(b.text);
            }
            u.text = text.toString();
            out.add(u);
        }
        return out;
    }

    private String summary(List<Packets.Block> blocks, int index) {
        StringBuilder s = new StringBuilder("- part ").append(index + 1).append(" (unit ").append(PART_REF).append(index)
                .append("): ");
        Map<String, List<Packets.Block>> byKind = new LinkedHashMap<>();
        for (Packets.Block b : blocks) {
            String kind = b.title.contains(" ") ? b.title.substring(0, b.title.indexOf(' ')) : b.title;
            byKind.computeIfAbsent(kind, k -> new ArrayList<>()).add(b);
        }
        List<String> pieces = new ArrayList<>();
        for (Map.Entry<String, List<Packets.Block>> e : byKind.entrySet()) {
            List<Packets.Block> list = e.getValue();
            if (list.size() <= SUMMARY_LIST) {
                for (Packets.Block b : list) {
                    pieces.add(b.title + (b.citation.isEmpty() ? "" : " " + b.citation));
                }
            } else {
                Packets.Block first = list.get(0);
                Packets.Block last = list.get(list.size() - 1);
                pieces.add(list.size() + " " + e.getKey() + " blocks, from " + first.title + " " + first.citation
                        + " to " + last.title + " " + last.citation);
            }
        }
        s.append(String.join("; ", pieces)).append('\n');
        return s.toString();
    }

    private static final String PART_REF = "\u0000PART";

    private static void relink(List<Unit> parts) {
        for (Unit u : parts) {
            u.partsOfSameUnit = parts;
        }
    }

    /** Replaces the part references of a split unit's summaries with the parts' unit ids, once known. */
    private static String resolveParts(Unit u) {
        String text = u.text;
        if (u.partsOfSameUnit == null) {
            return text;
        }
        for (int j = 0; j < u.partsOfSameUnit.size(); j++) {
            text = text.replace(PART_REF + j + ")", u.partsOfSameUnit.get(j).id + ")");
        }
        return text;
    }
}
