package inf2py.out;

import inf2py.core.ColumnDef;
import inf2py.core.Kb;
import inf2py.core.RunTables;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.core.Text;
import inf2py.core.Version;
import inf2py.in.kb.CsvReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes a Knowledge Base or slice folder (AD-9, AD-10, AD-21): every table through {@link CsvWriter}, sorted
 * by Row identifier; {@code schema_tables.csv} and {@code schema.csv} from the same definitions; and
 * {@code manifest.csv}.
 *
 * <p>Folder rule: a missing or empty folder is used as it is. A non-empty folder must hold a
 * {@code manifest.csv} written by these jars; then only the top-level CSV files that manifest lists are removed
 * before writing, and everything else is left alone. Otherwise {@link NotOurFolderException} is thrown and
 * nothing is touched.
 */
public final class KbWriter {

    public static final String MANIFEST_FILE = "manifest.csv";

    private KbWriter() {
    }

    /** Checks the folder rule without changing anything. */
    public static void checkFolder(Path folder) throws IOException, NotOurFolderException {
        if (!Files.exists(folder)) {
            return;
        }
        if (!Files.isDirectory(folder)) {
            throw new NotOurFolderException(folder + " is a file, not a folder");
        }
        if (isEmpty(folder)) {
            return;
        }
        Path manifest = folder.resolve(MANIFEST_FILE);
        if (!Files.isRegularFile(manifest) || !writtenByUs(manifest)) {
            throw new NotOurFolderException(folder + " is not empty and has no manifest.csv written by the inf2py jars;"
                    + " nothing was changed. Choose an empty or new folder.");
        }
    }

    public static void write(Path folder, Kb kb, String jarName, String timestamp) throws IOException,
            NotOurFolderException {
        checkFolder(folder);
        checkReferences(kb);
        reportDuplicates(kb);
        Files.createDirectories(folder);
        removeOwnFiles(folder);

        List<TableDef> defs = new ArrayList<>();
        for (Table table : kb.tables()) {
            TableDef def = table.def;
            CsvWriter.writeSorted(folder.resolve(def.name + ".csv"), def.header(), table.rows(),
                    def.index(def.keyColumn()));
            defs.add(def);
        }
        defs.add(RunTables.SCHEMA_TABLES);
        defs.add(RunTables.SCHEMA);
        defs.add(RunTables.MANIFEST);
        writeSchema(folder, defs);

        List<String[]> manifest = new ArrayList<>();
        manifest.add(new String[] {"jar", "", jarName});
        manifest.add(new String[] {"version", "", Version.VALUE});
        manifest.add(new String[] {"timestamp", "", timestamp});
        manifest.add(new String[] {"estate", "", kb.estate});
        List<String[]> extra = new ArrayList<>(kb.manifestEntries());
        extra.sort(Text.ROW_ORDER);
        manifest.addAll(extra);
        List<String[]> tableRows = new ArrayList<>();
        for (Table table : kb.tables()) {
            tableRows.add(new String[] {"table", table.def.name, Integer.toString(table.size())});
        }
        tableRows.add(new String[] {"table", RunTables.SCHEMA_TABLES.name, Integer.toString(defs.size())});
        tableRows.add(new String[] {"table", RunTables.SCHEMA.name, Integer.toString(columnCount(defs))});
        tableRows.sort(Text.ROW_ORDER);
        manifest.addAll(tableRows);
        CsvWriter.write(folder.resolve(MANIFEST_FILE), RunTables.MANIFEST.header(), manifest);
    }

    private static int columnCount(List<TableDef> defs) {
        int n = 0;
        for (TableDef def : defs) {
            n += def.columns.size();
        }
        return n;
    }

