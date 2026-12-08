package inf2py.in.kb;

import inf2py.core.ColumnDef;
import inf2py.core.TableDef;
import inf2py.core.UsageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A Knowledge Base or slice folder read through its own schema files (AD-10): the table definitions are rebuilt
 * from {@code schema_tables.csv} and {@code schema.csv}, so any jar can read any folder these jars wrote without
 * knowing the tool. Rows are read on first use and kept.
 */
public final class KbFolder {

    public final Path folder;
    public final String estate;
    private final Map<String, TableDef> defs = new LinkedHashMap<>();
    private final Map<String, List<String[]>> rows = new HashMap<>();
    private final List<String[]> manifest;

    private KbFolder(Path folder, String estate, List<String[]> manifest) {
        this.folder = folder;
        this.estate = estate;
        this.manifest = manifest;
    }

    /** Opens a folder holding {@code manifest.csv}, {@code schema_tables.csv} and {@code schema.csv}. */
    public static KbFolder open(Path folder) throws UsageException, IOException {
        for (String name : List.of("manifest.csv", "schema_tables.csv", "schema.csv")) {
            if (!Files.isRegularFile(folder.resolve(name))) {
                throw new UsageException(folder + " is not a Knowledge Base or slice folder (no " + name + ")");
            }
        }
        List<String[]> manifest = body(CsvReader.read(folder.resolve("manifest.csv")));
        String estate = "";
        for (String[] row : manifest) {
            if (row.length == 3 && row[0].equals("estate")) {
                estate = row[2];
            }
        }
        KbFolder kb = new KbFolder(folder, estate, manifest);
        Map<String, List<ColumnDef>> columns = new LinkedHashMap<>();
        for (String[] c : body(CsvReader.read(folder.resolve("schema.csv")))) {
            ColumnDef def = c[4].equals("true") ? ColumnDef.key(c[1], c[3]) : ColumnDef.of(c[1], c[3]);
            if (!c[5].isEmpty()) {
                def = def.references(c[5], c[6]);
            }
            if (!c[7].isEmpty()) {
                def = def.note(c[7]);
            }
            columns.computeIfAbsent(c[0], k -> new ArrayList<>()).add(def);
        }
        for (String[] t : body(CsvReader.read(folder.resolve("schema_tables.csv")))) {
            List<String> kinds = t[5].isEmpty() ? List.of() : Arrays.asList(t[5].split("\\|"));
            kb.defs.put(t[0], new TableDef(t[0], t[1], t[2], t[3], kinds,
                    columns.getOrDefault(t[0], Collections.emptyList())));
        }
        return kb;
    }

    /** The table definitions, in the order of {@code schema_tables.csv}. */
    public Map<String, TableDef> defs() {
        return Collections.unmodifiableMap(defs);
    }

    public boolean has(String table) {
        return defs.containsKey(table) && Files.isRegularFile(folder.resolve(table + ".csv"));
    }

    public TableDef def(String table) {
        TableDef def = defs.get(table);
        if (def == null) {
            throw new IllegalArgumentException("no table " + table + " in " + folder);
        }
        return def;
    }

    /** The rows of a table without its header; empty when the table's file is missing. */
    public List<String[]> rows(String table) throws IOException {
        List<String[]> cached = rows.get(table);
        if (cached != null) {
            return cached;
        }
        Path file = folder.resolve(table + ".csv");
        List<String[]> body = Files.isRegularFile(file) ? body(CsvReader.read(file)) : Collections.emptyList();
        rows.put(table, body);
        return body;
    }

    /** The manifest rows, header left out. */
    public List<String[]> manifest() {
        return manifest;
    }

    /** The value of the first manifest row with this entry and name, or empty. */
    public String manifestValue(String entry, String name) {
        for (String[] row : manifest) {
            if (row.length == 3 && row[0].equals(entry) && row[1].equals(name)) {
                return row[2];
            }
        }
        return "";
    }

    /** True for a slice (its manifest has a {@code slice} entry), false for a whole Knowledge Base. */
    public boolean isSlice() {
        for (String[] row : manifest) {
            if (row.length == 3 && row[0].equals("slice")) {
                return true;
            }
        }
        return false;
    }

    private static List<String[]> body(List<String[]> all) {
        return all.isEmpty() ? all : all.subList(1, all.size());
    }
}
