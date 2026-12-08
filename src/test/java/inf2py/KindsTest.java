package inf2py;

import inf2py.core.Kb;
import inf2py.core.Kind;
import inf2py.core.Kinds;
import inf2py.core.RowId;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.in.kb.CsvReader;
import inf2py.out.KbWriter;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Story 1.3: Row identifiers built one way from one kind registry (AD-8). */
public final class KindsTest {

    public void testFormatAndParentChain() {
        RowId folder = Kinds.root("infa-sample", "folder", "SALES_DW");
        RowId mapping = folder.child("mapping", "m_LOAD_Customers");
        RowId port = mapping.child("transformation", "EXP_Clean").child("port", "o_Name");
        Check.equal("infa-sample::folder::SALES_DW", folder.toString(), "root kind");
        Check.equal("infa-sample::port::SALES_DW.m_LOAD_Customers.EXP_Clean.o_Name", port.toString(),
                "names joined along the parent chain, parent first, exact case kept");
        RowId source = folder.child("source", "CRM_ORA", "CUSTOMERS");
        Check.equal("infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS", source.toString(), "a kind with two name parts");
    }

    public void testEscaping() {
        RowId folder = Kinds.root("e", "folder", "a.b:c\\d");
        Check.equal("e::folder::a\\.b\\:c\\\\d", folder.toString(), "\\ . : inside a name are escaped");
        Check.that(!Kinds.root("e", "folder", "a.b").equals(Kinds.root("e", "folder", "a").child("mapping", "b")),
                "a dot inside a name never collides with a parent boundary");
    }

    public void testGlobalParent() {
        Check.equal("odi-sample::odi_variable::_global.LAST_RUN", Kinds.global("odi-sample", "odi_variable", "LAST_RUN")
                .toString(), "an object with no natural parent has parent _global");
        Check.raises(IllegalArgumentException.class, () -> Kinds.global("e", "mapping", "m"),
                "a kind whose chain does not allow _global");
    }

    public void testRefusesWrongParentOrPartCount() {
        RowId folder = Kinds.root("e", "folder", "F");
        Check.raises(IllegalArgumentException.class, () -> folder.child("port", "p"), "port needs a transformation parent");
        Check.raises(IllegalArgumentException.class, () -> folder.child("source", "only-one"), "source takes two parts");
        Check.raises(IllegalArgumentException.class, () -> Kinds.root("e", "mapping", "m"), "mapping is not a root kind");
        Check.raises(IllegalArgumentException.class, () -> Kinds.root("e", "no_such_kind", "x"), "unknown kind");
    }

    public void testRegistryRules() {
        Set<String> words = new HashSet<>();
        for (Kind kind : Kinds.all()) {
            Check.that(kind.word.matches("[a-z][a-z_]*"), kind.word + " is lower-case letters and _");
            Check.that(words.add(kind.word.toLowerCase(Locale.ROOT)), "two kinds share the word " + kind.word);
            Check.that(!kind.parents.isEmpty(), kind.word + " has a parent chain");
            for (String parent : kind.parents) {
                Check.that(parent.equals(Kind.ROOT) || parent.equals(Kind.GLOBAL) || Kinds.has(parent),
                        kind.word + " names parent kind " + parent + ", which is declared");
            }
            for (String label : kind.parts) {
                String l = label.toUpperCase(Locale.ROOT);
                for (String banned : List.of("GUID", "UUID", "FILE", "TIMESTAMP", "DATE", "HASH", "INTERNAL_ID")) {
                    Check.that(!l.contains(banned), kind.word + " builds its identifier from " + label
                            + " (never a GUID, file name, timestamp or hash)");
                }
            }
        }
    }

    public void testDuplicateIdentifiersAreAllWrittenAndReported() throws Exception {
        Kb kb = new Kb("e");
        Table t = kb.add(KbWriterTest.THINGS);
        t.row().set("row_id", "e::thing::x").set("name", "first").add();
        t.row().set("row_id", "e::thing::x").set("name", "second").add();
        t.row().set("row_id", "e::thing::y").set("name", "alone").add();
        Path folder = Paths2.temp("dup").resolve("out");
        KbWriter.write(folder, kb, "inf2py-infa", "t");
        Check.equal(4, CsvReader.read(folder.resolve("things.csv")).size(), "both rows with one identifier are written");
        List<String[]> errors = CsvReader.read(folder.resolve("errors.csv"));
        Check.equal(2, errors.size(), "one error row");
        Check.equal("duplicate_identifier", errors.get(1)[0], "error kind");
        Check.equal("e::thing::x", errors.get(1)[3], "names the identifier");
    }

    /** Helper for later stories: every native table declares kinds that exist and belong to its tool. */
    static void checkTableKinds(List<TableDef> tables, String tool) {
        for (TableDef def : tables) {
            if (def.layer.equals(TableDef.RUN)) {
                continue;
            }
            Check.that(!def.kinds.isEmpty(), def.name + " has a kind");
            for (String word : def.kinds) {
                Check.that(Kinds.has(word), def.name + " uses kind " + word + ", which is registered");
                String expected = def.layer.equals(TableDef.SHARED) ? Kinds.SHARED : tool;
                Check.that(Kinds.get(word).tool.equals(expected) || def.layer.equals(TableDef.SHARED),
                        def.name + " kind " + word + " belongs to " + expected);
            }
            Check.that(def.index("row_id") == 0 && def.columns.get(0).isKey, def.name + " starts with its row_id key");
        }
    }

}
