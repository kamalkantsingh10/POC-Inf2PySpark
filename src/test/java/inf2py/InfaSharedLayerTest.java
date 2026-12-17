package inf2py;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Story 1.7: the shared layer of AD-4 and column lineage for an Informatica estate (FR-4). */
public final class InfaSharedLayerTest {

    private static final Map<String, Path> KBS = new HashMap<>();
    private static final String L = "infa-lineage::";

    static Path kb(String estate, int exit) throws Exception {
        if (!KBS.containsKey(estate)) {
            Path folder = estate.startsWith("infa-sample") ? Paths2.root().resolve("knowledge/raw-inputs/infa/" + estate)
                    : InfaExtractTest.fixture(estate);
            KBS.put(estate, InfaExtractTest.extract(folder, exit));
        }
        return KBS.get(estate);
    }

    public void testSharedTablesHaveExactlyTheColumnsOfAd4() throws Exception {
        Path kb = kb("infa-sample", 3);
        Map<String, List<String>> expected = new HashMap<>();
        expected.put("objects", List.of("row_id", "kind", "native_table", "name", "parent_id"));
        expected.put("dependencies", List.of("row_id", "from_id", "to_id", "dependency"));
        expected.put("entities", List.of("row_id", "target_id", "mapping_ids", "workflow_ids", "transformation_count",
                "lookup_count", "expression_count", "sql_override_count", "custom_km_count", "parameter_count"));
        expected.put("target_columns", List.of("row_id", "object_id", "target_id", "column_name", "data_type"));
        expected.put("source_columns", List.of("row_id", "object_id", "source_id", "column_name", "data_type"));
        expected.put("column_lineage", List.of("row_id", "target_column_id", "hop", "from_object_id", "to_object_id",
                "expression", "native_id"));
        for (Map.Entry<String, List<String>> e : expected.entrySet()) {
            Check.equal(e.getValue(), List.of(inf2py.in.kb.CsvReader.read(kb.resolve(e.getKey() + ".csv")).get(0)), e.getKey() + " columns");
        }
        for (String[] row : InfaExtractTest.rows(kb, "schema_tables")) {
            if (expected.containsKey(row[0])) {
                Check.equal("shared", row[1], row[0] + " has layer shared");
            }
        }
    }

    /** Every objects row points at a native row, every native row has an objects row, every reference resolves. */
    public void testIntegrityOnEveryEstate() throws Exception {
        for (String estate : List.of("infa-sample", "infa-sample-2", "infa-lineage", "infa-mapping", "infa-workflow", "infa-shortcut")) {
            Path kb = kb(estate, 3);
            Set<String> objectIds = new HashSet<>();
            for (String[] o : InfaExtractTest.rows(kb, "objects")) {
                objectIds.add(o[0]);
                Check.that(RefCheck.column(kb, o[2], "row_id").contains(o[0]), estate + ": objects row " + o[0] + " is in " + o[2]);
            }
            int nativeRows = 0;
            for (String[] t : InfaExtractTest.rows(kb, "schema_tables")) {
                if (t[1].equals("infa")) {
                    for (String id : RefCheck.column(kb, t[0], "row_id")) {
                        Check.that(objectIds.contains(id), estate + ": native row " + id + " has an objects row");
                        nativeRows++;
                    }
                }
            }
            Check.that(nativeRows > 0, estate + " has native rows");
            Check.equal(List.of(), RefCheck.problems(kb), estate + ": every declared reference resolves");
            for (String[] e : InfaExtractTest.rows(kb, "entities")) {
                for (String list : List.of(e[2], e[3])) {
                    for (String id : list.isEmpty() ? new String[0] : list.split("\\|")) {
                        Check.that(objectIds.contains(id), estate + ": entity list member " + id + " is an object");
                    }
                }
            }
        }
    }

