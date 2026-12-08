package inf2py.gate;

import inf2py.core.Layout;
import inf2py.in.kb.CsvReader;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@code source-to-target.csv} (decision D117): the handout as a classic source-to-target mapping sheet, one row per
 * pair of a handout line and one of its source columns (one row with no source for a sequence, a constant or a
 * function). Written by {@code assemble-doc} beside {@code handout.md}, only from {@code data/handout.csv}, the
 * step-2 slice and, once step 3 has run, the owner's confirmations: nothing in it is written by hand, so it cannot
 * differ from the handout. It is for people (a spreadsheet); no gate reads it.
 */
final class SourceToTarget {

    static final String FILE = "source-to-target.csv";
    /** The key under which a cached native table keeps its header row. */
    private static final String HEADER = "\u0000header";
    static final List<String> COLUMNS = List.of("line_id", "mapping", "target_table", "target_column", "target_type", "kind",
            "source_table", "source_column", "source_type", "through", "rule", "description", "null_handling", "target_nullable", "also_depends_on", "sql_override",
            "confirmation", "owner_note", "findings", "lineage");

    private SourceToTarget() {
    }

    /** Writes the sheet; returns its row count, or -1 when the handout or the step-2 slice is not there. */
    static int write(GroupFolder group) throws IOException {
        Path handout = group.resolve(Layout.data("handout.csv"));
        Path slice = group.resolve("slice/2");
        if (!Files.isRegularFile(handout) || !Files.isDirectory(slice)) {
            return -1;
        }
        Map<String, String[]> objects = byId(slice.resolve("objects.csv"));
        Map<String, String[]> tcols = byId(slice.resolve("target_columns.csv"));
        Map<String, String[]> scols = byId(slice.resolve("source_columns.csv"));
        Map<String, Map<String, String[]>> natives = new HashMap<>();
        List<String> mappings = new ArrayList<>();
        for (String[] g : body(group.resolve(Layout.data("group.csv")))) {
            mappings.add(g[0]);
        }
        Map<String, String[]> confirmations = byId(group.resolve(Layout.data("handout-confirmations.csv")));
        Map<Integer, String> corrections = Questions.answers(group.resolve(group.answers("handout-confirmations")));
        // Findings (D125) by line, with their verdict once step 3 has one: "F1 (keep: <words>)".
        Map<String, String> verdictOf = new HashMap<>();
        for (String[] v : body(group.resolve(Layout.data("finding-verdicts.csv")))) {
            verdictOf.put(v[0], v[1] + ": " + v[3]);
        }
        Map<String, List<String>> findingsOf = new HashMap<>();
        for (String[] f : body(group.resolve(Layout.data("findings.csv")))) {
            for (String l : f[2].split("\\s*\\|\\s*")) {
                findingsOf.computeIfAbsent(l, k -> new ArrayList<>()).add(f[0] + " (" + f[1] + "; "
                        + verdictOf.getOrDefault(f[0], "no verdict yet") + ")");
            }
        }
        // SQL override items by the port they fill (D118), and each target column's lineage hops.
        Map<String, List<String[]>> itemsByPort = new HashMap<>();
        for (String[] item : body(slice.resolve("sql_select_items.csv"))) {
            itemsByPort.computeIfAbsent(item[4], k -> new ArrayList<>()).add(item);
        }
        // Informatica: which source qualifier port each source field feeds, per mapping (the connectors out of it).
        Map<String, List<String>> fedPorts = new HashMap<>();
        Path connectorsFile = slice.resolve("connectors.csv");
        if (Files.isRegularFile(connectorsFile)) {
            List<String[]> all = CsvReader.read(connectorsFile);
            List<String> h = List.of(all.get(0));
            int parent = h.indexOf("parent_id");
            int fi = h.indexOf("frominstance");
            int ff = h.indexOf("fromfield");
            int ti = h.indexOf("toinstance");
            int tf = h.indexOf("tofield");
            for (String[] c : all.subList(1, all.size())) {
                String m = c[parent];
                String mq = m.substring(m.indexOf("::", m.indexOf("::") + 2) + 2);
                String estate = m.substring(0, m.indexOf("::"));
                fedPorts.computeIfAbsent(mq + "|" + c[fi] + "." + c[ff], k -> new ArrayList<>())
                        .add(estate + "::port::" + mq + "." + c[ti] + "." + c[tf]);
            }
        }
        // Where the extractor stopped following lineage, and why (lineage_stops, lineage_break): not a start.
        Map<String, String> stops = new HashMap<>();
        for (String[] e : body(slice.resolve("errors.csv"))) {
            if (e[0].equals("lineage_stops") || e[0].equals("lineage_break")) {
                String why = e[4].contains(":") ? e[4].substring(0, e[4].indexOf(':')) : e[4];
                stops.putIfAbsent(e[3], "(lineage stops here: " + why + ")");
            }
        }
        STOPS.set(stops);
        // The mapplets each mapping uses, directly or through other mapplets: their ports are the mapping's logic too.
        Map<String, List<String>> mappletsOf = new HashMap<>();
        for (String[] d : body(slice.resolve("dependencies.csv"))) {
            if (d[3].contains("uses_mapplet")) {
                mappletsOf.computeIfAbsent(d[1], k -> new ArrayList<>()).add(d[2]);
            }
        }
        MAPPLETS.set(mappletsOf);
        Map<String, List<String>> hopObjects = new HashMap<>();
        // Each hop's objects by the hop's Row identifier: an ODI line cites hops, whose objects name the mapping.
        Map<String, String> hopText = new HashMap<>();
        // Per target column: each object to the hops feeding it ({from, expression of from}).
        Map<String, Map<String, List<String[]>>> upstream = new HashMap<>();
        List<String[]> lineage = CsvReader.read(slice.resolve("column_lineage.csv"));
        if (!lineage.isEmpty()) {
            List<String> h = List.of(lineage.get(0));
            int tc = h.indexOf("target_column_id");
            int from = h.indexOf("from_object_id");
            int to = h.indexOf("to_object_id");
            int expr = h.indexOf("expression");
            int hopNo = h.indexOf("hop");
            int nat = h.indexOf("native_id");
            for (String[] r : lineage.subList(1, lineage.size())) {
                List<String> objs = hopObjects.computeIfAbsent(r[tc], k -> new ArrayList<>());
                objs.add(r[from]);
                objs.add(r[to]);
                hopText.put(r[0], r[from] + " " + r[to] + " " + (nat < 0 ? "" : r[nat]));
                upstream.computeIfAbsent(r[tc], k -> new HashMap<>()).computeIfAbsent(r[to], k -> new ArrayList<>())
                        .add(new String[] {r[from], r[expr], r[0], nat < 0 ? "" : r[nat], hopNo < 0 ? "" : r[hopNo]});
            }
        }

        List<String[]> rows = new ArrayList<>();
        for (String[] line : body(handout)) {
            String lineId = line[0];
            String[] tcol = tcols.get(line[1]);
            String targetTable = tcol == null ? "" : name(objects, tcol[2]);
            String targetColumn = tcol == null ? line[1] : tcol[3];
            String targetType = tcol == null ? "" : type(slice, objects, natives, tcol[1], tcol[4]);
            String mapping = mappingOf(line[4], mappings, objects, hopText);
            String kind = line.length > 5 ? line[5] : "";
            String through = line.length > 6 ? line[6] : "";
            String[] conf = confirmations.get(lineId);
            String confirmation = conf == null ? "" : conf[1];
            String ownerNote = conf == null ? "" : correction(conf.length > 2 ? conf[2] : "", corrections);
            String description = line.length > 7 ? line[7] : "";
            String nulls = line.length > 9 ? line[9] : "";
            String nullable = tcol == null ? "" : nullable(nativeValue(tcol[1], objects, slice, natives, "nullable", "col_mandatory"));
            String dependsOn = line.length > 8 ? line[8] : "";
            String sql = sqlOverride(line[1], line[4], line[2], mapping, mappings, objects, scols, hopObjects, fedPorts, itemsByPort);
            List<String> sources = line[2].isEmpty() ? List.of("") : List.of(line[2].split("\\|"));
            List<List<String[]>> paths = paths(tcol == null ? "" : tcol[1], upstream.getOrDefault(line[1], Map.of()),
                    qualifiedOf(mapping, mappings, objects));
            Set<String> ownSources = new LinkedHashSet<>();
            for (String src : sources) {
                String[] sc = src.isEmpty() ? null : scols.get(src);
                if (sc != null) {
                    ownSources.add(name(objects, sc[2]) + "." + sc[3]);
                }
            }
            String alsoDependsOn = columnsOf(dependsOn, ownSources);
            for (String s : sources) {
                String[] scol = s.isEmpty() ? null : scols.get(s);
                String lineagePath = renderJson(paths, scol == null ? "" : scol[1], objects, slice, natives);
                rows.add(new String[] {lineId, mapping, targetTable, targetColumn, targetType, kind,
                    scol == null ? "" : name(objects, scol[2]), scol == null ? s : scol[3],
                    scol == null ? "" : type(slice, objects, natives, scol[1], scol[4]), through, line[3], description, nulls, nullable, alsoDependsOn, sql, confirmation, ownerNote,
                    String.join(" | ", findingsOf.getOrDefault(lineId, List.of())), lineagePath});
            }
        }
        CsvWriter.write(group.resolve(FILE), COLUMNS, rows);
        return rows.size();
    }

