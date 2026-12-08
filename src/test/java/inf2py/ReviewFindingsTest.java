package inf2py;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Regression tests for the independent review of Epic 1 (26 November 2026, findings 1 to 13 in the build
 * report). Each test builds the reviewer's input as a small estate and checks the fixed behaviour.
 */
public final class ReviewFindingsTest {

    private static final String HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<!DOCTYPE POWERMART SYSTEM \"powrmart.dtd\">\n"
            + "<POWERMART REPOSITORY_VERSION=\"1\">";

    private static Path estate(String name, String... files) throws Exception {
        Path dir = Paths2.temp("review").resolve(name);
        Files.createDirectories(dir);
        for (int i = 0; i < files.length; i += 2) {
            Path f = dir.resolve(files[i]);
            Files.createDirectories(f.getParent());
            Files.write(f, files[i + 1].getBytes(StandardCharsets.UTF_8));
        }
        return dir;
    }

    private static List<String> errors(Path kb) throws Exception {
        List<String> out = new ArrayList<>();
        for (String[] e : InfaExtractTest.rows(kb, "errors")) {
            out.add(e[0] + " " + e[3] + " " + e[4]);
        }
        return out;
    }

    private static List<String> lineage(Path kb) throws Exception {
        List<String> out = new ArrayList<>();
        for (String[] r : InfaExtractTest.rows(kb, "column_lineage")) {
            out.add(r[3].replaceAll("^[^:]*::", "") + " -> " + r[4].replaceAll("^[^:]*::", ""));
        }
        return out;
    }

    /** Finding 1: credential values on unread elements never reach unparsed.csv. */
    public void testNoCredentialInUnparsed() throws Exception {
        Path kb = InfaExtractTest.extract(estate("cred-leak", "a.xml", HEAD + "<REPOSITORY NAME=\"R\"><FOLDER NAME=\"F\">"
                + "<SOURCE NAME=\"S\" DBDNAME=\"D\"><METADATAEXTENSION NAME=\"db_password\" VALUE=\"hunter2\"/></SOURCE>"
                + "<SESSION NAME=\"s\" MAPPINGNAME=\"m\"><SESSIONCOMPONENT><ATTRIBUTE NAME=\"Password\" VALUE=\"s3cr3t\"/></SESSIONCOMPONENT></SESSION>"
                + "<DBCONNECTION NAME=\"C\"><PASSWORD>plaintextpw</PASSWORD></DBCONNECTION>"
                + "</FOLDER></REPOSITORY></POWERMART>"), 3);
        for (Path f : Paths2.filesUnder(kb, ".csv")) {
            String text = Files.readString(f);
            for (String secret : List.of("hunter2", "s3cr3t", "plaintextpw")) {
                Check.that(!text.contains(secret), f.getFileName() + " does not hold " + secret);
            }
        }
    }

    /** Finding 2: two repositories with one folder name are never merged. */
    public void testTwoRepositoriesAreNotMerged() throws Exception {
        String m = "<FOLDER NAME=\"F\"><MAPPING NAME=\"M\"><TRANSFORMATION NAME=\"EXP_%s\" TYPE=\"Expression\"/></MAPPING></FOLDER>";
        Path kb = InfaExtractTest.extract(estate("two-repos",
                "R1.xml", HEAD + "<REPOSITORY NAME=\"R1\">" + String.format(m, "R1") + "</REPOSITORY></POWERMART>",
                "R2.xml", HEAD + "<REPOSITORY NAME=\"R2\">" + String.format(m, "R2") + "</REPOSITORY></POWERMART>"), 3);
        Check.equal(2, InfaExtractTest.rows(kb, "folders").size(), "both folder rows are written");
        String all = String.join("\n", errors(kb));
        Check.contains(all, "duplicate_identifier two-repos::folder::F", "and the clash is reported");
        Check.contains(all, "duplicate_identifier two-repos::mapping::F.M", "for the mapping too");
    }

