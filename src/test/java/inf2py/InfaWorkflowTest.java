package inf2py;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Story 1.6: sessions, workflows, worklets, tasks, links and parameters, with credentials withheld (FR-1, FR-8). */
public final class InfaWorkflowTest {

    private static Path kb;
    private static final String W = "infa-workflow::";

    private static Path kb() throws Exception {
        if (kb == null) {
            kb = InfaExtractTest.extract(InfaExtractTest.fixture("infa-workflow"), 3);
        }
        return kb;
    }

    private static String cell(String table, String id, String column) throws Exception {
        String[] header = inf2py.in.kb.CsvReader.read(kb().resolve(table + ".csv")).get(0);
        for (int i = 0; i < header.length; i++) {
            if (header[i].equals(column)) {
                return InfaExtractTest.byId(kb(), table, id)[i];
            }
        }
        throw new AssertionError(table + " has no column " + column);
    }

    public void testTablesForSessionsWorkflowsAndParameters() throws Exception {
        for (String table : List.of("sessions", "session_instances", "session_extensions", "connection_references",
                "config_references", "session_configs", "attributes", "tasks", "task_values", "workflows", "worklets",
                "task_instances", "workflow_links", "workflow_variables", "schedulers", "schedules", "recurrences",
                "db_connections", "parameters")) {
            Check.that(InfaExtractTest.rows(kb(), table).size() > 0, table + " has rows");
        }
        SchemaCheck.check(kb());
    }

    public void testSessionOverridesAndConnections() throws Exception {
        String si = W + "attribute::F.s_m_LOAD_JOBS.SQ_PER_JOBS.";
        Check.equal("SELECT * FROM HR.PER_JOBS\nWHERE DATE_TO IS NULL", cell("attributes", si + "Sql Query", "value"), "session SQL override");
        Check.equal("  BUSINESS_GROUP_ID = $$BG_ID", cell("attributes", si + "Source Filter", "value"), "session source filter, leading spaces kept");
        Check.equal("HR_SRC", cell("connection_references", W + "connection_reference::F.s_m_LOAD_JOBS.SQ_PER_JOBS.READER.DB Connection",
                "connectionname"), "the reader's connection");
        Check.equal("$DBConnection_TGT", cell("connection_references", W + "connection_reference::F.s_m_LOAD_JOBS.W_JOB_D.WRITER.DB Connection",
                "variable"), "the writer's connection variable");
        Check.equal(W + "mapping::F.m_LOAD_JOBS", cell("sessions", W + "session::F.s_m_LOAD_JOBS", "mapping_id"), "the session's mapping");
        Check.equal("$PMRootDir/params/hr.prm", cell("attributes", W + "attribute::F.s_m_LOAD_JOBS.Parameter Filename", "value"), "parameter file name");
    }

    public void testWorkflowsLinksAndTaskInstances() throws Exception {
        String ti = W + "task_instance::F.wf_HR_NIGHTLY.";
        Check.equal(W + "session::F.s_m_LOAD_JOBS", cell("task_instances", ti + "s_m_LOAD_JOBS", "ref_object_id"), "reusable session");
        Check.equal(W + "worklet::F.wf_HR_NIGHTLY.wkl_CHECKS", cell("task_instances", ti + "wkl_CHECKS", "ref_object_id"), "non-reusable worklet");
        Check.equal(W + "task::F.cmd_ARCHIVE", cell("task_instances", ti + "cmd_ARCHIVE", "ref_object_id"), "reusable command task");
        Check.equal(W + "session::F.wf_HR_NIGHTLY.wkl_CHECKS.s_check", cell("task_instances", W + "task_instance::F.wf_HR_NIGHTLY.wkl_CHECKS.s_check",
                "ref_object_id"), "a session inside a worklet");
        Check.equal("", cell("task_instances", ti + "Start", "ref_object_id"), "a Start task refers to nothing, and is no error");
        Check.equal("$s_m_LOAD_JOBS.Status = SUCCEEDED AND $s_m_LOAD_JOBS.TgtSuccessRows > 0",
                cell("workflow_links", W + "workflow_link::F.wf_HR_NIGHTLY.s_m_LOAD_JOBS.wkl_CHECKS", "condition"), "link condition exactly");
        Check.equal("YES", cell("task_instances", ti + "s_m_LOAD_JOBS", "fail_parent_if_instance_fails"), "failure behaviour");
        Check.equal("mv /data/in/*.csv /data/archive/   ", cell("task_values", W + "value_pair::F.cmd_ARCHIVE.archive", "value"), "command kept exactly");
        Check.equal("CUSTOMIZED", cell("schedules", W + "schedule::F.wf_HR_NIGHTLY.Scheduler_nightly", "scheduletype"), "schedule");
        String errors = "";
        for (String[] row : InfaExtractTest.rows(kb(), "errors")) {
            errors += row[0] + " " + row[3] + " " + row[4] + "\n";
        }
        Check.contains(errors, "unresolved_reference " + ti + "s_missing the session 's_NOT_EXPORTED'", "a task instance running nothing");
        Check.contains(errors, "unresolved_reference " + W + "workflow_link::F.wf_HR_NIGHTLY.cmd_ARCHIVE.nowhere the task instance 'nowhere'",
                "a link to nothing");
        Check.that(!errors.contains(ti + "Start "), "no error for the Start task");
    }

