package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Checks a written folder against its own schema files (AD-10). Used by the writer, extractor and slice tests. */
public final class SchemaCheck {

    private SchemaCheck() {
    }

    public static void check(Path folder) throws Exception {
        Set<String> tables = new HashSet<>();
        for (String[] row : rows(folder, "schema_tables")) {
            tables.add(row[0]);
            Check.that(!row[2].trim().isEmpty() && !row[3].trim().isEmpty(), row[0] + " has a description and row meaning");
        }
        Map<String, Set<String>> columns = new HashMap<>();
        for (String[] row : rows(folder, "schema")) {
            columns.computeIfAbsent(row[0], k -> new HashSet<>()).add(row[1]);
            Check.that(!row[3].trim().isEmpty(), row[0] + "." + row[1] + " has a meaning");
        }
        List<Path> csvs;
        try (Stream<Path> list = Files.list(folder)) {
            csvs = list.filter(p -> p.toString().endsWith(".csv")).collect(Collectors.toList());
        }
        for (Path csv : csvs) {
            String table = csv.getFileName().toString().replaceAll("\\.csv$", "");
            Check.that(tables.contains(table), table + ".csv is described in schema_tables");
            String[] header = CsvReader.read(csv).get(0);
            Check.equal(header.length, columns.getOrDefault(table, Set.of()).size(), table + ": schema has one row per column");
            for (String column : header) {
                Check.that(columns.get(table).contains(column), table + "." + column + " is in schema");
            }
        }
        for (String[] row : rows(folder, "schema")) {
            if (!row[5].isEmpty()) {
                Check.that(columns.containsKey(row[5]) && columns.get(row[5]).contains(row[6]),
                        row[0] + "." + row[1] + " refers to " + row[5] + "." + row[6] + ", which exists");
            }
        }
        for (String table : tables) {
            Check.that(Files.exists(folder.resolve(table + ".csv")), "schema_tables lists " + table + ", which is written");
        }
    }

    private static List<String[]> rows(Path folder, String table) throws Exception {
        List<String[]> all = CsvReader.read(folder.resolve(table + ".csv"));
        return all.subList(1, all.size());
    }
}
