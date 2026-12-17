package inf2py;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Stories 2.1 to 2.3: reading an ODI estate (FR-2, FR-3, FR-5, FR-7, FR-8). */
public final class OdiExtractTest {

    private static Path fixture;
    private static Path sample;
    private static final String F = "odi-fixture::";

    static Path extract(Path estate, int exit) throws Exception {
        Path out = Paths2.temp("odi").resolve(estate.getFileName().toString());
        Paths2.Run run = Paths2.jar("inf2py-odi", Paths2.root(), "extract", estate.toString(), "--out", out.toString(), "--timestamp", "T");
        Check.equal(exit, run.exit, "exit code of extract " + estate.getFileName() + "\n" + run.out + run.err);
        return out;
    }

    static Path fixture() throws Exception {
        if (fixture == null) {
            fixture = extract(InfaExtractTest.fixture("odi-fixture"), 3);
        }
        return fixture;
    }

    static Path sample() throws Exception {
        if (sample == null) {
            sample = extract(Paths2.root().resolve("knowledge/raw-inputs/odi/odi-sample"), 3);
        }
        return sample;
    }

    static String cell(Path kb, String table, String id, String column) throws Exception {
        List<String> header = Arrays.asList(inf2py.in.kb.CsvReader.read(kb.resolve(table + ".csv")).get(0));
        int c = header.indexOf(column);
        Check.that(c >= 0, table + " has column " + column + ": " + header);
        return InfaExtractTest.byId(kb, table, id)[c];
    }

    // ---- Story 2.1 ----

    public void testSampleWritesModelsDatastoresColumnsKeysAndSummary() throws Exception {
        Path out = Paths2.temp("odi").resolve("odi-sample");
        Paths2.Run run = Paths2.jar("inf2py-odi", Paths2.root(), "extract", "knowledge/raw-inputs/odi/odi-sample", "--out", out.toString());
        Check.equal(3, run.exit, "the ODI sample's errors: lineage breaks and the load plan's missing scenario (below)\n" + run.out + run.err);
        Check.contains(run.out, "read 27 files, skipped 1", "summary counts files read and skipped (LICENSE)");
        Check.contains(run.out, "not-read rows, 32 errors -> " + out, "summary");
        for (String[] e : InfaExtractTest.rows(out, "errors")) {
            if (e[0].equals("unresolved_reference")) {
                Check.equal("odi-sample::odi_load_plan_step::_global.Test Load Plan.root_step.Serial.TEST_PACKAGE", e[3],
                        "the sample's load plan runs scenario TEST_PACKAGE, which is not exported");
                continue;
            }
            if (e[0].equals("map_reference_mismatch")) {
                Check.contains(e[3], "Load ACCOUNT_D.", "the mismatched references of O31 are in Load ACCOUNT_D");
                continue;
            }
            Check.equal("lineage_break", e[0], "kind");
            Check.that(e[4].startsWith("the sequence ") || e[4].startsWith("the user function "),
                    "five expressions use sequences, and 17 user functions, that are not in the export (" + e[4] + ")");
        }
        for (String t : List.of("odi_models", "odi_datastores", "odi_columns", "odi_keys", "odi_key_columns", "odi_mappings")) {
            Check.that(InfaExtractTest.rows(out, t).size() > 0, t + " has rows");
        }
        InfaExtractTest.byId(out, "odi_datastores", "odi-sample::odi_datastore::EDW.CUSTOMER_D");
        InfaExtractTest.byId(out, "odi_columns", "odi-sample::odi_column::EDW.CUSTOMER_D.CUSTOMER_KEY");
        SchemaCheck.check(out);
        Check.equal(List.of(), RefCheck.problems(out), "every reference resolves");
    }

