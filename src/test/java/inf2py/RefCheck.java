package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Checks every value of every declared reference in a written folder resolves (AD-10). Returns problems found. */
public final class RefCheck {

    private RefCheck() {
    }

    public static List<String> problems(Path folder) throws Exception {
        Map<String, Set<String>> values = new HashMap<>();
        List<String[]> schema = CsvReader.read(folder.resolve("schema.csv"));
        List<String> out = new java.util.ArrayList<>();
        for (String[] col : schema.subList(1, schema.size())) {
            if (col[5].isEmpty()) {
                continue;
            }
            Set<String> targets = values.computeIfAbsent(col[5] + "." + col[6], k -> {
                try {
                    return column(folder, col[5], col[6]);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
            for (String value : column(folder, col[0], col[1])) {
                if (!value.isEmpty() && !targets.contains(value)) {
                    out.add(col[0] + "." + col[1] + " = " + value + " is not in " + col[5] + "." + col[6]);
                }
            }
        }
        return out;
    }

    static Set<String> column(Path folder, String table, String column) throws Exception {
        Set<String> out = new HashSet<>();
        Path file = folder.resolve(table + ".csv");
        if (!Files.exists(file)) {
            return out;
        }
        List<String[]> rows = CsvReader.read(file);
        int c = java.util.Arrays.asList(rows.get(0)).indexOf(column);
        for (String[] row : rows.subList(1, rows.size())) {
            out.add(row[c]);
        }
        return out;
    }
}