    /**
     * The SQL override items on the line's path: the items filling a port its lineage passes through in its own
     * mapping, and any item the line cites; "<transformation> item <n>: <text>", joined by " | ".
     */
    private static String sqlOverride(String tcol, String citations, String sourceIds, String mappingName, List<String> mappings,
            Map<String, String[]> objects, Map<String, String[]> scols, Map<String, List<String>> hopObjects,
            Map<String, List<String>> fedPorts, Map<String, List<String[]>> itemsByPort) {
        Set<String> out = new LinkedHashSet<>();
        String qualified = "";
        for (String m : mappings) {
            if (name(objects, m).equals(mappingName)) {
                qualified = m.substring(m.indexOf("::", m.indexOf("::") + 2) + 2);
            }
        }
        // A source column of the line, through the connector into its source qualifier (lineage may stop before it).
        for (String s : sourceIds.isEmpty() ? new String[0] : sourceIds.split("\\|")) {
            String[] scol = scols.get(s);
            if (scol == null || qualified.isEmpty()) {
                continue;
            }
            String source = name(objects, scol[2]);
            for (String port : fedPorts.getOrDefault(qualified + "|" + source + "." + scol[3], List.of())) {
                for (String[] item : itemsByPort.getOrDefault(port, List.of())) {
                    out.add(label(item, objects));
                }
            }
        }
        for (String obj : hopObjects.getOrDefault(tcol, List.of())) {
            if (!qualified.isEmpty() && obj.contains("::" + qualified + ".")) {
                for (String[] item : itemsByPort.getOrDefault(obj, List.of())) {
                    out.add(label(item, objects));
                }
            }
        }
        for (List<String[]> items : itemsByPort.values()) {
            for (String[] item : items) {
                if (citations.contains("[kb:" + item[0] + "]")) {
                    out.add(label(item, objects));
                }
            }
        }
        return String.join(" | ", out);
    }

