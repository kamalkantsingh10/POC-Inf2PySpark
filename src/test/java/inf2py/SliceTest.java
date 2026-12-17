package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Stories 3.1 and 3.2: slice cuts exactly a group's part of a Knowledge Base, into units and packets (AD-11). */
public final class SliceTest {

    static final String DIM = "infa-sample::mapping::SALES_DW.m_DIM_CUSTOMER";
    static final String FACT = "infa-sample::mapping::SALES_DW.m_FACT_ORDER_DAILY";
    static final String LEGACY = "infa-sample::mapping::SALES_DW.m_LEGACY_ADDRESS_NORMALIZE";
    static final String ACCOUNT_D = "odi-sample::odi_mapping::JUMP.EDW Loads.Load ACCOUNT_D";

    /** A new group folder <estate>/<group> with a group.csv naming the mappings. */
    static Path group(String estate, String group, String... mappings) throws Exception {
        Path folder = Paths2.temp("slice").resolve(estate).resolve(group);
        Files.createDirectories(folder);
        StringBuilder csv = new StringBuilder("\"mapping_id\"\n");
        for (String m : mappings) {
            csv.append('"').append(m).append("\"\n");
        }
        Files.createDirectories(folder.resolve("data"));
        Files.write(folder.resolve("data/group.csv"), csv.toString().getBytes(StandardCharsets.UTF_8));
        return folder;
    }

    static Paths2.Run slice(String jar, Path kb, Path group, String... more) throws Exception {
        List<String> args = new ArrayList<>(List.of("slice", kb.toString(), "--group", group.toString()));
        args.addAll(List.of(more));
        return Paths2.jar(jar, Paths2.root(), args.toArray(new String[0]));
    }

    private static Path dumpKb;

    /** The Knowledge Base of the whole Informatica dump (estate {@code infa}), which the project's groups are cut from. */
    static synchronized Path infaDumpKb() throws Exception {
        if (dumpKb == null) {
            dumpKb = InfaExtractTest.extract(Paths2.root().resolve("knowledge/raw-inputs/infa"), 3);
        }
        return dumpKb;
    }

    static Path infaKb() throws Exception {
        return InfaSharedLayerTest.kb("infa-sample", 3);
    }

    static List<String[]> rows(Path folder, String table) throws Exception {
        List<String[]> all = CsvReader.read(folder.resolve(table + ".csv"));
        return all.subList(1, all.size());
    }

    static Set<String> column(Path folder, String table, int c) throws Exception {
        return rows(folder, table).stream().map(r -> r[c]).collect(Collectors.toSet());
    }

