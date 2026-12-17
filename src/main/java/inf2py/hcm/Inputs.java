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

/** What {@code hcm-request} reads: the R12 list of a tool's group, named through the step-4 slice. */
final class Inputs {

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
    }

    /** The columns of the request file given to the HCM project. */
    static final List<String> REQUEST = List.of("source_column_id", "source_id", "r12_table", "r12_column", "data_type", "mappings");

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
        for (String[] r : body(list)) {
            String id = r[0];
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
