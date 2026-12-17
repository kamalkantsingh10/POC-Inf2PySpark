package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Story 1.4: reading a PowerCenter estate, the not-read and error lists, coverage, shortcuts (FR-1, FR-5, AD-6). */
public final class InfaExtractTest {

    static Path fixture(String name) {
        return Paths2.root().resolve("src/test/fixtures/" + name);
    }

    /** Runs extract on an estate into a fresh folder and returns that folder; checks the exit code. */
    static Path extract(Path estate, int expectedExit) throws Exception {
        Path out = Paths2.temp("ext").resolve(estate.getFileName().toString());
        Paths2.Run run = Paths2.jar("inf2py-infa", Paths2.root(), "extract", estate.toString(), "--out", out.toString(),
                "--timestamp", "2026-11-26T00:00:00Z");
        Check.equal(expectedExit, run.exit, "exit code of extract " + estate.getFileName() + "\n" + run.out + run.err);
        return out;
    }

    static List<String[]> rows(Path kb, String table) throws Exception {
        List<String[]> all = CsvReader.read(kb.resolve(table + ".csv"));
        return all.subList(1, all.size());
    }

    static List<String[]> where(Path kb, String table, int column, String value) throws Exception {
        List<String[]> out = new ArrayList<>();
        for (String[] row : rows(kb, table)) {
            if (row[column].equals(value)) {
                out.add(row);
            }
        }
        return out;
    }

    static String[] byId(Path kb, String table, String id) throws Exception {
        List<String[]> found = where(kb, table, 0, id);
        Check.equal(1, found.size(), table + " has exactly one row " + id);
        return found.get(0);
    }