    /** The tables and columns a depends_on names, as TABLE.COLUMN, without the line's own source columns. */
    static String columnsOf(String dependsOn, Set<String> ownSources) {
        Set<String> out = new LinkedHashSet<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b([A-Za-z_][A-Za-z0-9_$#]*)\\.([A-Za-z_][A-Za-z0-9_$#]*)\\b")
                .matcher(dependsOn);
        while (m.find()) {
            String c = m.group(1) + "." + m.group(2);
            if (!ownSources.contains(c)) {
                out.add(c);
            }
        }
        return String.join("; ", out);
    }

    private static String qualifiedOf(String mappingName, List<String> mappings, Map<String, String[]> objects) {
        for (String m : mappings) {
            if (name(objects, m).equals(mappingName)) {
                return m.substring(m.indexOf("::", m.indexOf("::") + 2) + 2);
            }
        }
        return "";
    }

    /**
     * Every path of a target column's lineage within one mapping, from the target back to where the value starts:
     * each element {object id, expression of that object}. The first hop must be in the mapping; past it the path may
     * enter a reusable transformation or mapping.
     */
    private static List<List<String[]>> paths(String targetObject, Map<String, List<String[]>> up, String mappingQualified) {
        List<List<String[]>> out = new ArrayList<>();
        List<String[]> start = new ArrayList<>();
        start.add(new String[] {targetObject, "", "", "", ""});
        String estate = targetObject.contains("::") ? targetObject.substring(0, targetObject.indexOf("::")) : "";
        List<String> scope = scopeOf(mappingQualified, estate);
        for (String[] hop : up.getOrDefault(targetObject, List.of())) {
            boolean inScope = scope.isEmpty();
            for (String q : scope) {
                inScope |= hop[0].contains("::" + q + ".");
            }
            if (inScope) {
                List<String[]> p = new ArrayList<>(start);
                walk(hop, up, p, out, 0);
            }
        }
        return out;
    }

    private static final ThreadLocal<Map<String, String>> STOPS = ThreadLocal.withInitial(HashMap::new);
    private static final ThreadLocal<Map<String, List<String>>> MAPPLETS = ThreadLocal.withInitial(HashMap::new);

    /** The qualified names whose rows count as the mapping's: the mapping and every mapplet it uses. */
    private static List<String> scopeOf(String mappingQualified, String estate) {
        List<String> out = new ArrayList<>();
        if (mappingQualified.isEmpty()) {
            return out;
        }
        out.add(mappingQualified);
        java.util.Deque<String> work = new java.util.ArrayDeque<>();
        work.add(estate + "::mapping::" + mappingQualified);
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (!work.isEmpty()) {
            for (String m : MAPPLETS.get().getOrDefault(work.poll(), List.of())) {
                if (seen.add(m)) {
                    out.add(m.substring(m.indexOf("::", m.indexOf("::") + 2) + 2));
                    work.add(m);
                }
            }
        }
        return out;
    }

    private static void walk(String[] hop, Map<String, List<String[]>> up, List<String[]> path, List<List<String[]>> out, int depth) {
        if (hop[0].isEmpty()) {
            String[] last = path.get(path.size() - 1);
            String stop = STOPS.get().get(last[0]);
            last[1] = stop != null ? (last[1].isEmpty() ? stop : last[1] + " " + stop) : last[1].isEmpty() ? "(starts here)" : last[1];
            out.add(path);
            return;
        }
        path.add(new String[] {hop[0], hop[1], hop[2], hop[3], hop[4]});
        List<String[]> next = up.getOrDefault(hop[0], List.of());
        if (next.isEmpty() || depth > 60) {
            out.add(path);
            return;
        }
        for (String[] n : next) {
            List<String[]> copy = new ArrayList<>();
            for (String[] e : path) {
                copy.add(e.clone());
            }
            walk(n, up, copy, out, depth + 1);
        }
    }

    /**
     * The lineage as code (D122): a JSON array, one object per path ending at the row's source field (every path when
     * none ends there), each {"end": ..., "hops": [...]} with the hops from the source to the target. A hop holds the
     * hop's Row identifier, number and connector, the object's identifier, kind and name, the transformation it is in
     * with its type, the expression applied there, and every non-empty field of the object's native row.
     */
    private static String renderJson(List<List<String[]>> paths, String sourceField, Map<String, String[]> objects, Path slice,
            Map<String, Map<String, String[]>> natives) throws IOException {
        List<List<String[]>> chosen = new ArrayList<>();
        for (List<String[]> p : paths) {
            if (!sourceField.isEmpty() && p.get(p.size() - 1)[0].equals(sourceField)) {
                chosen.add(p);
            }
        }
        if (chosen.isEmpty()) {
            chosen = paths;
        }
        StringBuilder out = new StringBuilder("[");
        for (int pi = 0; pi < chosen.size(); pi++) {
            List<String[]> p = chosen.get(pi);
            String[] first = p.get(p.size() - 1);
            String end = first[1].startsWith("(lineage stops here") || first[1].contains(" (lineage stops here")
                    ? first[1].substring(first[1].indexOf("(lineage stops here") + 1, first[1].length() - 1)
                    : first[1].equals("(starts here)") ? "starts here" : "source";
            out.append(pi == 0 ? "" : ",").append("{\"end\":").append(json(end)).append(",\"hops\":[");
            for (int i = p.size() - 1; i >= 0; i--) {
                String[] e = p.get(i);
                String id = e[0];
                String[] o = objects.get(id);
                String[] parent = o == null ? null : objects.get(o[4]);
                if (parent != null && parent[1].equals("odi_connector_point") && objects.containsKey(parent[4])) {
                    parent = objects.get(parent[4]);
                }
                String expression = e[1].replaceAll("\\s*\\((starts here|lineage stops here[^)]*)\\)$", "").replaceAll("^\\((starts here|lineage stops here[^)]*)\\)$", "");
                out.append(i == p.size() - 1 ? "" : ",").append("{");
                field(out, "hop_id", e[2], true);
                field(out, "hop", e[4], false);
                field(out, "via", e[3], false);
                field(out, "object_id", id, false);
                field(out, "kind", o == null ? "" : o[1], false);
                field(out, "name", o == null ? "" : o[3], false);
                field(out, "in", parent == null ? "" : parent[3], false);
                field(out, "in_id", parent == null ? "" : parent[0], false);
                field(out, "in_type", parent == null ? "" : nativeValue(parent[0], objects, slice, natives, "type", "type_name"), false);
                field(out, "expression", expression, false);
                out.append(",\"native\":{");
                boolean firstField = true;
                if (o != null) {
                    Map<String, String[]> rows = nativeRows(o[2], slice, natives);
                    String[] header = rows.get(HEADER);
                    String[] row = rows.get(id);
                    if (row != null) {
                        for (int c = 0; c < header.length && c < row.length; c++) {
                            if (!row[c].isEmpty() && !header[c].equals("row_id") && !header[c].equals("parent_id")) {
                                field(out, header[c], row[c], firstField);
                                firstField = false;
                            }
                        }
                    }
                }
                out.append("}}");
            }
            out.append("]}");
        }
        return out.append("]").toString();
    }

    private static Map<String, String[]> nativeRows(String table, Path slice, Map<String, Map<String, String[]>> natives)
            throws IOException {
        Map<String, String[]> rows = natives.get(table);
        if (rows == null) {
            rows = byId(slice.resolve(table + ".csv"));
            Path f = slice.resolve(table + ".csv");
            List<String[]> all = Files.isRegularFile(f) ? CsvReader.read(f) : List.of();
            rows.put(HEADER, all.isEmpty() ? new String[0] : all.get(0));
            natives.put(table, rows);
        }
        return rows;
    }

    private static String nativeValue(String id, Map<String, String[]> objects, Path slice, Map<String, Map<String, String[]>> natives,
            String... columns) throws IOException {
        String[] o = objects.get(id);
        if (o == null) {
            return "";
        }
        Map<String, String[]> rows = nativeRows(o[2], slice, natives);
        List<String> header = List.of(rows.get(HEADER));
        String[] row = rows.get(id);
        return row == null ? "" : value(header, row, columns);
    }

    private static void field(StringBuilder out, String key, String value, boolean first) {
        out.append(first ? "" : ",").append(json(key)).append(":").append(json(value));
    }

    static String json(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        b.append(String.format("\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
            }
        }
        return b.append('"').toString();
    }

    private static String label(String[] item, Map<String, String[]> objects) {
        String port = item[4];
        String transformation = port.isEmpty() ? "" : port.substring(0, port.lastIndexOf('.'));
        String t = transformation.substring(transformation.lastIndexOf('.') + 1);
        return t + " item " + item[2] + ": " + item[3];
    }

    /** The group mapping whose rows the line cites (a line is written by one mapping); empty when none is cited. */
    private static String mappingOf(String citations, List<String> mappings, Map<String, String[]> objects,
            Map<String, String> hopText) {
        StringBuilder cited = new StringBuilder(citations);
        java.util.regex.Matcher kb = java.util.regex.Pattern.compile("\\[kb:([^\\]]+)\\]").matcher(citations);
        while (kb.find()) {
            String hop = hopText.get(kb.group(1));
            if (hop != null) {
                cited.append(' ').append(hop).append(' '); // the objects of a cited hop (ODI cites hops, not ports)
            }
        }
        String all = cited.toString();
        Set<String> found = new LinkedHashSet<>();
        for (String m : mappings) {
            int cut = m.indexOf("::", m.indexOf("::") + 2);
            String qualified = cut < 0 ? m : m.substring(cut + 2);
            if (all.contains("::" + qualified + ".") || all.contains(m + "]")) {
                found.add(name(objects, m));
            }
        }
        return String.join("; ", found);
    }

    /** Informatica writes NULL or NOTNULL; ODI's col_mandatory is 1 (mandatory) or 0: the sheet says it the Informatica way. */
    static String nullable(String value) {
        return value.equals("1") ? "NOTNULL" : value.equals("0") ? "NULL" : value;
    }

    /** What the owner (or the person they named) said about a line: the answers its confirmation cites. */
    private static String correction(String citations, Map<Integer, String> answers) {
        List<String> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[answer:handout-confirmations#Q(\\d+)\\]").matcher(citations);
        while (m.find()) {
            String a = answers.get(Integer.parseInt(m.group(1)));
            if (a != null && !a.isEmpty()) {
                out.add(a.trim().replace('\n', ' '));
            }
        }
        return String.join(" ", out);
    }

    /** The data type with its precision and scale, from the column's native row when the slice holds one. */
    private static String type(Path slice, Map<String, String[]> objects, Map<String, Map<String, String[]>> natives,
            String nativeId, String dataType) throws IOException {
        String[] o = objects.get(nativeId);
        if (o == null) {
            return dataType;
        }
        String table = o[2];
        Map<String, String[]> rows = natives.get(table);
        if (rows == null) {
            rows = byId(slice.resolve(table + ".csv"));
            Path f = slice.resolve(table + ".csv");
            List<String[]> all = Files.isRegularFile(f) ? CsvReader.read(f) : List.of();
            rows.put(HEADER, all.isEmpty() ? new String[0] : all.get(0));
            natives.put(table, rows);
        }
        List<String> header = List.of(rows.get(HEADER));
        String[] r = rows.get(nativeId);
        if (r == null) {
            return dataType;
        }
        String precision = value(header, r, "precision", "longc");
        String scale = value(header, r, "scale", "scalec");
        String lower = dataType.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("(p,s)")) {
            return dataType.substring(0, lower.indexOf("(p,s)")) + "(" + precision + "," + (scale.isEmpty() ? "0" : scale) + ")";
        }
        if (precision.isEmpty() || lower.startsWith("date") || lower.startsWith("timestamp")) {
            return dataType;
        }
        return dataType + "(" + precision + (scale.isEmpty() || scale.equals("0") ? "" : "," + scale) + ")";
    }

    private static String value(List<String> header, String[] r, String... names) {
        for (String n : names) {
            int i = header.indexOf(n);
            if (i >= 0 && i < r.length && !r[i].isEmpty()) {
                return r[i];
            }
        }
        return "";
    }

    private static String name(Map<String, String[]> objects, String id) {
        String[] o = objects.get(id);
        return o == null ? id : o[3];
    }

    private static Map<String, String[]> byId(Path file) throws IOException {
        Map<String, String[]> out = new HashMap<>();
        for (String[] r : body(file)) {
            out.putIfAbsent(r[0], r);
        }
        return out;
    }

    private static List<String[]> body(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<String[]> all = CsvReader.read(file);
        return all.size() <= 1 ? List.of() : all.subList(1, all.size());
    }
}
