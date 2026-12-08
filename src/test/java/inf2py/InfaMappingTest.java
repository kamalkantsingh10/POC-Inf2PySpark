package inf2py;

import java.nio.file.Path;
import java.util.List;

/** Story 1.5: mappings, mapplets, instances, transformations, ports and connectors, with exact text (FR-1, FR-3). */
public final class InfaMappingTest {

    private static Path kb;

    private static Path kb() throws Exception {
        if (kb == null) {
            kb = InfaExtractTest.extract(InfaExtractTest.fixture("infa-mapping"), 3);
        }
        return kb;
    }

    private static String cell(String table, String id, String column) throws Exception {
        List<String[]> all = inf2py.in.kb.CsvReader.read(kb().resolve(table + ".csv"));
        String[] header = all.get(0);
        int c = -1;
        for (int i = 0; i < header.length; i++) {
            if (header[i].equals(column)) {
                c = i;
            }
        }
        Check.that(c >= 0, table + " has column " + column);
        return InfaExtractTest.byId(kb(), table, id)[c];
    }

    private static final String M = "infa-mapping::";

    public void testTablesForEveryMappingObject() throws Exception {
        for (String table : List.of("mappings", "mapplets", "instances", "instance_sources", "transformations",
                "transformation_attributes", "ports", "transformation_groups", "connectors", "target_load_orders",
                "mapping_variables")) {
            Check.that(InfaExtractTest.rows(kb(), table).size() > 0, table + " has rows");
        }
        SchemaCheck.check(kb());
    }

    public void testExpressionsAreKeptExactly() throws Exception {
        String p = M + "port::F.m_LOAD_JOBS.EXP_DERIVE.";
        Check.equal("   NAME", cell("ports", p + "v_LEADING", "expression"), "leading spaces kept");
        Check.equal("-JOB_ID", cell("ports", p + "v_MINUS", "expression"), "a leading minus kept");
        Check.equal("=NAME", cell("ports", p + "v_EQUALS", "expression"), "a leading equals sign kept");
        Check.equal("IIF(ISNULL(NAME),\r\n    'UNKNOWN',  -- no name\r\n    NAME )  ",
                cell("ports", p + "o_JOB_NAME", "expression"), "several lines, inner spaces, a comment and trailing spaces kept");
        String t = M + "transformation_attribute::F.m_LOAD_JOBS.";
        Check.equal("SELECT JOB_ID,\r\n       NAME\r\nFROM HR.PER_JOBS\r\nWHERE  DATE_TO IS NULL",
                cell("transformation_attributes", t + "SQ_PER_JOBS.Sql Query", "value"), "a SQL override over several lines");
        Check.equal("   PER_JOBS.BUSINESS_GROUP_ID = 81", cell("transformation_attributes", t + "SQ_PER_JOBS.Source Filter", "value"),
                "a source filter with leading spaces");
        Check.equal("NOT ISNULL(JOB_ID)", cell("transformation_attributes", t + "FIL_ACTIVE.Filter Condition", "value"), "filter");
        Check.equal("JOB_ID = IN_JOB_ID", cell("transformation_attributes", t + "LKP_GRADE.Lookup condition", "value"), "lookup condition");
        Check.equal("SELECT JOB_ID, NAME AS GRADE_NAME FROM HR.PER_GRADES --current only",
                cell("transformation_attributes", t + "LKP_GRADE.Lookup Sql Override", "value"), "lookup SQL override");
        Check.equal("IIF(JOB_ID > 0, DD_INSERT, DD_REJECT)",
                cell("transformation_attributes", t + "UPD_INSERT.Update Strategy Expression", "value"), "update strategy");
        Check.equal("JOB_ID > 1000", cell("transformation_groups", M + "transformation_group::F.m_LOAD_JOBS.RTR_SPLIT.BIG", "expression"),
                "router group condition");
        Check.equal("JOB_ID", cell("ports", M + "port::F.m_LOAD_JOBS.RTR_SPLIT.JOB_ID1", "ref_field"), "router output port's input");
    }

