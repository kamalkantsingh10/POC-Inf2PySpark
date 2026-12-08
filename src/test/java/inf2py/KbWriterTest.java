package inf2py;

import inf2py.core.ColumnDef;
import inf2py.core.Kb;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.in.kb.CsvReader;
import inf2py.out.KbWriter;
import inf2py.out.NotOurFolderException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Story 1.2: tables, schema files and manifest written one way; the output folder rule (AD-9, AD-10, AD-21). */
public final class KbWriterTest {

    static final TableDef THINGS = new TableDef("things", TableDef.INFA, "Things for a test.", "One thing.",
            List.of("thing"), List.of(ColumnDef.key("row_id", "The thing's Row identifier."),
                    ColumnDef.of("name", "Its name."),
                    ColumnDef.of("parent_id", "Its parent.").references("things", "row_id")));

    static Kb sample() {
        Kb kb = new Kb("est");
        Table things = kb.add(THINGS);
        things.row().set("row_id", "est::thing::b").set("name", "b").set("parent_id", "est::thing::a").add();
        things.row().set("row_id", "est::thing::a").set("name", "a").add();
        kb.manifest("source_file", "x.xml", "abc");
        return kb;
    }

    private static Map<String, String[]> manifest(Path folder) throws Exception {
        Map<String, String[]> byKey = new HashMap<>();
        for (String[] row : CsvReader.read(folder.resolve("manifest.csv"))) {
            byKey.put(row[0] + "/" + row[1], row);
        }
        return byKey;
    }

    public void testWritesTablesSchemaAndManifest() throws Exception {
        Path folder = Paths2.temp("kbw").resolve("out");
        KbWriter.write(folder, sample(), "inf2py-infa", "2026-11-26T00:00:00Z");
        List<String[]> things = CsvReader.read(folder.resolve("things.csv"));
        Check.equal("est::thing::a", things.get(1)[0], "rows sorted by Row identifier");
        Map<String, String[]> m = manifest(folder);
        Check.equal("inf2py-infa", m.get("jar/")[2], "manifest names the jar");
        Check.equal(inf2py.core.Version.VALUE, m.get("version/")[2], "manifest names the version");
        Check.equal("2026-11-26T00:00:00Z", m.get("timestamp/")[2], "manifest holds the given timestamp");
        Check.equal("2", m.get("table/things")[2], "manifest lists each table with its row count");
        Check.equal("abc", m.get("source_file/x.xml")[2], "extra manifest entries kept");
    }

    /** Every CSV written is in schema_tables, every header column in schema, every reference resolves. */
    public void testSchemaDescribesEveryTableAndColumn() throws Exception {
        Path folder = Paths2.temp("kbw").resolve("out");
        KbWriter.write(folder, sample(), "inf2py-infa", "t");
        SchemaCheck.check(folder);
    }

    public void testTimestampOnlyInManifest() throws Exception {
        Path folder = Paths2.temp("kbw").resolve("out");
        String stamp = "2031-01-02T03:04:05Z";
        KbWriter.write(folder, sample(), "inf2py-infa", stamp);
        try (Stream<Path> list = Files.list(folder)) {
            for (Path file : list.collect(Collectors.toList())) {
                boolean has = Files.readString(file).contains(stamp);
                Check.equal(file.getFileName().toString().equals("manifest.csv"), has,
                        file.getFileName() + " holds the timestamp only if it is the manifest");
            }
        }
    }

    public void testBrokenReferenceIsRefused() throws Exception {
        Kb kb = new Kb("est");
        kb.add(new TableDef("bad", TableDef.INFA, "Bad.", "One.", List.of("bad"),
                List.of(ColumnDef.key("row_id", "Id."), ColumnDef.of("x", "X.").references("missing", "row_id"))));
        Path folder = Paths2.temp("kbw").resolve("out");
        Check.raises(IllegalStateException.class, () -> KbWriter.write(folder, kb, "inf2py-infa", "t"),
                "a reference to a table not written is refused");
        Check.that(!Files.exists(folder), "nothing written");
    }

    public void testRefusesForeignFolderAndTouchesNothing() throws Exception {
        Path folder = Paths2.temp("kbw");
        Files.writeString(folder.resolve("precious.csv"), "keep me");
        Check.raises(NotOurFolderException.class, () -> KbWriter.write(folder, sample(), "inf2py-infa", "t"),
                "non-empty folder without our manifest");
        Check.equal("keep me", Files.readString(folder.resolve("precious.csv")), "foreign file untouched");
        Files.writeString(folder.resolve("manifest.csv"), "\"entry\",\"name\",\"value\"\n\"jar\",\"\",\"other-tool\"\n");
        Check.raises(NotOurFolderException.class, () -> KbWriter.write(folder, sample(), "inf2py-infa", "t"),
                "a manifest written by another tool");
        Check.that(!Files.exists(folder.resolve("things.csv")), "still nothing written");
    }

    public void testRewriteRemovesOnlyOwnTopLevelCsvFiles() throws Exception {
        Path folder = Paths2.temp("kbw").resolve("out");
        Kb first = sample();
        first.add(new TableDef("stale", TableDef.INFA, "A table the next run no longer writes.", "One.", List.of(),
                List.of(ColumnDef.of("x", "X."))));
        KbWriter.write(folder, first, "inf2py-infa", "t");
        Files.writeString(folder.resolve("notes.txt"), "mine");
        Files.writeString(folder.resolve("other.csv"), "not listed");
        Files.createDirectories(folder.resolve("sub"));
        Files.writeString(folder.resolve("sub/inner.csv"), "nested");
        KbWriter.write(folder, sample(), "inf2py-infa", "t");
        Check.that(!Files.exists(folder.resolve("stale.csv")), "a table the manifest listed is removed");
        Check.that(Files.exists(folder.resolve("notes.txt")), "a non-CSV file is kept");
        Check.that(Files.exists(folder.resolve("other.csv")), "a CSV the manifest did not list is kept");
        Check.that(Files.exists(folder.resolve("sub/inner.csv")), "a subfolder is kept");
    }

    public void testRerunIsByteIdentical() throws Exception {
        Path a = Paths2.temp("kbw").resolve("a");
        Path b = Paths2.temp("kbw").resolve("b");
        KbWriter.write(a, sample(), "inf2py-infa", "t");
        KbWriter.write(b, sample(), "inf2py-infa", "t");
        Set<String> names = new HashSet<>();
        try (Stream<Path> list = Files.list(a)) {
            list.forEach(p -> names.add(p.getFileName().toString()));
        }
        for (String name : names) {
            Check.sameBytes(Files.readAllBytes(a.resolve(name)), Files.readAllBytes(b.resolve(name)), name);
        }
    }

    public void testTableDefRefusesEmptyMeaningAndDuplicateColumn() {
        Check.raises(IllegalArgumentException.class, () -> new TableDef("t", TableDef.INFA, "D.", "R.", List.of(),
                List.of(ColumnDef.of("a", " "))), "empty meaning");
        Check.raises(IllegalArgumentException.class, () -> new TableDef("t", TableDef.INFA, "D.", "R.", List.of(),
                List.of(ColumnDef.of("a", "A."), ColumnDef.of("a", "A again."))), "duplicate column");
    }
}