    public void testGroupSliceHoldsTheGroupAndItsOrchestrationOnly() throws Exception {
        Path g = group("infa-sample", "wf-nightly-sales", DIM, FACT, LEGACY);
        Paths2.Run run = slice("inf2py-infa", infaKb(), g, "--step", "2");
        Check.equal(0, run.exit, "slice exit code: " + run.err);
        Path s = g.resolve("slice/2");
        Map<String, String> reason = new HashMap<>();
        for (String[] r : rows(s, "group_members")) {
            reason.put(r[0], r[2]);
        }
        for (String m : List.of(DIM, FACT, LEGACY)) {
            Check.equal("chosen", reason.get(m), m + " is chosen");
        }
        Check.that(reason.get("infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS").startsWith("dependency reads_source"), "the source is a dependency");
        Check.that(reason.get("infa-sample::session::SALES_DW.s_m_DIM_CUSTOMER").startsWith("runs "), "the session runs a chosen mapping");
        Check.that(reason.containsKey("infa-sample::workflow::SALES_DW.wf_NIGHTLY_SALES"), "the workflow that runs the sessions");
        Check.that(reason.containsKey("infa-sample::session::SALES_DW.s_m_FACT_INVOICE"), "a session of the workflow whose mapping is missing");
        Check.that(reason.containsKey("infa-sample::folder::SALES_DW"), "the folder, as a parent");
        // Another loader of a group entity is kept as a bare context row only (D75): nothing below it, no unit.
        String orphan = "infa-sample::mapping::SALES_DW.m_ORPHAN_EXPORT";
        Check.that(reason.getOrDefault(orphan, "").startsWith("context: also loads"), "a mapping nobody chose is context only");
        for (String id : reason.keySet()) {
            Check.that(!id.startsWith("infa-sample::transformation::SALES_DW.m_ORPHAN_EXPORT.")
                    && !id.startsWith("infa-sample::instance::SALES_DW.m_ORPHAN_EXPORT."), "nothing below a context row: " + id);
        }
        Check.that(rows(s, "units").stream().noneMatch(u -> u[3].equals(orphan)), "a context row is no unit");
        Check.that(!reason.containsKey("infa-sample::mapping::FINANCE_DW.m_GL_TOP_ACCOUNTS"), "another folder's mapping is left out");
        // Every object row is a member, every native row is a member's.
        Check.equal(reason.keySet(), column(s, "objects", 0), "objects holds exactly the members");
        for (String[] t : rows(s, "schema_tables")) {
            if (t[4].equals("row_id") && !Set.of("group_members", "units", "dependencies", "entities", "target_columns",
                    "source_columns", "column_lineage").contains(t[0])) {
                for (String id : column(s, t[0], 0)) {
                    Check.that(reason.containsKey(id), t[0] + " row " + id + " is a member's");
                }
            }
        }
        for (String[] d : rows(s, "dependencies")) {
            Check.that(reason.containsKey(d[1]), "dependency from a member: " + d[0]);
        }
        // The slice's errors are its own objects' only; the Knowledge Base's FINANCE_DW duplicates are not here.
        for (String[] e : rows(s, "errors")) {
            Check.that(e[3].contains("SALES_DW"), "error of the group: " + e[3]);
        }
        Check.that(column(s, "errors", 0).contains("unresolved_reference"), "the missing m_FACT_INVOICE is reported in the slice");
    }