    private static final String MAPPLET_FOLDER = "<FOLDER NAME=\"F\">"
            + "<SOURCE NAME=\"S\" DBDNAME=\"D\"><SOURCEFIELD NAME=\"A\"/><SOURCEFIELD NAME=\"B\"/></SOURCE>"
            + "<TARGET NAME=\"T\"><TARGETFIELD NAME=\"C\"/></TARGET>"
            + "<MAPPLET NAME=\"MP\">"
            + "<TRANSFORMATION NAME=\"IN\" TYPE=\"Input Transformation\"><TRANSFORMFIELD NAME=\"X\" PORTTYPE=\"OUTPUT\"/></TRANSFORMATION>"
            + "<TRANSFORMATION NAME=\"OUT\" TYPE=\"Output Transformation\"><TRANSFORMFIELD NAME=\"Y\" PORTTYPE=\"INPUT\"/></TRANSFORMATION>"
            + "<INSTANCE NAME=\"IN\" TRANSFORMATION_NAME=\"IN\" TYPE=\"TRANSFORMATION\"/><INSTANCE NAME=\"OUT\" TRANSFORMATION_NAME=\"OUT\" TYPE=\"TRANSFORMATION\"/>"
            + "<CONNECTOR FROMINSTANCE=\"IN\" FROMFIELD=\"X\" TOINSTANCE=\"OUT\" TOFIELD=\"Y\"/></MAPPLET>"
            + "<MAPPING NAME=\"M\">"
            + "<TRANSFORMATION NAME=\"EXP\" TYPE=\"Expression\"><TRANSFORMFIELD NAME=\"Y1\" PORTTYPE=\"INPUT\"/><TRANSFORMFIELD NAME=\"Y2\" PORTTYPE=\"INPUT\"/>"
            + "<TRANSFORMFIELD NAME=\"O\" PORTTYPE=\"OUTPUT\" EXPRESSION=\"Y1||Y2\"/></TRANSFORMATION>"
            + "<INSTANCE NAME=\"S\" TRANSFORMATION_NAME=\"S\" TYPE=\"SOURCE\" DBDNAME=\"D\"/><INSTANCE NAME=\"M1\" TRANSFORMATION_NAME=\"MP\" TYPE=\"MAPPLET\"/>"
            + "<INSTANCE NAME=\"M2\" TRANSFORMATION_NAME=\"MP\" TYPE=\"MAPPLET\"/><INSTANCE NAME=\"EXP\" TRANSFORMATION_NAME=\"EXP\" TYPE=\"TRANSFORMATION\"/>"
            + "<INSTANCE NAME=\"T\" TRANSFORMATION_NAME=\"T\" TYPE=\"TARGET\"/>"
            + "<CONNECTOR FROMINSTANCE=\"S\" FROMFIELD=\"A\" TOINSTANCE=\"M1\" TOFIELD=\"X\"/><CONNECTOR FROMINSTANCE=\"S\" FROMFIELD=\"B\" TOINSTANCE=\"M2\" TOFIELD=\"X\"/>"
            + "<CONNECTOR FROMINSTANCE=\"M1\" FROMFIELD=\"Y\" TOINSTANCE=\"EXP\" TOFIELD=\"Y1\"/><CONNECTOR FROMINSTANCE=\"M2\" FROMFIELD=\"Y\" TOINSTANCE=\"EXP\" TOFIELD=\"Y2\"/>"
            + "<CONNECTOR FROMINSTANCE=\"EXP\" FROMFIELD=\"O\" TOINSTANCE=\"T\" TOFIELD=\"C\"/></MAPPING></FOLDER>";

    /** Finding 3: a second instance of the same mapplet is followed too. */
    public void testTwoInstancesOfOneMapplet() throws Exception {
        Path kb = InfaExtractTest.extract(estate("mplt-twice", "a.xml", HEAD + "<REPOSITORY NAME=\"R\">" + MAPPLET_FOLDER
                + "</REPOSITORY></POWERMART>"), 0);
        String all = String.join("\n", lineage(kb));
        Check.contains(all, "source_field::F.D.S.A -> port::F.MP.IN.X", "the path through M1 reaches S.A");
        Check.contains(all, "source_field::F.D.S.B -> port::F.MP.IN.X", "the path through M2 reaches S.B");
    }