    public void testSampleEstateWritesTablesAndSummary() throws Exception {
        Path out = Paths2.temp("ext").resolve("infa-sample");
        Paths2.Run run = Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/infa-sample", "--out",
                out.toString());
        Check.equal(3, run.exit, "infa-sample has errors (the Union ports below)\n" + run.err);
        List<String> errors = new ArrayList<>();
        for (String[] e : rows(out, "errors")) {
            errors.add(e[0] + " " + e[3]);
        }
        String p = "duplicate_identifier infa-sample::port::FINANCE_DW.m_GL_TOP_ACCOUNTS.UN_GL.";
        Check.equal(List.of(p + "ACCOUNT_CODE", p + "AMOUNT", p + "CURRENCY", p + "POSTED_DATE",
                "lineage_stops infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS.EMAIL_OUT",
                "lineage_stops infa-sample::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID", "sql_pre_post infa-sample::attribute::FINANCE_DW.s_m_GL_TOP_ACCOUNTS.Pre SQL",
                "sql_pre_post infa-sample::attribute::SALES_DW.s_m_FACT_ORDER_DAILY.Post SQL",
                "unresolved_reference infa-sample::session::SALES_DW.s_m_FACT_INVOICE"), errors,
                "exactly the known sample faults: a Union whose input and output ports share names, lineage that cannot"
                        + " go through a Normalizer and a Stored Procedure, and a session whose mapping is not in the export");
        for (String table : List.of("repositories", "folders", "sources", "source_fields", "targets", "target_fields")) {
            Check.that(Files.exists(out.resolve(table + ".csv")), table + ".csv written");
        }
        Check.contains(run.out, "read 2 files, skipped 1", "summary counts files read and skipped (LICENSE)");
        Check.contains(run.out, "not-read rows", "summary counts not-read rows");
        Check.contains(run.out, "errors -> " + out, "summary names the output folder");
        byId(out, "sources", "infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS");
        byId(out, "source_fields", "infa-sample::source_field::SALES_DW.CRM_ORA.CUSTOMERS.CUSTOMER_ID");
        SchemaCheck.check(out);
    }

    public void testUnreadContentIsFoundByObservation() throws Exception {
        Path out = extract(fixture("infa-shortcut"), 3);
        List<String[]> unparsed = rows(out, "unparsed");
        List<String> seen = new ArrayList<>();
        for (String[] row : unparsed) {
            seen.add(row[1] + " " + row[2] + " " + row[3] + " " + row[4]);
        }
        String all = String.join("\n", seen);
        Check.contains(all, "POWERMART/REPOSITORY/FOLDER/ZZ_UNKNOWN_ELEMENT element 1", "an unknown element");
        Check.contains(all, "POWERMART/REPOSITORY/FOLDER/ZZ_UNKNOWN_ELEMENT@NAME attribute 1 something new", "its attribute");
        Check.contains(all, "POWERMART/REPOSITORY/FOLDER/ZZ_UNKNOWN_ELEMENT#text text 1 text inside", "its text");
        Check.contains(all, "POWERMART/REPOSITORY/FOLDER/SOURCE/SOURCEFIELD@ZZ_EXTRA attribute 1 not in the reader",
                "an unknown attribute on a known element");
        Check.contains(all, "#comment comment 1", "a comment");
    }

    public void testBadFilesBecomeErrorsAndTheRunContinues() throws Exception {
        Path out = extract(fixture("infa-bad"), 3);
        List<String> kinds = new ArrayList<>();
        for (String[] row : rows(out, "errors")) {
            kinds.add(row[0] + " " + row[1]);
        }
        Check.that(kinds.contains("bad_xml BROKEN.xml"), "a file that does not parse is an error: " + kinds);
        Check.that(kinds.contains("not_powercenter OTHER.xml"), "an XML file that is not an export is an error: " + kinds);
        byId(out, "targets", "infa-bad::target::F.T1");
        String manifest = Files.readString(out.resolve("manifest.csv"));
        Check.contains(manifest, "\"skipped_file\",\"notes.txt\"", "a non-export file is listed as skipped");
    }

    public void testShortcutsAreLinkedOrReported() throws Exception {
        Path out = extract(fixture("infa-shortcut"), 3);
        String[] resolved = byId(out, "shortcuts", "infa-shortcut::shortcut::HR_LOADS.Shortcut_to_PER_JOBS");
        Check.equal("infa-shortcut::source::SHARED_DEFS.HR_ORA.PER_JOBS", resolved[resolved.length - 1],
                "the shortcut links to the object it points at");
        byId(out, "sources", "infa-shortcut::source::SHARED_DEFS.HR_ORA.PER_JOBS");
        String[] target = byId(out, "shortcuts", "infa-shortcut::shortcut::HR_LOADS.Shortcut_to_W_JOB_D");
        Check.equal("infa-shortcut::target::SHARED_DEFS.W_JOB_D", target[target.length - 1], "a target shortcut");
        List<String> unresolved = new ArrayList<>();
        for (String[] row : where(out, "errors", 0, "unresolved_reference")) {
            unresolved.add(row[3] + " | " + row[4]);
        }
        String all = String.join("\n", unresolved);
        Check.contains(all, "Shortcut_to_GLOBAL_SRC | a GLOBAL shortcut to repository REP_GLOBAL, which is not in this estate", "a GLOBAL shortcut is reported");
        Check.contains(all, "REP_GLOBAL", "naming the other repository");
        Check.contains(all, "Shortcut_to_MISSING", "a shortcut to an object not exported is reported");
        Check.contains(all, "Shortcut_to_QUERY | a shortcut to an object of type QUERY", "an unsupported type is reported");
    }

    public void testNormalisedWhitespaceIsReported() throws Exception {
        Path out = extract(fixture("infa-shortcut"), 3);
        List<String[]> found = where(out, "errors", 0, "normalised_whitespace");
        Check.equal(1, found.size(), "one attribute with a raw line break");
        Check.contains(found.get(0)[2], "DESCRIPTION", "names the attribute");
        Check.contains(found.get(0)[2], "line 11", "and its line (the TARGET start tag is on line 11)");
    }

    public void testCoverageAndRepositoryVersion() throws Exception {
        Path out = extract(fixture("infa-shortcut"), 3);
        boolean sourceRow = false;
        for (String[] row : rows(out, "coverage")) {
            if (row[0].equals("SOURCEFIELD")) {
                Check.equal("source_fields", row[1], "table");
                Check.equal("2", row[2], "found");
                Check.equal("2", row[3], "written");
                Check.equal("0", row[5], "difference");
                sourceRow = true;
            }
            if (row[0].equals("ZZ_UNKNOWN_ELEMENT")) {
                Check.equal("", row[1], "an unknown element has no table");
                Check.equal("1", row[5], "and a difference of 1, explained by its unparsed row");
            }
        }
        Check.that(sourceRow, "coverage has a SOURCEFIELD row");
        Check.contains(Files.readString(out.resolve("manifest.csv")), "\"source_version\",\"SHARED.xml\",\"188.97\"",
                "manifest records REPOSITORY_VERSION per file");
    }

    public void testUsageErrorsExitTwoAndWriteNothing() throws Exception {
        Path dir = Paths2.temp("ext");
        Path foreign = dir.resolve("foreign");
        Files.createDirectories(foreign);
        Files.writeString(foreign.resolve("keep.txt"), "mine");
        Paths2.Run run = Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/infa-sample", "--out", foreign.toString());
        Check.equal(2, run.exit, "a foreign output folder is refused");
        Check.equal(List.of("keep.txt"), List.of(foreign.toFile().list()), "and left untouched");
        Path upper = dir.resolve("Bad_Name");
        Files.createDirectories(upper);
        Check.equal(2, Paths2.jar("inf2py-infa", Paths2.root(), "extract", upper.toString()).exit, "a badly named estate");
        Check.equal(2, Paths2.jar("inf2py-infa", Paths2.root(), "extract", dir.resolve("missing").toString()).exit,
                "a missing estate");
        Check.equal(2, Paths2.jar("inf2py-infa", Paths2.root(), "extract", "knowledge/raw-inputs/infa/infa-sample", "--bogus", "x").exit,
                "an unknown option");
        Check.equal(2, Paths2.jar("inf2py-infa", Paths2.root(), "extract").exit, "no estate");
    }
}