    /** Compare with the raw file: every expression attribute in the source, decoded, equals its cell. */
    public void testEveryExpressionEqualsTheSource() throws Exception {
        String raw = java.nio.file.Files.readString(InfaExtractTest.fixture("infa-mapping").resolve("M_TEXT.xml"));
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("EXPRESSION=\"([^\"]*)\" NAME=\"([^\"]*)\"|NAME=\"([^\"]*)\"[^>]*EXPRESSION=\"([^\"]*)\"").matcher(raw);
        int checked = 0;
        for (String[] row : InfaExtractTest.rows(kb(), "ports")) {
            String expression = row[8];
            if (expression.isEmpty()) {
                continue;
            }
            String encoded = expression.replace("&", "&amp;").replace(">", "&gt;").replace("\r", "&#xD;").replace("\n", "&#xA;");
            Check.that(raw.contains("EXPRESSION=\"" + encoded + "\""), "port " + row[0] + ": expression found verbatim in the source");
            checked++;
        }
        Check.equal(7, checked, "every non-empty port expression of the fixture checked");
        Check.that(m.find(), "the source has expressions");
    }

    public void testUnknownTransformationTypeIsWrittenAndItsContentReported() throws Exception {
        Check.equal("Java", cell("transformations", M + "transformation::F.m_LOAD_JOBS.JTX_CUSTOM", "type"), "the row is written with its type");
        String unparsed = "";
        for (String[] row : InfaExtractTest.rows(kb(), "unparsed")) {
            unparsed += row[1] + " " + row[2] + "\n";
        }
        Check.contains(unparsed, "TRANSFORMATION/INITPROP element", "its unknown child element is reported");
        Check.contains(unparsed, "TRANSFORMATION@TEMPLATEID attribute", "its unknown attribute is reported");
    }

    public void testInstancesResolveToTheObjectsTheyUse() throws Exception {
        String i = M + "instance::F.m_LOAD_JOBS.";
        Check.equal(M + "source::F.HR_ORA.PER_JOBS", cell("instances", i + "PER_JOBS", "ref_object_id"), "a source");
        Check.equal(M + "transformation::F.m_LOAD_JOBS.SQ_PER_JOBS", cell("instances", i + "SQ_PER_JOBS", "ref_object_id"), "a local transformation");
        Check.equal(M + "transformation::F.EXP_REUSABLE_TRIM", cell("instances", i + "EXP_TRIM1", "ref_object_id"), "a reusable transformation");
        Check.equal(M + "mapplet::F.mplt_CLEAN", cell("instances", i + "mplt_CLEAN1", "ref_object_id"), "a mapplet");
        Check.equal(M + "target::F.W_JOB_D", cell("instances", i + "W_JOB_D", "ref_object_id"), "a target");
        Check.equal(M + "transformation::F.mplt_CLEAN.EXP_UPPER", cell("instances", M + "instance::F.mplt_CLEAN.EXP_UPPER", "ref_object_id"),
                "an instance inside a mapplet");
        Check.equal(M + "instance::F.m_LOAD_JOBS.SQ_PER_JOBS", cell("instance_sources", M + "instance_source::F.m_LOAD_JOBS.SQ_PER_JOBS.PER_JOBS", "parent_id"),
                "the Source Qualifier's associated source");
        String errors = "";
        for (String[] row : InfaExtractTest.rows(kb(), "errors")) {
            errors += row[0] + " " + row[3] + " " + row[4] + "\n";
        }
        Check.contains(errors, "unresolved_reference " + i + "GHOST the transformation 'EXP_NOT_THERE'", "an instance using nothing");
        Check.contains(errors, "unresolved_reference " + M + "connector::F.m_LOAD_JOBS.NOWHERE.X.W_JOB_D.JOB_KEY the instance 'NOWHERE'",
                "a connector from an instance that does not exist");
    }

    public void testExportOrderIsKeptInPosition() throws Exception {
        String p = M + "port::F.m_LOAD_JOBS.EXP_DERIVE.";
        Check.equal("1", cell("ports", p + "JOB_ID", "position"), "first port");
        Check.equal("6", cell("ports", p + "o_JOB_NAME", "position"), "sixth port, after the variable ports it may use");
    }

    public void testCredentialNamedParameterIsWithheld() throws Exception {
        String v = M + "mapping_variable::F.m_LOAD_JOBS.";
        Check.equal("", cell("mapping_variables", v + "$$DB_PASSWORD", "defaultvalue"), "value withheld");
        Check.equal("true", cell("mapping_variables", v + "$$DB_PASSWORD", "withheld"), "withheld flag");
        Check.equal("01/01/2000 00:00:00", cell("mapping_variables", v + "$$LAST_RUN", "defaultvalue"), "an ordinary default kept");
        Check.that(!java.nio.file.Files.readString(kb().resolve("mapping_variables.csv")).contains("s3cr3t"), "the secret is nowhere in the table");
        for (Path f : Paths2.filesUnder(kb(), ".csv")) {
            Check.that(!java.nio.file.Files.readString(f).contains("s3cr3t"), f.getFileName() + " does not hold the secret");
        }
    }
}