    public void testTopologyTables() throws Exception {
        Path kb = fixture();
        InfaExtractTest.byId(kb, "odi_technologies", F + "odi_technology::ORACLE");
        InfaExtractTest.byId(kb, "odi_data_servers", F + "odi_data_server::ORA_EDW");
        InfaExtractTest.byId(kb, "odi_physical_schemas", F + "odi_physical_schema::ORA_EDW.EDW.");
        InfaExtractTest.byId(kb, "odi_logical_schemas", F + "odi_logical_schema::EDW_LS");
        InfaExtractTest.byId(kb, "odi_contexts", F + "odi_context::GLOBAL");
        Check.equal(F + "odi_physical_schema::ORA_EDW.EDW.", cell(kb, "odi_context_schemas", F + "odi_context_schema::GLOBAL.EDW_LS", "i_pschema_id"),
                "a logical schema in a context means a physical schema");
        Check.equal("jdbc:oracle:thin:@db:1521/orcl", cell(kb, "odi_data_servers", F + "odi_data_server::ORA_EDW", "java_url_text"),
                "a master-repository text is inlined from SnpMtxt");
    }

    public void testEveryClassAndFieldIsCarriedOrListed() throws Exception {
        Path kb = fixture();
        List<String> unparsed = new ArrayList<>();
        for (String[] u : InfaExtractTest.rows(kb, "unparsed")) {
            unparsed.add(u[1] + " " + u[2] + " " + u[3]);
        }
        Check.that(unparsed.contains("SnpZzUnknownClass class 1"), "an unknown class: " + unparsed);
        Check.that(unparsed.contains("SnpCol.ZzExtraField field 1"), "an unknown field of a known class");
        Check.that(unparsed.contains("SnpTxtHeader (no object points at it) class 1"), "a text nothing points at");
        for (String[] c : InfaExtractTest.rows(sample(), "coverage")) {
            int listed = 0;
            for (String[] u : InfaExtractTest.rows(sample(), "unparsed")) {
                if (u[1].equals(c[0]) || u[1].startsWith(c[0] + " (")) {
                    listed += Integer.parseInt(u[3]);
                }
            }
            Check.equal(Integer.parseInt(c[5]), listed, "sample: the difference for " + c[0] + " is exactly what unparsed.csv lists");
        }
    }

    public void testErrorsExitCodeCoverageAndManifest() throws Exception {
        Path kb = fixture();
        List<String> errors = new ArrayList<>();
        for (String[] e : InfaExtractTest.rows(kb, "errors")) {
            errors.add(e[0] + " " + e[1] + " " + e[3]);
        }
        Check.equal(List.of("bad_xml broken.xml ", "unresolved_reference project.xml " + F + "odi_load_plan_step::_global.LP_NIGHTLY.root_step.Run missing",
                "unresolved_reference project.xml " + F + "odi_mapping::_unresolved.Orphan mapping"), errors,
                "a broken file, a load plan step whose scenario is not exported, and a mapping whose folder is not exported (under _unresolved, never guessed)");
        String manifest = Files.readString(kb.resolve("manifest.csv"));
        Check.contains(manifest, "\"odi_version\",\"model.xml\",\"12.2.1\"", "OdiVersion per file");
        Check.contains(manifest, "\"source_version\",\"model.xml\",\"05.02.02.07\"", "RepositoryVersion per file");
        Check.contains(manifest, "\"cipher_text\",\"topology.xml\",\"true\"", "whether the export holds cipher text");
        boolean col = false;
        for (String[] c : InfaExtractTest.rows(kb, "coverage")) {
            if (c[0].equals("SnpCol")) {
                Check.equal("odi_columns", c[1], "table");
                Check.equal("4", c[2], "found");
                Check.equal("4", c[3], "written");
                col = true;
            }
        }
        Check.that(col, "coverage per object class");
    }

