package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Story 2.4: the shared layer for ODI, in the same shape as for Informatica, and find (FR-4, FR-6, FR-9). */
public final class OdiSharedLayerTest {

    private static final String F = "odi-fixture::";
    private static final List<String> SHARED = List.of("objects", "dependencies", "entities", "target_columns", "source_columns", "column_lineage");

    private static List<String> schemaRows(Path kb, int tableColumn) throws Exception {
        List<String> out = new ArrayList<>();
        for (String table : SHARED) {
            for (String[] row : InfaExtractTest.rows(kb, tableColumn == 0 ? "schema" : "schema_tables")) {
                if (row[0].equals(table)) {
                    out.add(String.join("|", row));
                }
            }
        }
        return out;
    }

    /** An Informatica and an ODI Knowledge Base have the same shared tables: columns and schema rows identical. */
    public void testSameShapeAsInformatica() throws Exception {
        Path infa = InfaSharedLayerTest.kb("infa-sample", 3);
        Path odi = OdiExtractTest.sample();
        for (String table : SHARED) {
            Check.equal(List.of(CsvReader.read(infa.resolve(table + ".csv")).get(0)), List.of(CsvReader.read(odi.resolve(table + ".csv")).get(0)),
                    table + ": the same columns for both tools");
        }
        Check.equal(schemaRows(infa, 0), schemaRows(odi, 0), "schema.csv rows of the shared tables are identical");
        Check.equal(schemaRows(infa, 1), schemaRows(odi, 1), "schema_tables.csv rows of the shared tables are identical");
    }

    public void testIntegrityOnEveryOdiEstate() throws Exception {
        for (Path kb : List.of(OdiExtractTest.sample(), OdiExtractTest.fixture())) {
            Set<String> objectIds = new HashSet<>();
            for (String[] o : InfaExtractTest.rows(kb, "objects")) {
                objectIds.add(o[0]);
                Check.that(RefCheck.column(kb, o[2], "row_id").contains(o[0]), "objects row " + o[0] + " is in " + o[2]);
            }
            for (String[] t : InfaExtractTest.rows(kb, "schema_tables")) {
                if (t[1].equals("odi")) {
                    for (String id : RefCheck.column(kb, t[0], "row_id")) {
                        Check.that(objectIds.contains(id), "native row " + id + " has an objects row");
                    }
                }
            }
            Check.equal(List.of(), RefCheck.problems(kb), kb.getFileName() + ": every declared reference resolves");
            for (String[] e : InfaExtractTest.rows(kb, "entities")) {
                for (String list : List.of(e[2], e[3])) {
                    for (String id : list.isEmpty() ? new String[0] : list.split("\\|")) {
                        Check.that(objectIds.contains(id), "entity list member " + id + " is an object");
                    }
                }
            }
        }
    }

    public void testDependencies() throws Exception {
        Set<String> deps = new HashSet<>();
        for (String[] d : InfaExtractTest.rows(OdiExtractTest.fixture(), "dependencies")) {
            deps.add(d[1].replace(F, "") + " " + d[3] + " " + d[2].replace(F, ""));
        }
        for (String d : List.of(
                "odi_step::HR.Jobs.PKG_JOBS.3 runs_scenario odi_scenario::_global.LOAD_W_JOB_D@001",
                "odi_step::HR.Jobs.PKG_JOBS.2 runs_mapping odi_mapping::HR.Jobs.Load W_JOB_D",
                "odi_step::HR.Jobs.PKG_JOBS.1 runs_procedure odi_procedure::HR.Jobs.Purge staging",
                "odi_scenario::_global.LOAD_W_JOB_D@001 scenario_of odi_mapping::HR.Jobs.Load W_JOB_D",
                "odi_scenario::_global.PKG_JOBS@001 scenario_of odi_package::HR.Jobs.PKG_JOBS",
                "odi_load_plan_step::_global.LP_NIGHTLY.root_step.Run jobs runs_scenario odi_scenario::_global.PKG_JOBS@001",
                "odi_mapping::HR.Jobs.Load W_JOB_D uses_knowledge_module odi_knowledge_module::HR.IKM Custom Merge",
                "odi_mapping::HR.Jobs.Load W_JOB_D reads_datastore odi_datastore::EDW.PER_JOBS",
                "odi_mapping::HR.Jobs.Load W_JOB_D writes_datastore odi_datastore::EDW.W_JOB_D")) {
            Check.that(deps.contains(d), "dependency " + d + "\n  in " + deps);
        }
        boolean reusable = false;
        for (String[] d : InfaExtractTest.rows(OdiExtractTest.sample(), "dependencies")) {
            reusable |= d[0].equals("odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D->odi-sample::odi_mapping::JUMP.EDW Loads.Extract ACCOUNTS")
                    && d[3].equals("uses_mapping");
        }
        Check.that(reusable, "a mapping uses a reusable mapping (sample)");
    }