    public void testSliceHasTheKnowledgeBaseNamesColumnsAndItsOwnSchemaAndManifest() throws Exception {
        Path kb = infaKb();
        Path g = group("infa-sample", "dim", DIM);
        Check.equal(0, slice("inf2py-infa", kb, g, "--step", "2").exit, "slice");
        Path s = g.resolve("slice/2");
        Set<String> tables = column(s, "schema_tables", 0);
        for (String t : tables) {
            Check.that(Files.isRegularFile(s.resolve(t + ".csv")), "schema table " + t + " has a file");
            if (Files.isRegularFile(kb.resolve(t + ".csv")) && !t.equals("manifest")) {
                Check.equal(List.of(CsvReader.read(kb.resolve(t + ".csv")).get(0)), List.of(CsvReader.read(s.resolve(t + ".csv")).get(0)),
                        t + " has the Knowledge Base's columns");
            }
        }
        try (Stream<Path> files = Files.list(s)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".csv")).collect(Collectors.toList())) {
                String name = f.getFileName().toString().replace(".csv", "");
                Check.that(tables.contains(name), "every CSV is in the schema: " + name);
            }
        }
        Check.that(!tables.contains("coverage"), "coverage belongs to the whole Knowledge Base, not a slice");
        Check.that(tables.contains("group_members") && tables.contains("units"), "the slice's own tables");
        Map<String, String> manifest = new HashMap<>();
        for (String[] m : rows(s, "manifest")) {
            manifest.put(m[0] + "/" + m[1], m[2]);
        }
        Check.equal("2", manifest.get("slice/step"), "manifest records the step");
        Check.equal("group", manifest.get("slice/selection"), "manifest records the selection");
        Check.equal("group.csv", manifest.get("slice/selection_file"), "manifest records the selection file");
        Check.equal("100000", manifest.get("slice/packet_limit"), "manifest records the packet limit");
        Check.equal(rows(kb, "manifest").stream().filter(r -> r[0].equals("timestamp")).findFirst().get()[2],
                manifest.get("timestamp/"), "the slice takes the Knowledge Base's time, so reruns are identical");
    }

    public void testRerunIsByteIdenticalAndOtherStepsAreUntouched() throws Exception {
        Path g = group("infa-sample", "wf", DIM, FACT);
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "1").exit, "step 1");
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "2").exit, "step 2");
        Map<String, String> one = hashes(g.resolve("slice/1"));
        Map<String, String> two = hashes(g.resolve("slice/2"));
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "2").exit, "step 2 again");
        Check.equal(two, hashes(g.resolve("slice/2")), "re-cut on unchanged input is byte-identical");
        Check.equal(one, hashes(g.resolve("slice/1")), "the step-1 slice is untouched");
    }

    static Map<String, String> hashes(Path folder) throws Exception {
        Map<String, String> out = new HashMap<>();
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path p : walk.filter(Files::isRegularFile).collect(Collectors.toList())) {
                out.put(folder.relativize(p).toString(), inf2py.core.Estate.sha256(Files.readAllBytes(p)));
            }
        }
        return out;
    }

    public void testFindAnswersFromTheSliceOnly() throws Exception {
        Path g = group("infa-sample", "dim-only", DIM);
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "2").exit, "slice");
        Path s = g.resolve("slice/2");
        Paths2.Run in = Paths2.jar("inf2py-infa", Paths2.root(), "find", s.toString(), "sources", "--id", "infa-sample::source::SALES_DW.CRM_ORA.CUSTOMERS");
        Check.equal(0, in.exit, "find on a slice needs no --step");
        Check.equal(2, CsvReader.parse(in.out).size(), "a source of the group is found");
        Paths2.Run out = Paths2.jar("inf2py-infa", Paths2.root(), "find", s.toString(), "sources", "--id", "infa-sample::source::FINANCE_DW.GL_ORA.GL_JOURNAL_AU");
        Check.equal(1, CsvReader.parse(out.out).size(), "a source outside the group is not in the slice");
    }

    public void testR12ListAndRowsSelections() throws Exception {
        Path g = group("infa-sample", "r12", DIM);
        Path list = g.resolve("data/r12-list.csv");
        Files.write(list, ("\"source_column_id\",\"already_mapped\"\n\"infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL\",\"false\"\n"
                + "\"infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.STATUS\",\"false\"\n").getBytes(StandardCharsets.UTF_8));
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "4", "--r12-list", list.toString()).exit, "r12-list slice");
        Path s = g.resolve("slice/4");
        List<String[]> units = rows(s, "units");
        Check.equal(1, units.size(), "one unit per source table");
        Check.equal("source CUSTOMERS", units.get(0)[2], "the unit is the source table");
        String packet = Files.readString(s.resolve(units.get(0)[4]));
        Check.contains(packet, "[kb:infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL]", "the listed column is in the packet");
        Check.that(!packet.contains("CUSTOMERS.FIRST_NAME]"), "a column not listed is not in the packet");
        Check.equal(Set.of("infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.EMAIL", "infa-sample::scol::SALES_DW.CRM_ORA.CUSTOMERS.STATUS"),
                column(s, "source_columns", 0), "source_columns holds the listed columns");

        Path rowsFile = g.resolve("rows.csv");
        Files.write(rowsFile, "\"row_id\"\n\"infa-sample::target::SALES_DW.DIM_CUSTOMER\"\n\"infa-sample::target::NOPE\"\n".getBytes(StandardCharsets.UTF_8));
        Paths2.Run rows = slice("inf2py-infa", infaKb(), g, "--step", "2", "--rows", rowsFile.toString());
        Check.equal(3, rows.exit, "a named row the Knowledge Base does not hold makes the exit code 3");
        Path r = g.resolve("slice/2");
        Check.that(column(r, "group_members", 0).contains("infa-sample::target_field::SALES_DW.DIM_CUSTOMER.EMAIL"), "the named row's parts");
        Check.that(column(r, "errors", 0).contains("selection_not_found"), "the missing row is an error");
    }

    public void testUnitsArePacketsOfTheirMappingSplitAlongStructure() throws Exception {
        Path g = group("infa-sample", "split", FACT);
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "2").exit, "slice at the default limit");
        Path s = g.resolve("slice/2");
        Check.equal(1, rows(s, "units").size(), "one unit per mapping at the default limit");
        String whole = Files.readString(s.resolve("packets/0001.txt"));

        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "2", "--packet-limit", "20000").exit, "slice at 20000");
        List<String[]> units = rows(s, "units");
        Check.that(units.size() > 1, "the mapping is split at a small limit: " + units.size());
        StringBuilder parts = new StringBuilder();
        for (String[] u : units) {
            Check.equal(String.format("packets/%s.txt", u[0]), u[4], "packets are named by number");
            String text = Files.readString(s.resolve(u[4]));
            Check.that(text.length() <= 20000, "packet " + u[0] + " is within the limit: " + text.length());
            Check.contains(text, "Other parts of this unit", "each part starts with the summary of the others");
            parts.append(text);
        }
        try (Stream<Path> files = Files.list(s.resolve("packets"))) {
            Check.equal((long) units.size(), files.count(), "no packet is left over from the earlier cut");
        }
        // Every fact of the unit is in exactly one part: each heading line of the whole packet appears once in the parts.
        for (String line : whole.split("\n")) {
            if (line.startsWith("==")) {
                Check.equal(1, count(parts.toString(), "\n" + line + "\n"), "once in the parts: " + line);
            }
        }
        // A transformation is never split: its ports follow it in the same packet.
        for (String[] u : units) {
            String text = Files.readString(s.resolve(u[4]));
            if (text.contains("=== transformation AGG_DAILY ")) {
                Check.contains(text, "==== port GROSS_AMOUNT", "the aggregator's ports are in its packet");
            }
        }
    }

    static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            n++;
        }
        return n;
    }

    public void testStepsCutTheirOwnUnits() throws Exception {
        Path g = group("infa-sample", "units", DIM, FACT, LEGACY);
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "1").exit, "step 1");
        Check.equal(List.of("entity DIM_CUSTOMER", "entity FACT_ORDER_DAILY", "entity FACT_ORDER_DAILY_CANCELLED"),
                rows(g.resolve("slice/1"), "units").stream().map(u -> u[2]).collect(Collectors.toList()), "one unit per entity loaded");
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "5").exit, "step 5");
        List<String> five = rows(g.resolve("slice/5"), "units").stream().map(u -> u[2]).collect(Collectors.toList());
        Check.equal("workflow wf_NIGHTLY_SALES", five.get(five.size() - 1), "step 5 adds one unit per workflow");
        Check.equal(2, slice("inf2py-infa", infaKb(), g, "--step", "3").exit, "step 3 needs the handout");
        Files.write(g.resolve("data/handout.csv"), "\"line_id\",\"target_column_id\"\n\"L1\",\"x\"\n\"L2\",\"y\"\n".getBytes(StandardCharsets.UTF_8));
        Check.equal(0, slice("inf2py-infa", infaKb(), g, "--step", "3").exit, "step 3 with a handout");
        Check.equal(1, rows(g.resolve("slice/3"), "units").size(), "handout lines in batches of 50");
    }

    public void testWrongUsageWritesNothing() throws Exception {
        Path g = group("infa-sample", "bad", DIM);
        Check.equal(2, slice("inf2py-infa", infaKb(), g).exit, "no step");
        Check.equal(2, slice("inf2py-infa", infaKb(), g, "--step", "7-s1").exit, "a step this version cannot cut");
        Check.equal(2, slice("inf2py-infa", infaKb(), g, "--step", "2", "--packet-limit", "10").exit, "a tiny limit");
        Path other = group("odi-sample", "bad", DIM);
        Check.equal(2, slice("inf2py-infa", infaKb(), other, "--step", "2").exit, "a group folder of another estate (AD-5)");
        Check.that(!Files.exists(g.resolve("slice")) && !Files.exists(other.resolve("slice")), "nothing written");
        Files.createDirectories(g.resolve("slice/2"));
        Files.write(g.resolve("slice/2/notes.txt"), "mine".getBytes(StandardCharsets.UTF_8));
        Check.equal(2, slice("inf2py-infa", infaKb(), g, "--step", "2").exit, "a folder not written by these jars");
        Check.equal("mine", Files.readString(g.resolve("slice/2/notes.txt")), "the folder is left alone");
        Path ok = group("infa-sample", "ok", DIM);
        Check.equal(0, slice("inf2py-infa", infaKb(), ok, "--step", "2").exit, "slice");
        Check.equal(2, slice("inf2py-infa", ok.resolve("slice/2"), ok, "--step", "2").exit, "a slice is not cut again");
    }

    public void testOdiGroupHasItsReusableMappingAsAUnit() throws Exception {
        Path g = group("odi-sample", "account-d", ACCOUNT_D);
        Path kb = OdiExtractTest.sample();
        Check.equal(0, slice("inf2py-odi", kb, g, "--step", "2").exit, "odi slice");
        List<String> titles = rows(g.resolve("slice/2"), "units").stream().map(u -> u[2]).collect(Collectors.toList());
        Check.that(titles.stream().anyMatch(t -> t.startsWith("odi_mapping Extract ACCOUNTS")), "the reusable mapping is a unit: " + titles);
        Check.equal(0, slice("inf2py-odi", kb, g, "--step", "1").exit, "odi step 1");
        Check.equal(List.of("entity ACCOUNT_D"), rows(g.resolve("slice/1"), "units").stream().map(u -> u[2]).collect(Collectors.toList()),
                "only the entity the group loads, not the source it reads");
        Set<String> kinds = new HashSet<>(column(g.resolve("slice/2"), "objects", 1));
        Check.that(kinds.contains("odi_component") && kinds.contains("odi_datastore"), "components and datastores are members");
    }

    /** D111: from a chosen mapping up through package, scenario and load plan step to the whole load plan. */
    public void testOdiGroupClimbsToTheLoadPlanThatRunsIt() throws Exception {
        String f = "odi-fixture::";
        Path g = group("odi-fixture", "w-job-d", f + "odi_mapping::HR.Jobs.Load W_JOB_D");
        Paths2.Run run = slice("inf2py-odi", OdiExtractTest.fixture(), g, "--step", "5");
        Check.that(run.exit == 0 || run.exit == 3, "odi slice of the fixture: " + run.out + run.err);
        List<String> titles = rows(g.resolve("slice/5"), "units").stream().map(u -> u[2]).collect(Collectors.toList());
        Check.that(titles.contains("odi_load_plan LP_NIGHTLY"), "the load plan is a unit of its own: " + titles);
        Check.that(titles.contains("odi_package PKG_JOBS"), "and the package: " + titles);
        Map<String, String> why = new java.util.HashMap<>();
        for (String[] m : rows(g.resolve("slice/5"), "group_members")) {
            why.put(m[1], m[2]);
        }
        String lp = f + "odi_load_plan_step::_global.LP_NIGHTLY.root_step.";
        Check.contains(why.getOrDefault(f + "odi_scenario::_global.PKG_JOBS@001", ""), "(scenario_of)", "the package's scenario runs it");
        Check.contains(why.getOrDefault(lp + "Run jobs", ""), "(runs_scenario)", "the load plan step that runs the scenario");
        Check.that(why.containsKey(lp + "Run missing"), "every step of the load plan is in, as a workflow brings all its tasks");
        Check.that(!why.containsKey(f + "odi_scenario_step::_global.PKG_JOBS@001.1"),
                "a scenario's generated steps are not: they repeat the package and mapping already in the group");
    }
}
