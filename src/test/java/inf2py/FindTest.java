package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.file.Path;
import java.util.List;

/** Story 1.8: find prints at most 50 rows with citations, and names what exists when asked for what does not (AD-12, AD-13). */
public final class FindTest {

    private static Path sample() throws Exception {
        return InfaSharedLayerTest.kb("infa-sample", 3);
    }

    /** find on a whole Knowledge Base, which needs --step 1 since Story 3.1. */
    private static Paths2.Run find(Path kb, String... args) throws Exception {
        String[] all = new String[args.length + 4];
        all[0] = "find";
        all[1] = kb.toString();
        System.arraycopy(args, 0, all, 2, args.length);
        all[args.length + 2] = "--step";
        all[args.length + 3] = "1";
        return Paths2.jar("inf2py-infa", Paths2.root(), all);
    }

    /** Story 3.1: find over a whole Knowledge Base is refused unless --step 1 is given. */
    public void testWholeKnowledgeBaseNeedsStepOne() throws Exception {
        Paths2.Run run = Paths2.jar("inf2py-infa", Paths2.root(), "find", sample().toString(), "sources", "--id", "x");
        Check.equal(2, run.exit, "a whole Knowledge Base without --step 1");
        Check.contains(run.err, "--step 1", "says how to read the whole Knowledge Base");
        Check.equal(2, Paths2.jar("inf2py-infa", Paths2.root(), "find", sample().toString(), "sources", "--id", "x",
                "--step", "2").exit, "a whole Knowledge Base with another step");
        Check.equal(0, find(sample(), "sources", "--id", "x").exit, "with --step 1");
    }

    public void testById() throws Exception {
        Paths2.Run run = find(sample(), "sources", "--id", "infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS");
        Check.equal(0, run.exit, "exit 0");
        List<String[]> rows = CsvReader.parse(run.out);
        Check.equal(2, rows.size(), "header and one row");
        String[] header = rows.get(0);
        Check.equal("citation", header[header.length - 1], "a citation column at the end");
        Check.equal("[kb:infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS]", rows.get(1)[header.length - 1], "ready to copy");
    }

    public void testByNamePatternIgnoringCase() throws Exception {
        List<String[]> rows = CsvReader.parse(find(sample(), "targets", "--name", "dim_*").out);
        Check.equal(2, rows.size(), "one target matches dim_* in any case");
        Check.equal("DIM_CUSTOMER", rows.get(1)[3], "DIM_CUSTOMER");
        Check.equal(1, CsvReader.parse(find(sample(), "targets", "--name", "D?M_CUSTOMER").out).size() - 1, "? is one character");
        Check.equal(0, CsvReader.parse(find(sample(), "targets", "--name", "DIM.CUSTOMER").out).size() - 1, "a dot is not special");
    }

    public void testByColumnValue() throws Exception {
        List<String[]> rows = CsvReader.parse(find(sample(), "transformations", "--where", "type=Lookup Procedure").out);
        Check.that(rows.size() >= 2, "lookups found");
        for (String[] r : rows.subList(1, rows.size())) {
            Check.equal("Lookup Procedure", r[4], "every row matches exactly");
        }
    }

    public void testAtMostFiftyRowsThenMore() throws Exception {
        Path kb = sample();
        int total = InfaExtractTest.rows(kb, "ports").size();
        Check.that(total > 50, "the sample has more than 50 ports");
        Paths2.Run run = find(kb, "ports", "--name", "*");
        String[] lines = run.out.split("\n");
        Check.equal("more: " + (total - 50), lines[lines.length - 1], "the last line says how many more matched");
        String csv = run.out.substring(0, run.out.lastIndexOf("more: "));
        Check.equal(51, CsvReader.parse(csv).size(), "a header and 50 rows");
    }

    public void testCitationEscapesBackslashes() throws Exception {
        Path kb = InfaSharedLayerTest.kb("infa-workflow", 3);
        String id = "infa-workflow::parameter::F\\.WF\\:wf_HR_NIGHTLY\\.ST\\:s_m_LOAD_JOBS.$$BG_ID";
        List<String[]> rows = CsvReader.parse(find(kb, "parameters", "--id", id).out);
        Check.equal(2, rows.size(), "found by its exact identifier");
        Check.equal("[kb:" + id.replace("\\", "\\\\") + "]", rows.get(1)[rows.get(0).length - 1], "\\ is doubled inside the citation (AD-13)");
    }

    public void testUsageErrorsNameWhatExists() throws Exception {
        Path kb = sample();
        Paths2.Run table = find(kb, "nosuch", "--id", "x");
        Check.equal(2, table.exit, "unknown table");
        Check.contains(table.err, "Tables: attributes, column_lineage", "lists the tables from the schema");
        Paths2.Run column = find(kb, "sources", "--where", "nosuch=1");
        Check.equal(2, column.exit, "unknown column");
        Check.contains(column.err, "Columns: row_id, parent_id, position, name", "lists the columns");
        Check.equal(2, find(kb, "connectors", "--name", "x").exit, "--name on a table with no name column");
        Check.equal(2, find(kb, "errors", "--id", "x").exit, "--id on a table with no Row identifier");
        Check.equal(2, find(kb, "sources").exit, "no filter");
        Check.equal(2, find(kb, "sources", "--id", "a", "--name", "b").exit, "two filters");
        Check.equal(2, find(kb, "sources", "--where", "name").exit, "--where without =");
        Check.equal(2, find(Paths2.root().resolve("knowledge/raw-inputs"), "sources", "--id", "x").exit, "not a Knowledge Base folder");
        Check.equal("", find(kb, "nosuch", "--id", "x").out, "nothing on standard output on a usage error");
    }
}