    private static List<String[]> lineage(String column) throws Exception {
        List<String[]> out = new ArrayList<>();
        for (String[] r : InfaExtractTest.rows(kb("infa-lineage", 3), "column_lineage")) {
            if (r[1].equals(L + "tcol::F.W_T." + column)) {
                out.add(r);
            }
        }
        out.sort((a, b) -> Integer.compare(Integer.parseInt(a[0].substring(a[0].lastIndexOf('#') + 1)),
                Integer.parseInt(b[0].substring(b[0].lastIndexOf('#') + 1))));
        return out;
    }

    /** from_object_id of each row, in order, with the hop. */
    private static List<String> path(String column) throws Exception {
        List<String> out = new ArrayList<>();
        for (String[] r : lineage(column)) {
            out.add(r[2] + " " + r[3].replace(L, ""));
        }
        return out;
    }

    public void testPassThroughToTheSourceColumn() throws Exception {
        Check.equal(List.of("1 port::F.m_L.EXP.A", "2 port::F.m_L.SQ_S.A", "3 source_field::F.DB.S.A"), path("A"), "A");
        String[] first = lineage("A").get(0);
        Check.equal(L + "target_field::F.W_T.A", first[4], "hop 1 goes into the target field");
        Check.equal(L + "connector::F.m_L.EXP.A.W_T.A", first[6], "and comes from the connector");
    }

    public void testExpressionsVariablePortsAndLiterals() throws Exception {
        Check.equal(List.of("1 port::F.m_L.EXP.o_Y", "2 port::F.m_L.EXP.v_X", "3 port::F.m_L.EXP.B", "4 port::F.m_L.SQ_S.B",
                "5 source_field::F.DB.S.B"), path("Y"), "through a variable port; the A in quotes is not followed");
        Check.equal("B || 'A'  -- the A in quotes is not a port", lineage("Y").get(1)[5], "the expression at the hop, exactly");
    }

    public void testValuesThatStartWithoutASourceColumn() throws Exception {
        Check.equal(List.of("1 port::F.m_L.EXP.o_CONST", "2 "), path("CONST"), "a constant: the last row has no from");
        Check.equal("'Y'", lineage("CONST").get(1)[5], "and shows the constant");
        Check.equal(List.of("1 port::F.m_L.SEQ.NEXTVAL", "2 "), path("K"), "a sequence");
        Check.equal(List.of("1 port::F.m_L.EXP.o_VAR", "2 mapping_variable::F.m_L.$$RUN_DATE"), path("VAR"), "a mapping parameter");
        Check.equal(List.of("1 port::F.m_L.EXP.o_LKP", "2 transformation::F.m_L.LKP_U", "2 port::F.m_L.EXP.A",
                "3 port::F.m_L.SQ_S.A", "4 source_field::F.DB.S.A"), path("LKP"), "an unconnected lookup and its argument");
    }

    public void testRouterAndMapplet() throws Exception {
        Check.equal(List.of("1 port::F.m_L.RTR.A1", "2 port::F.m_L.RTR.A", "3 port::F.m_L.SQ_S.A", "4 source_field::F.DB.S.A"),
                path("R"), "a router output through REF_FIELD");
        Check.equal(List.of("1 port::F.mplt_CLEAN.OUT_M.CLEAN", "2 port::F.mplt_CLEAN.EXP_U.CLEAN", "3 port::F.mplt_CLEAN.EXP_U.RAW",
                "4 port::F.mplt_CLEAN.IN_M.RAW", "5 port::F.m_L.SQ_S.C", "6 source_field::F.DB.S.C"), path("CLEAN"),
                "into a mapplet and out again to the mapping's port");
    }

