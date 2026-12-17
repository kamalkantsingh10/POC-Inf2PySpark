package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** The hand-over with the HCM project: the R12 columns go out; the HCM step itself is not here. */
public final class HcmRequestTest {

    static Path project(String name, boolean gated) throws Exception {
        Path root = Paths2.temp("request-" + name);
        Path group = root.resolve("infa/job-d");
        Paths2.copyTree(Paths2.root().resolve("infa/job-d"), group,
                p -> !p.startsWith("slice") && !p.startsWith("checks") && !p.startsWith("handover") && !p.startsWith("inputs/hcm"));
        Path kb = SliceTest.infaDumpKb();
        for (String step : gated ? List.of("1", "2", "3") : List.<String>of()) {
            Check.equal(0, SliceTest.slice("inf2py-infa", kb, group, "--step", step).exit, "slice " + step);
            Paths2.Run gate = Paths2.common(root, "gate", step, group.toString());
            Check.equal(0, gate.exit, "gate " + step + ": " + gate.out);
        }
        Check.equal(0, SliceTest.slice("inf2py-infa", kb, group, "--step", "4", "--r12-list",
                group.resolve("data/r12-list.csv").toString()).exit, "slice 4");
        return root;
    }

    public void testTheRequestHoldsEveryColumnOfTheR12List() throws Exception {
        Path root = project("ok", true);
        Path group = root.resolve("infa/job-d");
        Paths2.Run run = Paths2.common(root, "hcm-request", group.toString());
        Check.equal(0, run.exit, "hcm-request: " + run.out);
        Check.that(java.util.Arrays.equals(Files.readAllBytes(Paths2.root().resolve("infa/job-d/handover/r12-columns.csv")),
                Files.readAllBytes(group.resolve("handover/r12-columns.csv"))), "the request is byte-identical to the one already handed over");
        Check.equal(CsvReader.read(group.resolve("data/r12-list.csv")).size(),
                CsvReader.read(group.resolve("handover/r12-columns.csv")).size(), "one row per R12 list column");
    }

    public void testNoRequestBeforeGateTwo() throws Exception {
        Path root = project("early", false);
        Path group = root.resolve("infa/job-d");
        Check.equal(3, Paths2.common(root, "hcm-request", group.toString()).exit, "gate 2 has not passed");
        Check.that(!Files.exists(group.resolve("handover/r12-columns.csv")), "nothing written");
    }

    public void testTheHcmStepIsGone() throws Exception {
        Path root = project("gone", false);
        String group = root.resolve("infa/job-d").toString();
        Check.equal(2, Paths2.common(root, "gate", "4", group).exit, "there is no gate 4");
        Check.equal(2, Paths2.common(root, "hcm-response", "--group", group).exit, "no hcm-response");
        Check.equal(2, Paths2.common(root, "hcm-import-fusion").exit, "no hcm-import-fusion");
    }
}