    public void testCredentialsAndCipherTextAreWithheld() throws Exception {
        Path kb = fixture();
        String ds = F + "odi_data_server::ORA_EDW";
        Check.equal("", cell(kb, "odi_data_servers", ds, "pass"), "Pass withheld");
        Check.equal("", cell(kb, "odi_data_servers", ds, "jndi_pwd"), "JndiPwd withheld");
        Check.equal("true", cell(kb, "odi_data_servers", ds, "withheld"), "flagged");
        Check.equal("edw_user", cell(kb, "odi_data_servers", ds, "user_name"), "a user name is kept");
        Check.equal("", cell(kb, "odi_contexts", F + "odi_context::GLOBAL", "conf_passw"), "a context password");
        Check.equal("", cell(kb, "odi_datastores", F + "odi_datastore::EDW.ENCRYPTED_DESC", "desc_text"), "an encrypted text");
        Check.equal("true", cell(kb, "odi_datastores", F + "odi_datastore::EDW.ENCRYPTED_DESC", "withheld"), "flagged");
        for (Path f : Paths2.filesUnder(kb, ".csv")) {
            String text = Files.readString(f);
            for (String secret : List.of("hunter2", "jndisecret", "ctxsecret", "secret text", "SlJm1M6zmR")) {
                Check.that(!text.contains(secret), f.getFileName() + " does not hold " + secret);
            }
        }
    }

    // ---- Story 2.2 ----

    public void testMappingTables() throws Exception {
        Path kb = fixture();
        String m = F + "odi_mapping::HR.Jobs.Load W_JOB_D";
        InfaExtractTest.byId(kb, "odi_mappings", m);
        for (String t : List.of("odi_components", "odi_connector_points", "odi_attributes", "odi_connections", "odi_expressions",
                "odi_expression_refs", "odi_map_properties", "odi_map_references", "odi_deploy_specs", "odi_exec_units", "odi_physical_nodes",
                "odi_physical_expressions")) {
            Check.that(InfaExtractTest.rows(kb, t).size() > 0, t + " has rows");
        }
        Check.equal("FILTER", cell(kb, "odi_components", F + "odi_component::HR.Jobs.Load W_JOB_D.FIL_ACTIVE", "type_name"), "a filter component");
        Check.equal(F + "odi_connector_point::HR.Jobs.Load W_JOB_D.FIL_ACTIVE.INPUT1",
                cell(kb, "odi_connections", F + "odi_connection::HR.Jobs.Load W_JOB_D.PER_JOBS\\.OUTPUT1_TO_FIL_ACTIVE\\.INPUT1", "i_end_map_cp_id"),
                "a connection's end");
        Check.equal(F + "odi_attribute::HR.Jobs.Load W_JOB_D.PER_JOBS.OUTPUT1.NAME",
                cell(kb, "odi_expression_refs", F + "odi_expression_ref::HR.Jobs.Load W_JOB_D.FIL_ACTIVE.FILTER_CONDITION.1.R0", "i_ref_map_attr_id"),
                "what an expression refers to");
        Check.equal(F + "odi_map_reference::HR.Jobs.Load W_JOB_D.3",
                cell(kb, "odi_physical_nodes", F + "odi_physical_node::HR.Jobs.Load W_JOB_D.Physical.TARGET_GROUP.EDW_UNIT.W_JOB_D", "i_tgt_comp_km_id"),
                "the knowledge module a physical node uses, through its map reference");
        Check.equal(F + "odi_knowledge_module::HR.IKM Custom Merge",
                cell(kb, "odi_map_references", F + "odi_map_reference::HR.Jobs.Load W_JOB_D.3", "ref_object_id"), "and that reference's knowledge module");
        Check.equal("", cell(kb, "odi_map_references", F + "odi_map_reference::HR.Jobs.Load W_JOB_D.4", "ref_object_id"),
                "a knowledge module not exported is not linked; its name stays in qualified_name");
        Check.equal(F + "odi_datastore::EDW.PER_JOBS", cell(kb, "odi_map_references", F + "odi_map_reference::HR.Jobs.Load W_JOB_D.1", "ref_object_id"),
                "a datastore by its qualified name");
    }

