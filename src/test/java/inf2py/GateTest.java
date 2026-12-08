package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Stories 3.3, 3.4 and 3.6: assemble-doc, gate and gate --check, the reviewed status and audit (AD-14, AD-19). */
public final class GateTest {

    static Paths2.Run common(String... args) throws Exception {
        return Paths2.jar("inf2py-common", Paths2.root(), args);
    }

    static void write(Path file, String text) throws Exception {
        Files.createDirectories(file.getParent());
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    static final String QUESTION = "### Q1. Supply m_FACT_INVOICE, or leave it out?\nWhy it matters: its target cannot be described.\n"
            + "How to get the answer: ask the PowerCenter team.\nAnswer:\n";

    /** A group folder with a step-1 slice of m_DIM_CUSTOMER and a groups document citing it. */
    static Path stepOneGroup(String name) throws Exception {
        Path g = SliceTest.group("infa-sample", name, SliceTest.DIM);
        Check.equal(0, SliceTest.slice("inf2py-infa", SliceTest.infaKb(), g, "--step", "1").exit, "slice 1");
        write(g.resolve("parts/groups/001.md"), "# Groups\n\nThe group is m_DIM_CUSTOMER [kb:" + SliceTest.DIM + "].\n");
        return g;
    }

    // ---- Story 3.3 ---------------------------------------------------------------------------------------------

    public void testAssembleJoinsPartsInOrderWithTheStatusLine() throws Exception {
        Path g = stepOneGroup("assemble");
        write(g.resolve("parts/groups/002.md"), "## Second\r\ntext with a Windows line end\r\n");
        write(g.resolve("parts/groups/010.md"), "## Third\nno final line end");
        write(g.resolve("parts/groups/notes.txt"), "not a part");
        Paths2.Run run = common("assemble-doc", g.resolve("groups.md").toString());
        Check.equal(0, run.exit, "assemble-doc: " + run.out + run.err);
        String doc = Files.readString(g.resolve("groups.md"));
        Check.equal("Status: draft, not reviewed\n\n# Groups\n\nThe group is m_DIM_CUSTOMER [kb:" + SliceTest.DIM + "].\n"
                + "## Second\ntext with a Windows line end\n## Third\nno final line end\n", doc, "parts in name order, \\n only");
        byte[] first = Files.readAllBytes(g.resolve("groups.md"));
        Check.equal(0, common("assemble-doc", g.resolve("groups.md").toString()).exit, "again");
        Check.that(java.util.Arrays.equals(first, Files.readAllBytes(g.resolve("groups.md"))), "same bytes when run again");
        Check.equal(2, common("assemble-doc", g.resolve("nothing.md").toString()).exit, "no parts is a usage error");
    }

    public void testMalformedQuestionsAreReported() throws Exception {
        Path g = stepOneGroup("malformed");
        write(g.resolve("parts/groups/002.md"), "## Open questions\n\n### Q1. First?\nWhy it matters: x\nAnswer:\n\n"
                + "### Q1. Again one?\nWhy it matters: y\nHow to get the answer: z\nAnswer:\n### Q 3 bad heading\n");
        Paths2.Run run = common("assemble-doc", g.resolve("groups.md").toString());
        Check.equal(3, run.exit, "malformed questions give exit code 3");
        Check.contains(run.out, "Q1 needs a line starting 'How to get the answer:'", "a missing line");
        Check.contains(run.out, "Q1 is numbered twice", "a repeated number");
        Check.contains(run.out, "a question heading must be '### Q<n>. <question>'", "a bad heading");
    }

    public void testATypedAnswerIsNeverOverwritten() throws Exception {
        Path g = stepOneGroup("typed");
        write(g.resolve("parts/groups/002.md"), "## Open questions\n\n" + QUESTION);
        Check.equal(0, common("assemble-doc", g.resolve("groups.md").toString()).exit, "first assembly");
        String typed = Files.readString(g.resolve("groups.md")).replace("Answer:\n", "Answer: leave it out of the group\n");
        write(g.resolve("groups.md"), typed);
        Paths2.Run run = common("assemble-doc", g.resolve("groups.md").toString());
        Check.equal(3, run.exit, "a typed answer not in the answers file stops the rewrite");
        Check.contains(run.out, "Q1. Supply m_FACT_INVOICE", "the question is printed");
        Check.equal(typed, Files.readString(g.resolve("groups.md")), "the document is left as it was");
        write(Paths2.groupInputs(g).resolve("answers/groups.answers.md"), "### Q1\nleave it out of the group\n");
        Check.equal(0, common("assemble-doc", g.resolve("groups.md").toString()).exit, "once recorded, it is rewritten");
        Check.contains(Files.readString(g.resolve("groups.md")), "Answer:\n", "the answer now lives in the answers file");
    }

    // ---- Story 3.4 ---------------------------------------------------------------------------------------------

    public void testGatePassesWritesARecordAndCheckFindsOnlyChangesInScope() throws Exception {
        Path g = stepOneGroup("record");
        Paths2.Run run = common("gate", "1", g.toString(), "--date", "2026-11-27");
        Check.equal(0, run.exit, "gate 1 passes: " + run.out);
        List<String[]> findings = CsvReader.read(g.resolve("checks/gate-1.csv"));
        Check.equal(List.of("finding_id", "check", "file", "row_id", "message"), List.of(findings.get(0)), "gate-1.csv columns");
        Check.equal(1, findings.size(), "no findings");
        List<String[]> record = CsvReader.read(g.resolve("checks/gate-1.record.csv"));
        Check.equal(List.of("file", "sha256"), List.of(record.get(0)), "record columns");
        List<String> files = new java.util.ArrayList<>();
        for (String[] r : record.subList(1, record.size())) {
            files.add(r[0]);
        }
        Check.that(files.contains("data/group.csv") && files.contains("parts/groups/001.md") && files.contains("slice/1/objects.csv"), "scope: " + files);
        Check.that(!files.contains("slice/1/manifest.csv"), "the slice manifest is not in scope");
        Check.that(!files.contains("checks/gate-1.csv"), "the gate's own files are not in scope");
        String hash = CsvReader.read(g.resolve("checks/gate-1.record-info.csv")).get(1)[2];

        Check.equal(0, common("gate", "1", g.toString(), "--date", "2026-12-31").exit, "gated again another day");
        Check.equal(hash, CsvReader.read(g.resolve("checks/gate-1.record-info.csv")).get(1)[2], "same record hash on another day");
        Check.equal("2026-12-31", CsvReader.read(g.resolve("checks/gate-1.record-info.csv")).get(1)[1], "gated_on is the new day");

        Check.equal(0, common("gate", "--check", "1", g.toString()).exit, "--check on unchanged files");
        write(g.resolve("progress.csv"), "\"unit_id\"\n\"0001\"\n");
        write(g.resolve("groups.md"), "assembled document, out of scope\n");
        Check.equal(0, common("gate", "--check", "1", g.toString()).exit, "a change out of scope is not detected");
        write(g.resolve("parts/groups/001.md"), "# Groups\n\nchanged [kb:" + SliceTest.DIM + "]\n");
        Paths2.Run changed = common("gate", "--check", "1", g.toString());
        Check.equal(3, changed.exit, "a change in scope is detected");
        Check.contains(changed.out, "changed since gated: parts/groups/001.md", "it names the changed file");
        Files.delete(g.resolve("checks/gate-1.record.csv"));
        Check.contains(common("gate", "--check", "1", g.toString()).out, "not gated", "a missing record");
    }

    public void testOpenQuestionsAndCitationsStopTheGate() throws Exception {
        Path g = stepOneGroup("questions");
        write(g.resolve("parts/groups/002.md"), "## Open questions\n\n" + QUESTION);
        Check.equal(3, common("gate", "1", g.toString()).exit, "an open question stops the gate");
        Check.contains(Files.readString(g.resolve("checks/gate-1.csv")), "open_question", "reported as open_question");
        Check.that(!Files.exists(g.resolve("checks/gate-1.record.csv")), "no record while a question is open");
        write(Paths2.groupInputs(g).resolve("answers/groups.answers.md"), "### Q1\nleave it out\n");
        Check.contains(common("gate", "1", g.toString()).out, "answer_not_used", "an answer neither cited nor 'No change:'");
        write(g.resolve("parts/groups/003.md"), "No change: Q1\n");
        Check.equal(0, common("gate", "1", g.toString()).exit, "passes once the answer is accounted for");

        write(g.resolve("parts/groups/004.md"), "More: [kb:infa-sample::mapping::NOPE] [supplied:invoice.xml] [answer:groups#Q9] [map:x]\n");
        Paths2.Run bad = common("gate", "1", g.toString());
        Check.equal(3, bad.exit, "bad citations stop the gate");
        Check.contains(bad.out, "names no row of slice/1/", "[kb:] that resolves to nothing");
        Check.contains(bad.out, "names no file under inputs/supplied/", "[supplied:] with no file");
        Check.contains(bad.out, "does not hold", "[answer:] with no answer");
        Check.contains(bad.out, "checked from step 4 on", "[map:] before step 4");
        Check.that(!Files.exists(g.resolve("checks/gate-1.record.csv")), "a failing gate removes the earlier record");
        write(Paths2.groupInputs(g).resolve("supplied/invoice.xml"), "<x/>");
        write(g.resolve("parts/groups/004.md"), "More: [supplied:invoice.xml]\n");
        Check.equal(0, common("gate", "1", g.toString()).exit, "a supplied file that exists");
        boolean inScope = false;
        for (String[] r : CsvReader.read(g.resolve("checks/gate-1.record.csv"))) {
            inScope |= r[0].equals("inputs/supplied/invoice.xml");
        }
        Check.that(inScope, "a cited supplied file is in the fingerprint scope");
    }

    public void testGateOneStopsOnADependencyTheExportLacks() throws Exception {
        Path g = SliceTest.group("odi-sample", "account-d", SliceTest.ACCOUNT_D);
        Check.equal(0, SliceTest.slice("inf2py-odi", OdiExtractTest.sample(), g, "--step", "1").exit, "odi slice 1");
        write(g.resolve("parts/groups/001.md"), "# Group\n\nLoad ACCOUNT_D [kb:" + SliceTest.ACCOUNT_D + "].\n");
        Paths2.Run run = common("gate", "1", g.toString());
        Check.equal(3, run.exit, "the missing sequence stops gate 1");
        Check.contains(run.out, "dependency_not_exported", "named as a dependency the export lacks");
        String ref = "odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1.ACCOUNT_KEY.1.R0";
        String functions = "";
        for (String c : List.of("BATCH_ID", "EXPIRATION_DATE", "IS_CURRENT")) {
            functions += "[kb:odi-sample::odi_expression_ref::JUMP.EDW Loads.Load ACCOUNT_D.ACCOUNT_D.OUTPUT1." + c + ".1.R0] ";
        }
        Check.contains(run.out, "the user function GET_BATCH_ID", "a user function the export lacks stops gate 1 too (O30)");
        write(g.resolve("parts/groups/002.md"), "## Open questions\n\n### Q1. What is the sequence :JUMP.ACCOUNT_KEY?\n"
                + "Why it matters: ACCOUNT_KEY is filled by it [kb:" + ref + "].\nHow to get the answer: export the sequence.\nAnswer:\n\n"
                + "### Q2. What do the user functions GET_BATCH_ID, GET_EXPIRATION_DATE and GET_CURRENT_IND return?\n"
                + "Why it matters: three columns are filled by them " + functions + ".\nHow to get the answer: export them.\nAnswer:\n"
                + "No change: Q1, Q2\n");
        write(Paths2.groupInputs(g).resolve("answers/groups.answers.md"), "### Q1\nA native sequence; supplied in supplied/ later (test answer).\n\n"
                + "### Q2\nSupplied later (test answer).\n");
        Check.equal(0, common("gate", "1", g.toString()).exit, "an answered question about it lets gate 1 pass");
    }

    public void testWrongUsage() throws Exception {
        Path g = stepOneGroup("usage");
        Check.equal(2, common("gate", "9", g.toString()).exit, "an unknown step");
        Check.equal(2, common("gate", "6-design", g.toString()).exit, "a step this version cannot gate yet");
        Check.equal(2, common("gate", "1").exit, "no group folder");
        Check.equal(2, common("gate", "1", g.resolve("nowhere").toString()).exit, "a missing group folder");
        Check.equal(2, common("gate", "1", g.toString(), "--date", "27/11/2026").exit, "a bad date");
    }

    // ---- Story 3.6 ---------------------------------------------------------------------------------------------

    public void testReviewedStatusFollowsTheRecordHash() throws Exception {
        Path g = stepOneGroup("reviewed");
        Check.equal(0, common("gate", "1", g.toString()).exit, "gate 1");
        String hash = CsvReader.read(g.resolve("checks/gate-1.record-info.csv")).get(1)[2];
        write(g.resolve("checks/groups.review.csv"), "\"finding_id\",\"kind\",\"citation\",\"file\",\"message\",\"resolution\"\n"
                + "\"R001\",\"reviewed\",\"\",\"groups.md\",\"" + hash + "\",\"2026-11-28\"\n");
        Check.equal(0, common("assemble-doc", g.resolve("groups.md").toString()).exit, "assemble");
        Check.that(Files.readString(g.resolve("groups.md")).startsWith("Status: reviewed 2026-11-28\n"), "reviewed with the current hash");
        write(g.resolve("checks/groups.review.csv"), "\"finding_id\",\"kind\",\"citation\",\"file\",\"message\",\"resolution\"\n"
                + "\"R001\",\"reviewed\",\"\",\"groups.md\",\"0000\",\"2026-11-28\"\n");
        Check.equal(0, common("assemble-doc", g.resolve("groups.md").toString()).exit, "assemble");
        Check.that(Files.readString(g.resolve("groups.md")).startsWith("Status: draft, not reviewed\n"), "another hash: draft");
        write(g.resolve("checks/groups.review.csv"), "\"finding_id\",\"kind\",\"citation\",\"file\",\"message\",\"resolution\"\n"
                + "\"R001\",\"error\",\"\",\"groups.md\",\"wrong\",\"\"\n");
        Check.equal(0, common("assemble-doc", g.resolve("groups.md").toString()).exit, "assemble");
        Check.that(Files.readString(g.resolve("groups.md")).startsWith("Status: draft, not reviewed\n"), "last row not reviewed: draft");
    }

    public void testAuditReportsEachStepAndWritesOnlyAuditCsv() throws Exception {
        Path g = stepOneGroup("audit");
        Paths2.Run none = common("audit", g.toString());
        Check.equal(0, none.exit, "nothing gated is not a failure");
        Check.contains(Files.readString(g.resolve("checks/audit.csv")), "\"1\",\"not reached\"", "step 1 not reached");
        Check.equal(0, common("gate", "1", g.toString()).exit, "gate 1");
        java.util.Map<String, String> before = SliceTest.hashes(g);
        Check.equal(0, common("audit", g.toString()).exit, "audit after gate 1");
        Check.contains(Files.readString(g.resolve("checks/audit.csv")), "\"1\",\"passed\"", "step 1 passed");
        java.util.Map<String, String> after = SliceTest.hashes(g);
        after.remove("checks/audit.csv");
        before.remove("checks/audit.csv");
        Check.equal(before, after, "audit writes nothing but audit.csv");
        write(g.resolve("parts/groups/001.md"), "# Groups\n\nchanged [kb:" + SliceTest.DIM + "]\n");
        Check.equal(3, common("audit", g.toString()).exit, "a change");
        Check.contains(Files.readString(g.resolve("checks/audit.csv")), "\"1\",\"changed since\"", "step 1 changed since");
        Check.equal(0, common("gate", "1", g.toString()).exit, "gate 1 again");
        write(Paths2.groupInputs(g).resolve("answers/groups.answers.md"), "### Q7\nan answer to nothing\n");
        Files.delete(Paths2.groupInputs(g).resolve("answers/groups.answers.md"));
        write(g.resolve("parts/groups/002.md"), "## Open questions\n\n" + QUESTION);
        Check.equal(3, common("audit", g.toString()).exit, "a new open question");
        String audit = Files.readString(g.resolve("checks/audit.csv"));
        Check.that(audit.contains("\"changed since\"") || audit.contains("\"failed\""), "step 1 no longer passes: " + audit);
    }
}
