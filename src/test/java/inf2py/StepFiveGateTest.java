package inf2py;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Story 5.4: gate 5, on a copy of the test run of wf_NIGHTLY_SALES taken through steps 1 to 5. */
public final class StepFiveGateTest {

    static final String E = "infa";

    /**
     * A project copy: the group folder with the HCM team's mapping as a person copied it in (inputs/hcm/), every slice
     * cut again, gates 1 to 3 passed. The mapping is an input.
     */
    static Path project(String name) throws Exception {
        Path root = Paths2.temp("gate5-" + name);
        Path group = root.resolve(E + "/wf-nightly-sales");
        Paths2.copyTree(Paths2.root().resolve(E + "/wf-nightly-sales"), group,
                p -> !p.startsWith("slice") && !p.startsWith("checks"));
        StepGateTest.recordTestVerdictOnF1(group);
        Path kb = SliceTest.infaDumpKb();
        for (String step : List.of("1", "2", "3", "5")) {
            Check.equal(0, SliceTest.slice("inf2py-infa", kb, group, "--step", step).exit, "slice " + step);
            if (!step.equals("5")) {
                Paths2.Run gate = Paths2.common(root, "gate", step, group.toString());
                Check.equal(0, gate.exit, "gate " + step + ": " + gate.out);
            }
        }
        return root;
    }

    static Paths2.Run gate5(Path root) throws Exception {
        return Paths2.common(root, "gate", "5", root.resolve(E + "/wf-nightly-sales").toString());
    }

    public void testTheTestRunPassesGateFiveAndEachGapIsCaught() throws Exception {
        Path root = project("checks");
        Path g = root.resolve(E + "/wf-nightly-sales");
        Paths2.Run ok = gate5(root);
        Check.equal(0, ok.exit, "gate 5 passes on the test run: " + ok.out);

        String connector = "infa::connector::SALES_DW.m_DIM_CUSTOMER.CUSTOMERS.EMAIL.SQ_CUSTOMERS.EMAIL";
        StepGateTest.dropLine(g.resolve("parts/as-is/010.md"), connector);
        Paths2.Run missing = gate5(root);
        Check.equal(3, missing.exit, "a link not described");
        Check.contains(missing.out, "as_is_missing", "named as_is_missing");
        Check.contains(missing.out, connector, "naming the link");
        Files.write(g.resolve("data/as-is-not-described.csv"), ("\"row_id\",\"reason\"\n\"" + connector
                + "\",\"carries the source field to the source qualifier unchanged\"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.equal(0, gate5(root).exit, "listed as not described, with a reason, it passes");
        Files.write(g.resolve("data/as-is-not-described.csv"), ("\"row_id\",\"reason\"\n\"" + connector + "\",\"\"\n")
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.contains(gate5(root).out, "a row left out with no reason", "a reason is needed");
        Files.write(g.resolve("as-is-not-described.csv"), "\"row_id\",\"reason\"\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        // D124: the session's post-load SQL must be described.
        StepGateTest.dropLine(g.resolve("parts/as-is/040.md"), "**Pre- and post-session SQL.**");
        Paths2.Run post = gate5(root);
        Check.contains(post.out, "pre_post_sql_not_described", "post-session SQL the as-is leaves out");
        Check.contains(post.out, "ANALYZE TABLE FACT_ORDER_DAILY COMPUTE STATISTICS", "quoted");
    }

    public void testGateFiveChecksTheToBe() throws Exception {
        Path root = project("tobe");
        Path g = root.resolve(E + "/wf-nightly-sales");
        Path tobe = g.resolve("data/to-be.csv");
        String good = Files.readString(tobe);
        StepGateTest.dropLine(tobe, "\"infa::tcol::SALES_DW.DIM_CUSTOMER.REGION\"");
        Check.contains(gate5(root).out, "to_be_missing", "a target column with no row");
        Files.write(tobe, good.replace("\"CUSTOMERS.EMAIL\"", "\"CUSTOMERS.NOPE\"").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.contains(gate5(root).out, "is not a Fusion column the HCM mapping ends on", "a source the HCM mapping does not end on");
        Files.write(tobe, good.replaceAll("\\[map:[^\\]]*(\\\\.[^\\]]*)*\\]", "").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.contains(gate5(root).out, "cites no row of the HCM mapping", "a row with sources and no [map:]");
        Files.write(tobe, good.replace(" [finding:F1]", "").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.contains(gate5(root).out, "finding F1 affects this column", "a to-be row that ignores a finding (D125)");
        Files.write(tobe, good.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        // Step 4 is the HCM team's (D129): gate 5 needs its mapping copied in, and of the R12 list as it is now.
        Path sheet = g.resolve("inputs/hcm/mapping.csv");
        String returned = Files.readString(sheet);
        Files.write(sheet, returned.replaceFirst("\"decision\"", "\"verdict\"").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.contains(gate5(root).out, "hcm_mapping_columns", "a returned mapping without a column the to-be reads");
        Files.write(sheet, returned.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String whole = Files.readString(sheet);
        String firstRow = whole.split("\n")[1];
        Files.write(sheet, whole.replace(firstRow + "\n", "").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Check.contains(gate5(root).out, "hcm_mapping_stale", "an R12 list column the HCM team's mapping does not hold");
        Files.delete(sheet);
        Check.contains(gate5(root).out, "hcm_mapping_missing", "gate 5 needs the HCM team's mapping");
    }
}