    public void testEntities() throws Exception {
        String[] e = InfaExtractTest.byId(OdiExtractTest.fixture(), "entities", F + "entity::EDW.W_JOB_D");
        Check.equal(F + "odi_mapping::HR.Jobs.Load W_JOB_D", e[2], "the mapping that loads it");
        Check.equal(F + "odi_load_plan::_global.LP_NIGHTLY|" + F + "odi_package::HR.Jobs.PKG_JOBS", e[3],
                "the package (runs the mapping and its scenario) and the load plan (runs the package's scenario)");
        Check.equal("1", e[4], "one transformation component (the filter)");
        Check.equal("1", e[8], "one custom knowledge module");
    }

    private static List<String> path(Path kb, String targetColumn) throws Exception {
        List<String[]> rows = new ArrayList<>();
        for (String[] r : InfaExtractTest.rows(kb, "column_lineage")) {
            if (r[1].equals(targetColumn)) {
                rows.add(r);
            }
        }
        rows.sort((a, b) -> Integer.compare(Integer.parseInt(a[0].substring(a[0].lastIndexOf('#') + 1)),
                Integer.parseInt(b[0].substring(b[0].lastIndexOf('#') + 1))));
        List<String> out = new ArrayList<>();
        for (String[] r : rows) {
            out.add(r[2] + " " + r[3].replaceAll("^[^:]*::", "") + " | " + r[5]);
        }
        return out;
    }

    public void testLineageThroughExpressionsToSourceColumns() throws Exception {
        Path kb = OdiExtractTest.fixture();
        Check.equal(List.of("1 odi_attribute::HR.Jobs.Load W_JOB_D.W_JOB_D.INPUT1.JOB_KEY | -PER_JOBS.JOB_ID",
                "2 odi_attribute::HR.Jobs.Load W_JOB_D.PER_JOBS.OUTPUT1.JOB_ID | ",
                "3 odi_column::EDW.PER_JOBS.JOB_ID | "), path(kb, F + "tcol::EDW.W_JOB_D.JOB_KEY"),
                "target attribute, its expression, the source attribute, the source column");
        String[] first = null;
        for (String[] r : InfaExtractTest.rows(kb, "column_lineage")) {
            if (r[1].equals(F + "tcol::EDW.W_JOB_D.JOB_KEY") && r[2].equals("1")) {
                first = r;
            }
        }
        Check.equal(F + "odi_column::EDW.W_JOB_D.JOB_KEY", first[4], "hop 1 goes into the target column");
    }

    public void testLineageThroughAReusableMapping() throws Exception {
        List<String> p = path(OdiExtractTest.sample(), "odi-sample::tcol::EDW.ACCOUNT_ACTIVITY_F.ACTIVITY_TYPE");
        Check.that(p.get(p.size() - 1).startsWith("7 odi_column::TRADE_DATA.CUSTOMER.ACTION_TYPE"), "reaches the source column: " + p);
        Check.that(String.join("\n", p).contains("odi_attribute::JUMP.EDW Loads.Extract ACCOUNTS.GET_ACCOUNT_STATUS.OUTPUT1.ACCOUNT_STATUS | CASE CUS.ACTION_TYPE"),
                "through the reusable mapping's expression");
    }

    /** The odi jar's find answers exactly as the infa jar's find on the same folder. */
    public void testFindBehavesTheSameInBothJars() throws Exception {
        Path kb = OdiExtractTest.sample();
        for (String[] args : List.of(new String[] {"odi_datastores", "--name", "*_D"}, new String[] {"column_lineage", "--where", "hop=1"},
                new String[] {"odi_columns", "--id", "odi-sample::odi_column::EDW.CUSTOMER_D.CITY"}, new String[] {"nosuch", "--id", "x"})) {
            String[] full = new String[args.length + 4];
            full[0] = "find";
            full[1] = kb.toString();
            System.arraycopy(args, 0, full, 2, args.length);
            full[args.length + 2] = "--step";
            full[args.length + 3] = "1";
            Paths2.Run odi = Paths2.jar("inf2py-odi", Paths2.root(), full);
            Paths2.Run infa = Paths2.jar("inf2py-infa", Paths2.root(), full);
            Check.equal(infa.exit, odi.exit, "same exit code for " + String.join(" ", args));
            Check.equal(infa.out, odi.out, "same output for " + String.join(" ", args));
            Check.equal(infa.err.replace("inf2py-infa", "JAR"), odi.err.replace("inf2py-odi", "JAR"), "same message for " + String.join(" ", args));
        }
        Check.contains(Paths2.jar("inf2py-odi", Paths2.root(), "find", kb.toString(), "column_lineage", "--where", "hop=1", "--step", "1").out, "more: ",
                "more than 50 rows: the more line");
    }
}