    /** Finding 4: two ports fed by one upstream port each get their row. */
    public void testDiamondKeepsBothEdges() throws Exception {
        Path kb = InfaExtractTest.extract(estate("diamond", "a.xml", HEAD + "<REPOSITORY NAME=\"R\"><FOLDER NAME=\"F\">"
                + "<SOURCE NAME=\"S\" DBDNAME=\"D\"><SOURCEFIELD NAME=\"A\"/></SOURCE><TARGET NAME=\"T\"><TARGETFIELD NAME=\"C\"/></TARGET>"
                + "<MAPPING NAME=\"M\"><TRANSFORMATION NAME=\"EXP\" TYPE=\"Expression\"><TRANSFORMFIELD NAME=\"Y1\" PORTTYPE=\"INPUT\"/>"
                + "<TRANSFORMFIELD NAME=\"Y2\" PORTTYPE=\"INPUT\"/><TRANSFORMFIELD NAME=\"O\" PORTTYPE=\"OUTPUT\" EXPRESSION=\"Y1+Y2\"/></TRANSFORMATION>"
                + "<INSTANCE NAME=\"S\" TRANSFORMATION_NAME=\"S\" TYPE=\"SOURCE\" DBDNAME=\"D\"/><INSTANCE NAME=\"EXP\" TRANSFORMATION_NAME=\"EXP\" TYPE=\"TRANSFORMATION\"/>"
                + "<INSTANCE NAME=\"T\" TRANSFORMATION_NAME=\"T\" TYPE=\"TARGET\"/>"
                + "<CONNECTOR FROMINSTANCE=\"S\" FROMFIELD=\"A\" TOINSTANCE=\"EXP\" TOFIELD=\"Y1\"/><CONNECTOR FROMINSTANCE=\"S\" FROMFIELD=\"A\" TOINSTANCE=\"EXP\" TOFIELD=\"Y2\"/>"
                + "<CONNECTOR FROMINSTANCE=\"EXP\" FROMFIELD=\"O\" TOINSTANCE=\"T\" TOFIELD=\"C\"/></MAPPING></FOLDER></REPOSITORY></POWERMART>"), 0);
        List<String> rows = lineage(kb);
        Check.that(rows.contains("source_field::F.D.S.A -> port::F.M.EXP.Y1"), "S.A feeds Y1: " + rows);
        Check.that(rows.contains("source_field::F.D.S.A -> port::F.M.EXP.Y2"), "S.A feeds Y2: " + rows);
    }

    /** Finding 5: an undeclared entity is reported, not silently dropped. */
    public void testUndeclaredEntityIsReported() throws Exception {
        Path kb = InfaExtractTest.extract(estate("ent", "a.xml", HEAD + "<REPOSITORY NAME=\"R\"><FOLDER NAME=\"F\">"
                + "<MAPPING NAME=\"M\" DESCRIPTION=\"a&undeclared;b\"/></FOLDER></REPOSITORY></POWERMART>"), 3);
        Check.contains(String.join("\n", errors(kb)), "xml_problem", "the parser's complaint becomes an error row");
    }

    /** Finding 6: a GLOBAL shortcut never links to a local object of the same name. */
    public void testGlobalShortcutIsNotLinkedLocally() throws Exception {
        Path kb = InfaExtractTest.extract(estate("global-sc", "a.xml", HEAD + "<REPOSITORY NAME=\"LOCAL_REPO\">"
                + "<FOLDER NAME=\"SHARED_F\"><TARGET NAME=\"T\"/></FOLDER><FOLDER NAME=\"G\">"
                + "<SHORTCUT NAME=\"sc\" OBJECTTYPE=\"TARGET\" FOLDERNAME=\"SHARED_F\" REFOBJECTNAME=\"T\" REFERENCETYPE=\"GLOBAL\" REPOSITORYNAME=\"GLOBAL_REPO\"/>"
                + "</FOLDER></REPOSITORY></POWERMART>"), 3);
        String[] sc = InfaExtractTest.byId(kb, "shortcuts", "global-sc::shortcut::G.sc");
        Check.equal("", sc[sc.length - 1], "not linked");
        Check.contains(String.join("\n", errors(kb)), "unresolved_reference global-sc::shortcut::G.sc a GLOBAL shortcut", "reported");
    }

    /** Findings 7 and 8: a :LKP. call never reaches another folder; an undeclared $$ name is a break. */
    public void testLookupCallAndUndeclaredParameter() throws Exception {
        Path kb = InfaExtractTest.extract(estate("calls", "a.xml", HEAD + "<REPOSITORY NAME=\"R\">"
                + "<FOLDER NAME=\"OTHER\"><TRANSFORMATION NAME=\"LKP_Z\" TYPE=\"Lookup Procedure\" REUSABLE=\"YES\"/></FOLDER>"
                + "<FOLDER NAME=\"F\"><TARGET NAME=\"T\"><TARGETFIELD NAME=\"C\"/><TARGETFIELD NAME=\"D\"/></TARGET><MAPPING NAME=\"M\">"
                + "<TRANSFORMATION NAME=\"EXP\" TYPE=\"Expression\"><TRANSFORMFIELD NAME=\"O\" PORTTYPE=\"OUTPUT\" EXPRESSION=\":LKP.lkp_Z(1)\"/>"
                + "<TRANSFORMFIELD NAME=\"P\" PORTTYPE=\"OUTPUT\" EXPRESSION=\"$$UNDECLARED\"/></TRANSFORMATION>"
                + "<INSTANCE NAME=\"EXP\" TRANSFORMATION_NAME=\"EXP\" TYPE=\"TRANSFORMATION\"/><INSTANCE NAME=\"T\" TRANSFORMATION_NAME=\"T\" TYPE=\"TARGET\"/>"
                + "<CONNECTOR FROMINSTANCE=\"EXP\" FROMFIELD=\"O\" TOINSTANCE=\"T\" TOFIELD=\"C\"/><CONNECTOR FROMINSTANCE=\"EXP\" FROMFIELD=\"P\" TOINSTANCE=\"T\" TOFIELD=\"D\"/>"
                + "</MAPPING></FOLDER></REPOSITORY></POWERMART>"), 3);
        String rows = String.join("\n", lineage(kb));
        Check.that(!rows.contains("OTHER.LKP_Z"), "the lookup in another folder is not used: " + rows);
        String all = String.join("\n", errors(kb));
        Check.contains(all, "lineage_break calls::port::F.M.EXP.O the expression calls :LKP.lkp_Z", "the call is a break");
        Check.contains(all, "lineage_break calls::port::F.M.EXP.P the expression uses $$UNDECLARED", "the undeclared name is a break");
    }