    public void testExpressionsAreKeptExactly() throws Exception {
        Path kb = fixture();
        Check.equal("   PER_JOBS.NAME IS NOT NULL", cell(kb, "odi_expressions", F + "odi_expression::HR.Jobs.Load W_JOB_D.FIL_ACTIVE.FILTER_CONDITION.1", "txt"),
                "a filter with leading spaces");
        Check.equal("-PER_JOBS.JOB_ID", cell(kb, "odi_expressions", F + "odi_expression::HR.Jobs.Load W_JOB_D.W_JOB_D.INPUT1.JOB_KEY.1", "txt"), "a leading minus");
        Check.equal("=CASE WHEN PER_JOBS.NAME IS NULL\n     THEN 'UNKNOWN'\n     ELSE UPPER(PER_JOBS.NAME) END  ",
                cell(kb, "odi_expressions", F + "odi_expression::HR.Jobs.Load W_JOB_D.W_JOB_D.INPUT1.JOB_NAME.1", "txt"),
                "a leading equals sign, several lines and trailing spaces");
        String raw = Files.readString(InfaExtractTest.fixture("odi-fixture").resolve("project.xml"));
        for (String[] e : InfaExtractTest.rows(kb, "odi_expressions")) {
            String txt = e[Arrays.asList(inf2py.in.kb.CsvReader.read(kb.resolve("odi_expressions.csv")).get(0)).indexOf("txt")];
            Check.that(raw.contains("<![CDATA[" + txt + "]]>"), "expression found verbatim in the source: " + txt);
        }
    }

    // ---- Story 2.3 ----

    public void testKnowledgeModulesProceduresAndTasks() throws Exception {
        Path kb = fixture();
        Check.equal("custom", cell(kb, "odi_knowledge_modules", F + "odi_knowledge_module::HR.IKM Custom Merge", "km_origin"), "IsSeeded 0");
        Check.equal("standard", cell(kb, "odi_knowledge_modules", F + "odi_knowledge_module::HR.LKM Shipped", "km_origin"), "IsSeeded 1");
        Check.equal("", cell(kb, "odi_knowledge_modules", F + "odi_knowledge_module::HR.CKM Unmarked", "km_origin"), "not said: empty");
        Check.equal("MERGE INTO <%=odiRef.getTable(\"L\",\"TARG_NAME\",\"A\")%> T\n  USING ...  ",
                cell(kb, "odi_tasks", F + "odi_task::HR.IKM Custom Merge.10", "def_text"), "task text exactly");
        Check.equal("Merge rows", cell(kb, "odi_tasks", F + "odi_task::HR.IKM Custom Merge.20", "sql_name"),
                "two tasks of one name are told apart by their order number");
        InfaExtractTest.byId(kb, "odi_options", F + "odi_option::HR.IKM Custom Merge.DELETE_ALL");
        InfaExtractTest.byId(kb, "odi_task_options", F + "odi_task_option::HR.IKM Custom Merge.10.DELETE_ALL");
        Check.equal("TRUNCATE TABLE STG_JOBS", cell(kb, "odi_tasks", F + "odi_task::HR.Jobs.Purge staging.10", "def_text"), "a procedure's task");
    }