    public void testStopsAndBreaksAreReported() throws Exception {
        Check.equal(List.of("1 port::F.m_L.JTX.OUT1", "2 "), path("J"), "a Java transformation ends the path");
        Check.equal(List.of("1 port::F.m_L.EXP.o_BROKEN", "2 port::F.m_L.EXP.NOT_FED", "3 "), path("BROKEN"), "an input nothing feeds");
        Check.equal(List.of(), path("UNLOADED"), "a column nothing loads has no rows");
        List<String> errors = new ArrayList<>();
        for (String[] e : InfaExtractTest.rows(kb("infa-lineage", 3), "errors")) {
            errors.add(e[0] + " " + e[3].replace(L, ""));
        }
        Check.equal(List.of("lineage_break port::F.m_L.EXP.NOT_FED", "lineage_stops port::F.m_L.JTX.OUT1"), errors, "exactly two errors");
    }

    public void testDependenciesAndEntities() throws Exception {
        Path kb = kb("infa-lineage", 3);
        Set<String> deps = new HashSet<>();
        for (String[] d : InfaExtractTest.rows(kb, "dependencies")) {
            deps.add(d[1].replace(L, "") + " " + d[3] + " " + d[2].replace(L, ""));
        }
        for (String d : List.of("mapping::F.m_L reads_source source::F.DB.S", "mapping::F.m_L writes_target target::F.W_T",
                "mapping::F.m_L uses_mapplet mapplet::F.mplt_CLEAN", "session::F.s_m_L runs_mapping mapping::F.m_L",
                "workflow::F.wf_L runs_task session::F.s_m_L")) {
            Check.that(deps.contains(d), "dependency " + d + " in " + deps);
        }
        String[] entity = InfaExtractTest.byId(kb, "entities", L + "entity::F.W_T");
        Check.equal(L + "mapping::F.m_L", entity[2], "the mapping loading the target");
        Check.equal(L + "workflow::F.wf_L", entity[3], "the workflow running it");
        Check.equal("9", entity[4], "transformation instances: SQ, EXP, LKP, SEQ, JTX, RTR in the mapping and IN, EXP, OUT in its mapplet");
        Check.equal("1", entity[5], "one lookup");
        Check.equal("1", entity[9], "one mapping parameter");
    }