    /** Finding 9: a cipher-text value is withheld, in a parameter file and in a name/value pair. */
    public void testCipherTextIsWithheld() throws Exception {
        Path kb = InfaExtractTest.extract(estate("cipher", "parameters/p.prm", "[Global]\n$DBConn_Enc=AQAAANCMnd8BFdERjHoAwE9xQ2ZkP\n$$PLAIN=ORACLE_PROD\n",
                "a.xml", HEAD + "<REPOSITORY NAME=\"R\"><FOLDER NAME=\"F\"><SESSION NAME=\"s\" MAPPINGNAME=\"m\">"
                        + "<ATTRIBUTE NAME=\"Connection String\" VALUE=\"Zm9vYmFyQmF6UXV4MTIzNDU2Nzg5\"/></SESSION></FOLDER></REPOSITORY></POWERMART>"), 3);
        String[] p = InfaExtractTest.byId(kb, "parameters", "cipher::parameter::Global.$DBConn_Enc");
        Check.equal("", p[6], "parameter value withheld");
        Check.equal("true", p[7], "flagged");
        Check.equal("ORACLE_PROD", InfaExtractTest.byId(kb, "parameters", "cipher::parameter::Global.$$PLAIN")[6], "a plain value kept");
        String[] a = InfaExtractTest.byId(kb, "attributes", "cipher::attribute::F.s.Connection String");
        Check.equal("", a[4], "attribute value withheld");
    }

    /** Finding 10: an output folder inside the estate is refused. */
    public void testOutputInsideEstateIsRefused() throws Exception {
        Path e = estate("inside", "a.xml", HEAD + "<REPOSITORY NAME=\"R\"/></POWERMART>");
        Check.equal(2, Paths2.jar("inf2py-infa", Paths2.root(), "extract", e.toString(), "--out", e.resolve("kb").toString()).exit, "refused");
        Check.that(!Files.exists(e.resolve("kb")), "nothing written");
    }

    /** Finding 12: the whitespace scan reads the file in its own encoding. */
    public void testNormalisedWhitespaceInUtf16() throws Exception {
        Path dir = Paths2.temp("review").resolve("utf16");
        Files.createDirectories(dir);
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-16\"?>\n<POWERMART><REPOSITORY NAME=\"R\"><FOLDER NAME=\"F\" DESCRIPTION=\"two\nlines\"/></REPOSITORY></POWERMART>";
        Files.write(dir.resolve("a.xml"), xml.getBytes(StandardCharsets.UTF_16));
        Path kb = InfaExtractTest.extract(dir, 3);
        Check.contains(String.join("\n", errors(kb)), "normalised_whitespace", "found in a UTF-16 file");
    }

    /** Finding 13: coverage names the right table for port properties. */
    public void testCoverageSplitsTableAttributesByParent() throws Exception {
        Path kb = InfaSharedLayerTest.kb("infa-mapping", 3);
        boolean transformation = false;
        for (String[] row : InfaExtractTest.rows(kb, "coverage")) {
            if (row[0].equals("TABLEATTRIBUTE under TRANSFORMATION")) {
                Check.equal("transformation_attributes", row[1], "transformation properties");
                transformation = true;
            }
            if (row[0].equals("TABLEATTRIBUTE under TRANSFORMFIELD")) {
                Check.equal("port_table_attributes", row[1], "port properties");
            }
        }
        Check.that(transformation, "split by parent");
    }
}