    public void testPackagesScenariosAndLoadPlans() throws Exception {
        Path kb = fixture();
        String step = F + "odi_step::HR.Jobs.PKG_JOBS.";
        Check.equal("2", cell(kb, "odi_package_steps", step + "1", "ok_next_step"), "ok link");
        Check.equal("3", cell(kb, "odi_package_steps", step + "1", "ko_next_step"), "ko link");
        Check.equal(F + "odi_procedure::HR.Jobs.Purge staging", cell(kb, "odi_package_steps", step + "1", "i_trt_id"), "what step 1 runs");
        Check.equal(F + "odi_mapping::HR.Jobs.Load W_JOB_D", cell(kb, "odi_package_steps", step + "2", "i_mapping_id"), "what step 2 runs");
        String scen = F + "odi_scenario::_global.PKG_JOBS@001";
        Check.equal(F + "odi_package::HR.Jobs.PKG_JOBS", cell(kb, "odi_scenarios", scen, "i_package_id"), "a scenario named <name>@<version>, from its package");
        InfaExtractTest.byId(kb, "odi_scenario_steps", F + "odi_scenario_step::_global.PKG_JOBS@001.1");
        InfaExtractTest.byId(kb, "odi_scenario_tasks", F + "odi_scenario_task::_global.PKG_JOBS@001.1.1");
        String lp = F + "odi_load_plan_step::_global.LP_NIGHTLY.root_step.";
        Check.equal(scen, cell(kb, "odi_load_plan_steps", lp + "Run jobs", "scenario_id"), "a load plan step runs a scenario in the estate");
        Check.equal("", cell(kb, "odi_load_plan_steps", lp + "Run missing", "scenario_id"), "and one not in it");
        Check.equal(scen, cell(kb, "odi_load_plan_steps", lp + "Run jobs latest", "scenario_id"),
                "version -1 (the latest) runs the scenario when the estate holds one version of it");
        boolean reported = false;
        for (String[] e : InfaExtractTest.rows(kb, "errors")) {
            reported |= e[0].equals("unresolved_reference") && e[3].equals(lp + "Run missing") && e[4].contains("'NOT_THERE'");
        }
        Check.that(reported, "a load plan step whose scenario is not in the estate is an errors.csv row, not left silently empty");
    }

    /** D110: two repositories whose internal numbers clash; each reference is resolved without guessing. */
    public void testInternalNumbersAreResolvedPerFileAndByCrossReference() throws Exception {
        Path kb = extract(InfaExtractTest.fixture("odi-two-repos"), 3);
        String T = "odi-two-repos::";
        InfaExtractTest.byId(kb, "odi_mappings", T + "odi_mapping::HR.Jobs.Load A");
        InfaExtractTest.byId(kb, "odi_mappings", T + "odi_mapping::FIN.Ledger.Load B");
        String scen = T + "odi_scenario::_global.";
        Check.equal(T + "odi_mapping::HR.Jobs.Load A", cell(kb, "odi_scenarios", scen + "LOAD_A@001", "i_mapping_id"),
                "mapping 5 is two mappings here; the scenario file's cross-reference names Load A by global id");
        Check.equal("", cell(kb, "odi_scenarios", scen + "LOAD_C@001", "i_mapping_id"),
                "the cross-reference names a mapping not in the estate: not linked to another mapping 5");
        Check.equal("", cell(kb, "odi_scenarios", scen + "LOAD_X@001", "i_mapping_id"), "no cross-reference, two candidates: not linked");
        Check.equal("", cell(kb, "odi_scenarios", scen + "LOAD_GONE@001", "i_mapping_id"), "a mapping not exported at all");
        List<String> errors = new ArrayList<>();
        for (String[] e : InfaExtractTest.rows(kb, "errors")) {
            errors.add(e[1] + ": " + e[4]);
        }
        Check.equal(2, errors.size(), "the two unresolvable references are reported: " + errors);
        Check.that(errors.get(0).startsWith("scen-c.xml: the file's cross-reference says SnpMapping 5 is 'HR.Jobs.Load Z'"), errors.get(0));
        Check.that(errors.get(1).startsWith("scen-x.xml: 2 different SnpMapping objects have the number 5"), errors.get(1));
    }

    public void testGlobalObjectsUseGlobalParent() throws Exception {
        Path kb = fixture();
        InfaExtractTest.byId(kb, "odi_variables", F + "odi_variable::_global.LAST_RUN");
        InfaExtractTest.byId(kb, "odi_variables", F + "odi_variable::HR.BATCH_ID");
        InfaExtractTest.byId(kb, "odi_sequences", F + "odi_sequence::_global.SEQ_JOB_KEY");
        InfaExtractTest.byId(kb, "odi_user_functions", F + "odi_user_function::_global.NVL2_SAFE");
        Check.equal("NVL2($(1), $(2), $(3))", cell(kb, "odi_function_impls", F + "odi_function_impl::_global.NVL2_SAFE.GENERIC_SQL+ORACLE", "impl_text"),
                "an implementation is named by its technologies, and its text is inline");
    }

