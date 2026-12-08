package inf2py;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Stories 3.7 to 3.9: the checks of gates 1, 2 and 3, on a copy of the test run of wf_NIGHTLY_SALES
 * (infa/wf-nightly-sales), each changed in one way the gate must catch.
 */
public final class StepGateTest {

    static final Path RUN = Paths2.root().resolve("infa/wf-nightly-sales");

    /** A copy of the group's outputs (not its slices, which are cut again here) under build/tmp. */
    static Path copyOfRun(String name) throws Exception {
        Path g = Paths2.temp("stepgate").resolve("infa").resolve(name);
        try (Stream<Path> walk = Files.walk(RUN)) {
            for (Path p : walk.collect(Collectors.toList())) {
                Path rel = RUN.relativize(p);
                if (rel.toString().startsWith("slice") || rel.toString().startsWith("checks")) {
                    continue;
                }
                Path to = g.resolve(rel.toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(to);
                } else {
                    Files.createDirectories(to.getParent());
                    Files.copy(p, to, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        recordTestVerdictOnF1(g);
        for (String step : List.of("1", "2", "3")) {
            Check.equal(0, SliceTest.slice("inf2py-infa", SliceTest.infaDumpKb(), g, "--step", step).exit, "slice " + step);
        }
        return g;
    }

    /**
     * The test run's finding F1 (D125) waits for the owner's verdict. A test that needs the whole chain to pass records
     * one in its own copy, as test data, so the repository's finding is left without one.
     */
    static void recordTestVerdictOnF1(Path g) throws Exception {
        Path verdicts = g.resolve("data/finding-verdicts.csv");
        if (!Files.exists(verdicts)) {
            Files.write(verdicts, ("\"finding_id\",\"verdict\",\"decided_by\",\"words\",\"citations\"\n"
                    + "\"F1\",\"keep\",\"TEST owner\",\"TEST VERDICT, written by the test, not by a person\","
                    + "\"[supplied:handout-response.md]\"\n"
                    + "\"F2\",\"keep\",\"TEST owner\",\"TEST VERDICT, written by the test, not by a person\","
                    + "\"[supplied:handout-response.md]\"\n").getBytes(StandardCharsets.UTF_8));
        }
    }


    static Paths2.Run gate(String step, Path g) throws Exception {
        return GateTest.common("gate", step, g.toString());
    }

    static void replace(Path file, String from, String to) throws Exception {
        String text = Files.readString(file);
        Check.contains(text, from, "the test changes " + file.getFileName());
        Files.write(file, text.replace(from, to).getBytes(StandardCharsets.UTF_8));
    }

    static void dropLine(Path file, String containing) throws Exception {
        List<String> lines = Files.readAllLines(file).stream().filter(l -> !l.contains(containing)).collect(Collectors.toList());
        Files.write(file, (String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    public void testTheTestRunPassesGatesOneToThree() throws Exception {
        Path g = copyOfRun("ok");
        for (String step : List.of("1", "2", "3")) {
            Paths2.Run run = gate(step, g);
            Check.equal(0, run.exit, "gate " + step + " passes on wf_NIGHTLY_SALES: " + run.out);
        }
    }

    public void testGateTwoFindsAMissingTargetColumnAndSourceColumn() throws Exception {
        Path g = copyOfRun("two");
        Check.equal(0, gate("1", g).exit, "gate 1");
        dropLine(g.resolve("data/handout.csv"), "\"L0006\"");
        dropLine(g.resolve("data/r12-list.csv"), "ORDER_LINES.QTY");
        replace(g.resolve("data/r12-list.csv"), "ORDERS.STATUS\",\"false\"", "ORDERS.STATUS\",\"maybe\"");
        Files.write(g.resolve("data/r12-list.csv"), (Files.readString(g.resolve("data/r12-list.csv"))
                + "\"infa::scol::FINANCE_DW.GL_ORA.GL_JOURNAL_AU.AMOUNT\",\"false\"\n").getBytes(StandardCharsets.UTF_8));
        replace(g.resolve("data/handout.csv"), "\"L0008\",\"infa::tcol::SALES_DW.DIM_CUSTOMER.CREATED_DATE\"",
                "\"L0008\",\"infa::tcol::SALES_DW.DIM_CUSTOMER.NOPE\"");
        Check.equal(0, SliceTest.slice("inf2py-infa", SliceTest.infaDumpKb(), g, "--step", "2").exit, "re-cut");
        Paths2.Run run = gate("2", g);
        Check.equal(3, run.exit, "gate 2 fails");
        Check.contains(run.out, "target_column_missing", "a target column with no line (REGION, L0006 dropped)");
        Check.contains(run.out, "source_column_missing", "a source column read but not listed (ORDER_LINES.QTY)");
        Check.contains(run.out, "already_mapped must be true or false", "a bad already_mapped value");
        Check.contains(run.out, "not a source column of the group's slice", "a source column outside the group");
        Check.contains(run.out, "names a target column that slice/2 does not hold", "a line naming an unknown column");
    }

    public void testGateTwoNeedsTheHandoutCited() throws Exception {
        Path g = copyOfRun("cites");
        Check.equal(0, gate("1", g).exit, "gate 1");
        replace(g.resolve("data/handout.csv"), "\"[kb:infa::tcol::SALES_DW.DIM_CUSTOMER.CREATED_DATE] [kb:infa::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.CREATED_DATE]\"",
                "\"\"");
        Paths2.Run run = gate("2", g);
        Check.contains(run.out, "line L0008 cites nothing", "a line with no citation");
    }

    /** D114: logic the export does not hold (here the stored procedure SP_AUDIT) needs an answered question. */
    public void testGateTwoNeedsMissingLogicAskedAndAnswered() throws Exception {
        Path g = copyOfRun("logic");
        Check.equal(0, gate("1", g).exit, "gate 1");
        Path answers = Paths2.groupInputs(g).resolve("answers/handout.answers.md");
        String text = Files.readString(answers);
        int q3 = text.indexOf("### Q3");
        int q4 = text.indexOf("### Q4");
        Files.write(answers, (text.substring(0, q3) + text.substring(q4)).getBytes(StandardCharsets.UTF_8));
        Paths2.Run run = gate("2", g);
        Check.equal(3, run.exit, "gate 2 fails while the stored procedure's question has no answer");
        String sp = "logic_not_captured  slice/2/errors.csv  infa::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.SP_AUDIT.CUSTOMER_ID";
        Check.contains(run.out, sp, "the stored procedure is named");
        Check.contains(run.out, "lineage is not followed through a stored procedure transformation", "with what is missing");
        Check.that(!run.out.contains("logic_not_captured  slice/2/errors.csv  infa::port::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE.NRM_ADDRESS"),
                "the normalizer, whose question is answered, is not: " + run.out);
    }

    /** D117: assemble-doc writes the handout as a source-to-target sheet, one row per line and source column. */
    /**
     * The ODI group's sheet (D127): an ODI line cites hops, not ports, so its mapping is found through the hops' objects;
     * ODI's col_mandatory 1 or 0 is written NOTNULL or NULL, as for Informatica.
     */
    public void testTheOdiSheetNamesTheMappingAndNullability() throws Exception {
        Path g = Paths2.temp("sttm-odi").resolve("odi/account-d");
        HcmTest.copyTree(Paths2.root().resolve("odi/account-d"), g, p -> !p.startsWith("checks/"));
        Paths2.Run run = GateTest.common("assemble-doc", g.resolve("handout.md").toString());
        Check.equal(0, run.exit, "assemble-doc: " + run.out);
        List<String[]> rows = inf2py.in.kb.CsvReader.read(g.resolve("source-to-target.csv"));
        String[] key = rows.stream().filter(r -> r[0].equals("L0003")).findFirst().get();
        Check.equal(List.of("L0003", "Load ACCOUNT_D", "ACCOUNT_D", "ACCOUNT_KEY"), List.of(key).subList(0, 4), "the mapping, from the hops");
        Check.equal("NOTNULL", key[13], "a mandatory column");
        Check.contains(key[18], "F1 (rerun-unsafe | likely-defect", "the finding on the key");
        String[] desc = rows.stream().filter(r -> r[0].equals("L0001")).findFirst().get();
        Check.equal("NULL", desc[13], "an optional column");
    }

    public void testAssemblingTheHandoutWritesTheSourceToTargetSheet() throws Exception {
        Path g = copyOfRun("sttm");
        Paths2.Run run = GateTest.common("assemble-doc", g.resolve("handout.md").toString());
        Check.equal(0, run.exit, "assemble-doc: " + run.out);
        Check.contains(run.out, "source-to-target.csv: 23 source-to-target rows", "20 lines, two of them with two sources each counted twice");
        List<String[]> rows = inf2py.in.kb.CsvReader.read(g.resolve("source-to-target.csv"));
        Check.equal(List.of("line_id", "mapping", "target_table", "target_column", "target_type", "kind", "source_table",
                "source_column", "source_type", "through", "rule", "description", "null_handling", "target_nullable", "also_depends_on", "sql_override",
                "confirmation", "owner_note", "findings", "lineage"), List.of(rows.get(0)), "columns");
        String[] created = rows.stream().filter(r -> r[0].equals("L0008")).findFirst().get();
        Check.equal(List.of("L0008", "m_DIM_CUSTOMER", "DIM_CUSTOMER", "CREATED_DATE", "date", "expression", "CUSTOMERS",
                "CREATED_DT", "varchar2(10)", "EXP_CLEAN", "TO_DATE(CREATED_DT, 'YYYY-MM-DD')",
                "The creation date, turned from text written YYYY-MM-DD into a date.",
                "", "NULL", "CUSTOMERS.STATUS; CUSTOMERS.EMAIL; CUSTOMERS.CUSTOMER_ID", "", "confirmed", ""),
                List.of(created).subList(0, 18), "a line: mapping, target, source with types, kind, rule, description, the other"
                + " columns it depends on (the filter, source filter and sort keys), confirmation");
        String lineage = created[19];
        Check.that(lineage.startsWith("[{\"end\":\"source\",\"hops\":[{\"hop_id\":\"infa::hop::SALES_DW.DIM_CUSTOMER.CREATED_DATE#6\""),
                "the lineage as code: one path, from the source hop: " + lineage);
        Check.contains(lineage, "\"object_id\":\"infa::port::SALES_DW.m_DIM_CUSTOMER.EXP_CLEAN.CREATED_DATE\"", "each hop names its object");
        Check.contains(lineage, "\"in_type\":\"Expression\",\"expression\":\"TO_DATE(CREATED_DT, 'YYYY-MM-DD')\"", "with its transformation and expression");
        Check.contains(lineage, "\"datatype\":\"date/time\",\"precision\":\"29\"", "and every field of its native row");
        Check.that(lineage.endsWith("\"object_id\":\"infa::target_field::SALES_DW.DIM_CUSTOMER.CREATED_DATE\",\"kind\":\"target_field\","
                + "\"name\":\"CREATED_DATE\",\"in\":\"DIM_CUSTOMER\",\"in_id\":\"infa::target::SALES_DW.DIM_CUSTOMER\",\"in_type\":\"\","
                + "\"expression\":\"\",\"native\":{" + lineage.substring(lineage.lastIndexOf("\"native\":{") + 10)), "ending at the target field");
        String[] country = rows.stream().filter(r -> r[0].equals("L0005")).findFirst().get();
        Check.that(country[14].startsWith("COUNTRIES.COUNTRY_NAME; COUNTRIES.COUNTRY_CODE"), "a lookup's table columns: " + country[14]);
        Check.equal("NULL when no country matches: the lookup port has no default value", country[12], "what an unmatched lookup gives (D126)");
        Check.that(country[19].startsWith("[{\"end\":\"starts here\""), "a value that starts at a lookup's return: " + country[19]);
        Check.contains(country[19], "\"object_id\":\"infa::port::SALES_DW.m_DIM_CUSTOMER.LKP_COUNTRIES.COUNTRY_NAME\"", "the lookup's port");
        String[] audited = rows.stream().filter(r -> r[0].equals("L0010")).findFirst().get();
        Check.contains(audited[19], "{\"end\":\"lineage stops here: lineage is not followed through a stored procedure transformation\"",
                "where the extractor stops, it says so, not that the value starts there");
        Check.equal(2L, rows.stream().filter(r -> r[0].equals("L0015")).count(), "GROSS_AMOUNT: one row per source column");
        String[] gross = rows.stream().filter(r -> r[0].equals("L0015")).findFirst().get();
        Check.contains(gross[18], "F1 (nondeterministic | likely-defect; keep: TEST VERDICT", "the finding on the line, with its verdict");
        String[] key = rows.stream().filter(r -> r[0].equals("L0001")).findFirst().get();
        Check.equal("", key[6] + key[7], "a sequence: one row with no source");
        String[] email = rows.stream().filter(r -> r[0].equals("L0009")).findFirst().get();
        Check.equal("m_LEGACY_ADDRESS_NORMALIZE", email[1], "the mapping that writes the line, though another writes the same column");
        Check.equal("SQ_CUSTOMERS item 2: C.EMAIL", email[15], "the SQL override item that fills it, found through the lineage");
        Check.equal("corrected", email[16], "the owner's verdict");
        Check.contains(email[17], "Only the first occurrence of EMAIL is loaded", "and the owner's correction, as recorded");
    }

    /** D117 with a mapplet: the lineage of a column whose last logic is inside a mapplet runs through it. */
    public void testTheSheetFollowsLineageIntoAMapplet() throws Exception {
        Path g = SliceTest.group("infa-lineage", "mapplet", "infa-lineage::mapping::F.m_L");
        Path kb = InfaSharedLayerTest.kb("infa-lineage", 3);
        Paths2.Run cut = SliceTest.slice("inf2py-infa", kb, g, "--step", "2");
        Check.that(cut.exit == 0 || cut.exit == 3, "slice 2: " + cut.out + cut.err);
        Files.write(g.resolve("data/handout.csv"), ("\"line_id\",\"target_column_id\",\"source_ids\",\"logic\",\"citations\",\"kind\","
                + "\"through\",\"description\",\"depends_on\"\n\"L0001\",\"infa-lineage::tcol::F.W_T.CLEAN\",\"infa-lineage::scol::F.DB.S.C\","
                + "\"UPPER(raw)\",\"[kb:infa-lineage::tcol::F.W_T.CLEAN] [kb:infa-lineage::port::F.m_L.SQ_S.C]\",\"expression\",\"EXP_U\","
                + "\"The value in upper case.\",\"\"\n").getBytes(StandardCharsets.UTF_8));
        GateTest.write(g.resolve("parts/handout/010.md"), "## Mapping m_L\n");
        Check.equal(0, GateTest.common("assemble-doc", g.resolve("handout.md").toString()).exit, "assemble the handout");
        List<String[]> rows = inf2py.in.kb.CsvReader.read(g.resolve("source-to-target.csv"));
        String lineage = rows.get(1)[rows.get(0).length - 1];
        Check.equal("m_L", rows.get(1)[1], "the line's mapping");
        List<String> names = new java.util.ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"name\":\"([^\"]*)\",\"in\":\"([^\"]*)\"").matcher(lineage);
        while (m.find()) {
            names.add(m.group(2) + "." + m.group(1));
        }
        Check.equal(List.of("S.C", "SQ_S.C", "IN_M.RAW", "EXP_U.RAW", "EXP_U.CLEAN", "OUT_M.CLEAN", "W_T.CLEAN"), names,
                "into the mapplet's input, through its expression, out of its output, to the target");
        Check.contains(lineage, "\"expression\":\"UPPER(raw)\"", "with the mapplet's expression");
    }

    /** D125: a finding is recorded completely in step 2, needs the owner's verdict in step 3, and is followed in step 5. */
    public void testFindingsAreCheckedAtEachStep() throws Exception {
        Path g = copyOfRun("findings");
        Check.equal(0, gate("1", g).exit, "gate 1");
        Path findings = g.resolve("data/findings.csv");
        String good = Files.readString(findings);
        replace(findings, "\"nondeterministic | likely-defect\"", "\"odd\"");
        replace(findings, "L0011 | L0012", "L0099 | L0012");
        Paths2.Run bad = gate("2", g);
        Check.contains(bad.out, "F1 has kind 'odd'", "a kind not in the list");
        Check.contains(bad.out, "names the line 'L0099'", "a line the handout does not have");
        Files.write(findings, good.getBytes(StandardCharsets.UTF_8));
        Check.equal(0, gate("2", g).exit, "a finding does not stop step 2: " + gate("2", g).out);
        Path verdicts = g.resolve("data/finding-verdicts.csv");
        Files.delete(verdicts);
        Paths2.Run none = gate("3", g);
        Check.contains(none.out, "finding F1 has no verdict", "step 3 waits for the owner's verdict");
        Files.write(verdicts, "\"finding_id\",\"verdict\",\"decided_by\",\"words\",\"citations\"\n\"F1\",\"maybe\",\"\",\"\",\"\"\n"
                .getBytes(StandardCharsets.UTF_8));
        Paths2.Run wrong = gate("3", g);
        Check.contains(wrong.out, "F1 has verdict 'maybe'", "keep, change or design");
        Check.contains(wrong.out, "decided_by is empty", "who gave it");
        Check.contains(wrong.out, "cites no [supplied:] response", "resting on what they said");
        Files.delete(verdicts);
        recordTestVerdictOnF1(g);
        Check.equal(0, gate("3", g).exit, "with a verdict, step 3 passes: " + gate("3", g).out);
    }

    public void testGateTwoNeedsGateOne() throws Exception {
        Path g = copyOfRun("order");
        Paths2.Run run = gate("2", g);
        Check.equal(3, run.exit, "gate 2 before gate 1");
        Check.contains(run.out, "step 1: not gated", "the previous step must be gated");
    }

    public void testGateThreeFindsUnconfirmedAndOpenLines() throws Exception {
        Path g = copyOfRun("three");
        Check.equal(0, gate("1", g).exit, "gate 1");
        Check.equal(0, gate("2", g).exit, "gate 2");
        dropLine(g.resolve("data/handout-confirmations.csv"), "\"L0004\"");
        replace(g.resolve("data/handout-confirmations.csv"), "\"L0005\",\"confirmed\"", "\"L0005\",\"agreed\"");
        replace(g.resolve("data/handout-confirmations.csv"), "\"L0009\",\"corrected\",\"[supplied:handout-response.md] [answer:handout-confirmations#Q1]\"",
                "\"L0009\",\"corrected\",\"[supplied:handout-response.md]\"");
        Paths2.Run run = gate("3", g);
        Check.equal(3, run.exit, "gate 3 fails");
        Check.contains(run.out, "handout line L0004 has no row", "a line with no confirmation");
        Check.contains(run.out, "found 'agreed'", "a value other than confirmed, corrected or open");
        Check.contains(run.out, "line L0009 is corrected and cites no answer", "a correction without its recorded answer");
        Check.contains(run.out, "answer_not_used", "the answer to Q1 is no longer cited");
    }
}
