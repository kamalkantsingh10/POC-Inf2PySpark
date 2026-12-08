package inf2py.hcm;

import inf2py.core.Layout;
import inf2py.core.UsageException;
import inf2py.in.kb.CsvReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What the two HCM commands read (D135): the request a tool's team hands over, and the names of the Fusion column
 * list's columns. Step 4 itself is worked by Mary from a checklist; no command matches, ranks or merges.
 */
final class Inputs {

    static final List<String> FUSION_COLUMNS = List.of("table", "column", "data_type", "length", "not_null", "comments",
            "flexfield", "release", "page");

    private Inputs() {
    }

    /** One R12 column of a group: from the R12 list, named through the step-4 slice. */
    static final class R12Column {
        final String id;
        final String table;
        final String column;
        final String kbType;
        /** The source (or ODI datastore) the column belongs to: what a join path cites for the whole table. */
        String sourceId = "";
        final Set<String> mappings = new LinkedHashSet<>();

        R12Column(String id, String table, String column, String kbType) {
            this.id = id;
            this.table = table;
            this.column = column;
            this.kbType = kbType;
        }

        String name() {
            return HcmFiles.key(table) + "." + HcmFiles.key(column);
        }
    }

    /** The columns of the request file a tool's team hands to the HCM team. */
    static final List<String> REQUEST = List.of("source_column_id", "source_id", "r12_table", "r12_column", "data_type", "mappings");

    /** The group's R12 columns as the tool's team handed them over ({@code inputs/r12-columns.csv}). */
    static List<R12Column> request(Path file, List<String> problems) throws IOException, UsageException {
        if (!Files.isRegularFile(file)) {
            throw new UsageException(file + " does not exist: the tool's team writes handover/r12-columns.csv with hcm-request,"
                    + " and a person copies it here");
        }
        List<R12Column> out = new ArrayList<>();
        for (Map<String, String> r : HcmFiles.read(file, REQUEST, true, problems)) {
            R12Column c = new R12Column(r.get("source_column_id"), r.get("r12_table"), r.get("r12_column"), r.get("data_type"));
            c.sourceId = r.get("source_id");
            for (String m : r.get("mappings").split("\\|")) {
                if (!m.isEmpty()) {
                    c.mappings.add(m);
                }
            }
            out.add(c);
        }
        return out;
    }

    /**
     * The R12 columns of a tool's group, in R12-list order: each listed {@code scol} with its table (the source's
     * name), column, and the mappings that read it, from {@code slice/4}. Problems: no R12 list, no slice, a listed
     * column not in it.
     */
    static List<R12Column> group(Path groupFolder, List<String> problems) throws IOException, UsageException {
        Path list = groupFolder.resolve(Layout.data("r12-list.csv"));
        Path slice = groupFolder.resolve("slice/4");
        if (!Files.isRegularFile(list)) {
            throw new UsageException(list + " does not exist; step 2 writes it");
        }
        if (!Files.isRegularFile(slice.resolve("source_columns.csv"))) {
            throw new UsageException(slice + " does not exist; cut it with slice --step 4 --r12-list r12-list.csv");
        }
        Map<String, String> objectName = new HashMap<>();
        Map<String, String> objectParent = new HashMap<>();
        Map<String, String> objectKind = new HashMap<>();
        for (String[] o : body(slice.resolve("objects.csv"))) {
            objectKind.put(o[0], o[1]);
            objectName.put(o[0], o[3]);
            objectParent.put(o[0], o[4]);
        }
        Map<String, String[]> scols = new HashMap<>();
        for (String[] s : body(slice.resolve("source_columns.csv"))) {
            scols.put(s[0], s);
        }
        Map<String, List<String>> hopsFrom = new HashMap<>();
        for (String[] h : body(slice.resolve("column_lineage.csv"))) {
            hopsFrom.computeIfAbsent(h[3], k -> new ArrayList<>()).add(h[4]);
        }
        List<R12Column> out = new ArrayList<>();
        List<Map<String, String>> rows = HcmFiles.read(list, List.of("source_column_id", "already_mapped"), true, problems);
        for (Map<String, String> r : rows) {
            String id = r.get("source_column_id");
            String[] s = scols.get(id);
            if (s == null) {
                problems.add("r12-list.csv: " + id + " is not in slice/4; cut the slice again");
                continue;
            }
            R12Column c = new R12Column(id, objectName.getOrDefault(s[2], ""), s[3], s[4]);
            c.sourceId = s[2];
            for (String to : hopsFrom.getOrDefault(s[1], List.of())) {
                String m = to;
                while (!m.isEmpty() && !objectKind.getOrDefault(m, "").equals("mapping")
                        && !objectKind.getOrDefault(m, "").equals("odi_mapping")) {
                    m = objectParent.getOrDefault(m, "");
                }
                if (!m.isEmpty()) {
                    c.mappings.add(m);
                }
            }
            out.add(c);
        }
        return out;
    }

    static List<String[]> body(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<String[]> all = CsvReader.read(file);
        return all.isEmpty() ? all : all.subList(1, all.size());
    }
}