    /** D118: the select list of each SQL override, item by item, bound to the output ports by position. */
    public void testSqlOverrideItemsAreRecordedAndComputedOnesReported() throws Exception {
        Path kb = kb("infa-sample-2", 3);
        String e = "infa-sample-2::";
        String[] status = InfaExtractTest.byId(kb, "sql_select_items", e + "sql_item::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQ_TRANSACTIONS.Sql Query.7");
        Check.equal("DECODE(STATUS, 'C', 'COMPLETED', 'P', 'PENDING', 'F', 'FAILED', STATUS) AS STATUS", status[3], "the item exactly");
        Check.equal("STATUS", status[5], "the port at position 7");
        Check.equal("false", status[6], "an expression is not plain");
        String[] plain = InfaExtractTest.byId(kb, "sql_select_items", e + "sql_item::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQ_TRANSACTIONS.Sql Query.1");
        Check.equal("true", plain[6], "a column of the port's name is plain");
        String[] sqlt = InfaExtractTest.byId(kb, "sql_select_items", e + "sql_item::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQLT_RISK_SCORE.SQL Query.2");
        Check.equal("RISK_SCORE", sqlt[5], "a SQL transformation's items fill its output ports, not its input parameters");
        List<String> flagged = new java.util.ArrayList<>();
        for (String[] r : InfaExtractTest.rows(kb, "errors")) {
            if (r[0].equals("sql_override")) {
                flagged.add(r[3].substring(r[3].lastIndexOf("::") + 2));
            }
        }
        Check.equal(List.of("ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.LKP_FRAUD_BLACKLIST.Lookup Sql Override.1",
                "ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.LKP_FRAUD_BLACKLIST.Lookup Sql Override.2",
                "ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQLT_RISK_SCORE.SQL Query.1",
                "ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQLT_RISK_SCORE.SQL Query.2",
                "ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQ_TRANSACTIONS.Sql Query.7",
                "ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.SQ_TRANSACTIONS.Sql Query.8",
                "HR_ETL.M_LOAD_EMPLOYEES.LKP_DEPT_MGR.Lookup Sql Override.1",
                "HR_ETL.M_LOAD_EMPLOYEES.SQLT_RANK_BY_DEPT.Sql Query.2",
                "SALES_ETL.M_LOAD_ORDERS.LKP_PRODUCTS.Lookup Sql Override.2",
                "SALES_ETL.M_LOAD_ORDERS.LKP_PRODUCTS.Lookup Sql Override.3",
                "SALES_ETL.M_LOAD_ORDERS.SQ_ORDERS.Sql Query.6"), flagged, "every computed item is reported, and nothing else");
        // D124: a lookup override is matched to the lookup's ports by name, not position.
        String[] reason = InfaExtractTest.byId(kb, "sql_select_items", e + "sql_item::ADVANCED_ETL.M_COMPLEX_MULTI_SOURCE.LKP_FRAUD_BLACKLIST.Lookup Sql Override.2");
        Check.equal(List.of("NVL(REASON, 'Unspecified') AS BLOCK_REASON", "BLOCK_REASON", "false", "an expression"),
                List.of(reason[3], reason[5], reason[6], reason[7]), "a computed lookup column, by its alias");
        Check.equal("no lookup port named DEPT_NAME", InfaExtractTest.byId(kb, "sql_select_items",
                e + "sql_item::HR_ETL.M_LOAD_EMPLOYEES.LKP_DEPT_MGR.Lookup Sql Override.1")[7], "an item no lookup port is named after");
        String[] table = InfaExtractTest.byId(kb, "sql_tables", e + "sql_table::SALES_ETL.M_LOAD_ORDERS.LKP_PRODUCTS.Lookup Sql Override.1");
        Check.equal(List.of("SALES.PRODUCTS", "PRODUCTS"), List.of(table[3], table[4]), "the table an override reads");
        long prePost = InfaExtractTest.rows(kb, "errors").stream().filter(r -> r[0].equals("sql_pre_post")).count();
        Check.equal(4L, prePost, "pre- and post-session SQL of the two sessions that have it");
        Check.equal(List.of("ORDER_ID", "CUSTOMER_ID"), List.of(
                InfaExtractTest.byId(kb, "sql_select_items", e + "sql_item::SALES_ETL.M_LOAD_ORDERS.SQ_ORDERS.Sql Query.1")[5],
                InfaExtractTest.byId(kb, "sql_select_items", e + "sql_item::SALES_ETL.M_LOAD_ORDERS.SQ_ORDERS.Sql Query.2")[5]), "in port order");
    }

    public void testSelectListsAreSplitAtTheTopLevelOnly() throws Exception {
        Check.equal(List.of("A.X", "NVL(A.Y, ',') AS Y", "SUBSTR(A.Z, 1, 3) Z"),
                inf2py.infa.SqlItemsProbe.split("SELECT A.X, NVL(A.Y, ',') AS Y, SUBSTR(A.Z, 1, 3) Z FROM T A WHERE A.K IN (1, 2)"),
                "commas inside quotes and brackets do not split");
        Check.that(inf2py.infa.SqlItemsProbe.split("SELECT * FROM T") == null, "SELECT * cannot be bound to ports");
        Check.that(inf2py.infa.SqlItemsProbe.split("WITH X AS (SELECT 1 FROM DUAL) SELECT * FROM X") == null, "not a plain SELECT");
        Check.equal("", inf2py.infa.SqlItemsProbe.note("C.EMAIL AS EMAIL", "EMAIL"), "an aliased column of the port's name is plain");
        Check.equal("another column (EMAIL2)", inf2py.infa.SqlItemsProbe.note("C.EMAIL2", "EMAIL"), "another column is reported");
        Check.equal("a constant", inf2py.infa.SqlItemsProbe.note("'X' AS FLAG", "FLAG"), "a constant");
    }
}