    private static void writeSchema(Path folder, List<TableDef> defs) throws IOException {
        List<TableDef> sorted = new ArrayList<>(defs);
        sorted.sort((a, b) -> Text.compare(a.name, b.name));
        List<String[]> tables = new ArrayList<>();
        List<String[]> columns = new ArrayList<>();
        for (TableDef def : sorted) {
            tables.add(new String[] {def.name, def.layer, def.description, def.rowMeaning, def.keyColumn(),
                    String.join("|", def.kinds)});
            int position = 1;
            for (ColumnDef column : def.columns) {
                columns.add(new String[] {def.name, column.name, Integer.toString(position++), column.meaning,
                        column.isKey ? "true" : "false", column.refTable, column.refColumn, column.note});
            }
        }
        // Tables in name order, columns in header order: the order a reader expects (no Row identifier here).
        CsvWriter.write(folder.resolve(RunTables.SCHEMA_TABLES.name + ".csv"), RunTables.SCHEMA_TABLES.header(), tables);
        CsvWriter.write(folder.resolve(RunTables.SCHEMA.name + ".csv"), RunTables.SCHEMA.header(), columns);
    }

    /**
     * Two rows of one table with one Row identifier are both written, and each such identifier gets an
     * {@code errors.csv} row of kind {@code duplicate_identifier} (AD-8).
     */
    static void reportDuplicates(Kb kb) {
        for (Table table : new ArrayList<>(kb.tables())) {
            int key = table.def.index(table.def.keyColumn());
            if (key < 0) {
                continue;
            }
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String[] row : table.rows()) {
                counts.merge(row[key], 1, Integer::sum);
            }
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                if (entry.getValue() > 1) {
                    kb.error("duplicate_identifier", "", table.def.name, entry.getKey(), entry.getValue()
                            + " rows of " + table.def.name + " have this identifier; all are written");
                }
            }
        }
    }

    /** Every declared reference must name a table written here and a column of it. */
    static void checkReferences(Kb kb) {
        Map<String, TableDef> byName = new LinkedHashMap<>();
        for (Table table : kb.tables()) {
            byName.put(table.def.name, table.def);
        }
        for (TableDef def : List.of(RunTables.SCHEMA_TABLES, RunTables.SCHEMA, RunTables.MANIFEST)) {
            byName.put(def.name, def);
        }
        for (TableDef def : byName.values()) {
            for (ColumnDef column : def.columns) {
                if (column.refTable.isEmpty()) {
                    continue;
                }
                TableDef target = byName.get(column.refTable);
                if (target == null || target.index(column.refColumn) < 0) {
                    throw new IllegalStateException(def.name + "." + column.name + " refers to " + column.refTable
                            + "." + column.refColumn + ", which is not written in this folder");
                }
            }
        }
    }

    private static boolean isEmpty(Path folder) throws IOException {
        try (Stream<Path> list = Files.list(folder)) {
            return !list.findAny().isPresent();
        }
    }

    private static boolean writtenByUs(Path manifest) throws IOException {
        for (String[] row : readManifest(manifest)) {
            if (row.length == 3 && row[0].equals("jar") && row[2].startsWith("inf2py-")) {
                return true;
            }
        }
        return false;
    }

    private static void removeOwnFiles(Path folder) throws IOException {
        Path manifest = folder.resolve(MANIFEST_FILE);
        if (!Files.exists(manifest)) {
            return;
        }
        Set<String> own = new HashSet<>();
        for (String[] row : readManifest(manifest)) {
            if (row.length == 3 && row[0].equals("table")) {
                own.add(row[1] + ".csv");
            }
        }
        own.add(MANIFEST_FILE);
        List<Path> files;
        try (Stream<Path> list = Files.list(folder)) {
            files = list.filter(p -> Files.isRegularFile(p) && own.contains(p.getFileName().toString()))
                    .collect(Collectors.toList());
        }
        for (Path file : files) {
            Files.delete(file);
        }
    }

    /** The manifest's rows, without the header. */
    static List<String[]> readManifest(Path manifest) throws IOException {
        List<String[]> rows = CsvReader.read(manifest);
        return rows.isEmpty() ? rows : rows.subList(1, rows.size());
    }
}