    /**
     * D127 and open points O30, O31, on a copy of the sample whose Load ACCOUNT_D has a Begin Mapping Command: the
     * command, each user function the export lacks, and each expression reference whose number leads to an
     * expression its name does not name are error rows.
     */
    public void testMappingCommandsMissingFunctionsAndMismatchedReferencesAreReported() throws Exception {
        Path estate = Paths2.temp("odi-cmd").resolve("odi-sample");
        Paths2.copyTree(Paths2.root().resolve("knowledge/raw-inputs/odi/odi-sample"), estate, p -> true);
        Path file = estate.resolve("project/EDW Loads/mapping/MAP_Load_ACCOUNT_D.xml");
        String xml = new String(java.nio.file.Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
        int at = xml.indexOf("<Field name=\"IOwnerMapProp\" type=\"com.sunopsis.sql.DbInt\"><![CDATA[997]]></Field>");
        String empty = "<Field name=\"Txt\" type=\"java.lang.String\">null</Field>";
        int txt = xml.indexOf(empty, at);
        Check.that(at > 0 && txt > at, "the Begin Mapping Command expression of the sample");
        xml = xml.substring(0, txt) + "<Field name=\"Txt\" type=\"java.lang.String\"><![CDATA[DELETE FROM EDW.ACCOUNT_D_LOG]]></Field>"
                + xml.substring(txt + empty.length());
        java.nio.file.Files.write(file, xml.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Path kb = extract(estate, 3);
        String M = "odi-sample::odi_expression::JUMP.EDW Loads.Load ACCOUNT_D.";
        List<String> prePost = new ArrayList<>();
        List<String> functions = new ArrayList<>();
        List<String> mismatched = new ArrayList<>();
        for (String[] e : InfaExtractTest.rows(kb, "errors")) {
            if (e[0].equals("sql_pre_post")) {
                prePost.add(e[3] + ": " + e[4]);
            }
            if (e[0].equals("lineage_break") && e[4].startsWith("the user function ") && e[3].contains("Load ACCOUNT_D.")) {
                functions.add(e[4].substring(0, e[4].indexOf(" the expression")));
            }
            if (e[0].equals("map_reference_mismatch") && e[3].contains("Load ACCOUNT_D.")) {
                mismatched.add(e[3].substring(e[3].lastIndexOf('.') + 1));
            }
        }
        Check.equal(List.of(M + "Physical.BEGIN_MAPPING_CMD.1: the Begin Mapping Command runs before the mapping's load: "
                + "`DELETE FROM EDW.ACCOUNT_D_LOG`; the as-is must describe it"), prePost, "only the command with text");
        Check.equal(List.of("the user function GET_BATCH_ID", "the user function GET_EXPIRATION_DATE", "the user function GET_CURRENT_IND"),
                functions, "each missing user function of Load ACCOUNT_D, once");
        Check.equal(List.of("43", "44", "45", "46", "47", "49", "53", "59", "61"), mismatched, "the references of O31");
        Check.equal("", cell(kb, "odi_map_references", "odi-sample::odi_map_reference::JUMP.EDW Loads.Load ACCOUNT_D.43", "ref_object_id"),
                "a mismatched reference is left unresolved");
    }

    public void testRerunIsByteIdentical() throws Exception {
        Path a = extract(Paths2.root().resolve("knowledge/raw-inputs/odi/odi-sample"), 3);
        Path b = extract(Paths2.root().resolve("knowledge/raw-inputs/odi/odi-sample"), 3);
        Check.equal(List.of(), ConfirmReport.compare(a, b), "two runs give byte-identical files");
    }
}