    public void testParameterFilesKeptExactly() throws Exception {
        String g = W + "parameter::";
        Check.equal("2026-01-31", cell("parameters", g + "Global.$$LOAD_DATE", "value"), "a value");
        String s = g + "F\\.WF\\:wf_HR_NIGHTLY\\.ST\\:s_m_LOAD_JOBS.";
        Check.equal("keep   ", cell("parameters", s + "$$TRAILING", "value"), "trailing spaces kept, the CR of CR LF removed");
        Check.equal("a=b=c", cell("parameters", s + "$$WITH_EQUALS", "value"), "split at the first '=' only");
        Check.equal("F.WF:wf_HR_NIGHTLY.ST:s_m_LOAD_JOBS", cell("parameters", s + "$$BG_ID", "section"), "section text exact");
        Check.equal("8", cell("parameters", s + "$$BG_ID", "position"), "line number");
        Check.equal("parameters/hr.prm", cell("parameters", s + "$$BG_ID", "file"), "file");
        String unparsed = "";
        for (String[] row : InfaExtractTest.rows(kb(), "unparsed")) {
            unparsed += row[0] + " " + row[1] + " " + row[2] + " " + row[4] + "\n";
        }
        Check.contains(unparsed, "parameters/hr.prm [F.WF:wf_HR_NIGHTLY.ST:s_m_LOAD_JOBS] comment ; a comment", "a comment line");
        Check.contains(unparsed, "this line has no equals sign", "a line that is not name=value");
        String errors = String.join("\n", Files.readAllLines(kb().resolve("errors.csv")));
        Check.contains(errors, "parameter_outside_section", "a line before any section");
    }

    public void testCredentialsAreWithheldEverywhere() throws Exception {
        Check.equal("true", cell("parameters", W + "parameter::Global.$$DB_PASSWORD", "withheld"), "parameter file");
        Check.equal("", cell("parameters", W + "parameter::Global.$$DB_PASSWORD", "value"), "parameter file value empty");
        Check.equal("true", cell("attributes", W + "attribute::F.s_m_LOAD_JOBS.Target Password", "withheld"), "session attribute");
        Check.equal("true", cell("attributes", W + "attribute::F.HR_SRC.Connection Password", "withheld"), "connection attribute");
        Check.equal("true", cell("task_values", W + "value_pair::F.cmd_ARCHIVE.api_token", "withheld"), "command value named api_token");
        Check.equal("4096", cell("attributes", W + "attribute::F.HR_SRC.Packet Size", "value"), "an ordinary connection attribute kept");
        boolean passwordAttr = false;
        for (String[] row : InfaExtractTest.rows(kb(), "unparsed")) {
            if (row[1].endsWith("DBCONNECTION@PASSWORD")) {
                Check.equal("(withheld)", row[4], "a PASSWORD attribute is listed as not read, its value withheld");
                passwordAttr = true;
            }
        }
        Check.that(passwordAttr, "the DBCONNECTION PASSWORD attribute is reported as not read");
        for (Path f : Paths2.filesUnder(kb(), ".csv")) {
            String text = Files.readString(f);
            for (String secret : List.of("hunter2", "hunter3", "should-not-appear", "tok-123", "s3cr3t")) {
                Check.that(!text.contains(secret), f.getFileName() + " holds no credential (" + secret + ")");
            }
        }
    }

    /** Edge cases found by hand on 26 November: a byte-order mark, and a file that is not UTF-8. */
    public void testParameterFileWithByteOrderMarkOrLatin1() throws Exception {
        Path dir = Paths2.temp("prm");
        Path bom = dir.resolve("bom-estate");
        Files.createDirectories(bom.resolve("parameters"));
        Files.write(bom.resolve("parameters/a.prm"), new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, '[', 'G', ']', '\n', '$', '$', 'A', '=', '1', '\n'});
        Path out = InfaExtractTest.extract(bom, 0);
        Check.equal("G", InfaExtractTest.byId(out, "parameters", "bom-estate::parameter::G.$$A")[4], "the first heading is read despite the byte-order mark");
        Path latin = dir.resolve("latin-estate");
        Files.createDirectories(latin.resolve("parameters"));
        Files.write(latin.resolve("parameters/a.prm"), new byte[] {'[', 'G', ']', '\n', 'C', '=', 'K', (byte) 0xF6, 'l', 'n', '\n'});
        Path out2 = InfaExtractTest.extract(latin, 3);
        Check.equal("K\u00f6ln", InfaExtractTest.byId(out2, "parameters", "latin-estate::parameter::G.C")[6], "no byte lost");
        Check.equal("not_utf8", InfaExtractTest.rows(out2, "errors").get(0)[0], "and the encoding is flagged for a person");
    }
}
