package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Epic 4: the HCM step on the hand-made fixture (knowledge/estates/infa/infa-r12-fixture, with the collected HCM files of knowledge/estates/hcm), in a copy of
 * the project under build/tmp: import, rules, candidates, picks, scoring and routing, reviews, learned rules, the
 * landing layout, gate 4, and reference facts.
 */
public final class HcmTest {

    static final String E = "infa";
    static final String S = E + "::scol::HR_DW.APPS_ORA.";

    /**
     * A project copy with the collected HCM files (without the reviews and the history, which the tests write), the
     * fixture's group taken through steps 1 to 3 again, slice 4 cut, and the R12 columns handed to the HCM team's folder
     * as a person would: written by hcm-request, then copied.
     */
    static Path project(String name) throws Exception {
        Path root = Paths2.temp("hcm-" + name);
        copyTree(Paths2.root().resolve("knowledge/estates/hcm"), root.resolve("knowledge/estates/hcm"),
                p -> !p.startsWith("queries/"));
        Path group = root.resolve(E + "/job-d");
        copyTree(Paths2.root().resolve(E + "/job-d"), group,
                p -> !p.startsWith("slice") && !p.startsWith("checks") && !p.startsWith("handover") && !p.startsWith("inputs/hcm"));
        // Mary's own step-4 files: the mapping sheet, the join paths, the quotes and the parts of the document.
        copyTree(Paths2.root().resolve("hcm/job-d"), root.resolve("hcm/job-d"),
                p -> p.equals("mapping.csv") || p.equals("join-paths.csv") || p.equals("evidence.csv") || p.equals("extract-request.csv") || p.startsWith("parts/"));
        Path kb = SliceTest.infaDumpKb();
        for (String step : List.of("1", "2", "3")) {
            Check.equal(0, SliceTest.slice("inf2py-infa", kb, group, "--step", step).exit, "slice " + step);
            Paths2.Run gate = common(root, "gate", step, group.toString());
            Check.equal(0, gate.exit, "gate " + step + ": " + gate.out);
        }
        Check.equal(0, SliceTest.slice("inf2py-infa", kb, group, "--step", "4", "--r12-list", group.resolve("data/r12-list.csv").toString()).exit, "slice 4");
        Paths2.Run request = common(root, "hcm-request", group.toString());
        Check.equal(0, request.exit, "hcm-request: " + request.out);
        Files.createDirectories(hcmGroup(root).resolve("inputs"));
        Files.copy(group.resolve("handover/r12-columns.csv"), hcmGroup(root).resolve("inputs/r12-columns.csv"), StandardCopyOption.REPLACE_EXISTING);
        return root;
    }

    /** The HCM team's folder for the group. */
    static Path hcmGroup(Path root) {
        return root.resolve("hcm/job-d");
    }

    interface Keep {
        boolean keep(String relative);
    }

    static void copyTree(Path from, Path to, Keep keep) throws Exception {
        try (Stream<Path> walk = Files.walk(from)) {
            for (Path p : walk.filter(Files::isRegularFile).collect(Collectors.toList())) {
                String rel = from.relativize(p).toString().replace('\\', '/');
                if (keep.keep(rel)) {
                    Path t = to.resolve(rel);
                    Files.createDirectories(t.getParent());
                    Files.copy(p, t, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    static Paths2.Run common(Path root, String... args) throws Exception {
        return Paths2.jar("inf2py-common", root, args);
    }

    static Paths2.Run hcm(Path root, String command, String... more) throws Exception {
        List<String> args = new ArrayList<>(List.of(command));
        if (!command.equals("hcm-import-fusion") && !command.equals("hcm-calibrate")) {
            args.addAll(List.of("--group", hcmGroup(root).toString()));
        }
        args.addAll(List.of(more));
        return common(root, args.toArray(new String[0]));
    }

    static List<Map<String, String>> rows(Path file) throws Exception {
        List<String[]> all = CsvReader.read(file);
        List<Map<String, String>> out = new ArrayList<>();
        for (String[] r : all.subList(1, all.size())) {
            Map<String, String> m = new HashMap<>();
            for (int i = 0; i < all.get(0).length; i++) {
                m.put(all.get(0)[i], i < r.length ? r[i] : "");
            }
            out.add(m);
        }
        return out;
    }

    static Path out(Path root, String file) {
        return file.startsWith("groups/") ? root.resolve("hcm").resolve(file.substring("groups/".length()))
                : file.startsWith("fusion/") || file.equals("threshold.csv") ? root.resolve("knowledge/kb/hcm").resolve(file)
                : root.resolve("hcm/master").resolve(file);
    }

    static void write(Path file, String text) throws Exception {
        Files.createDirectories(file.getParent());
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    /** Import, calibrate, match: the expected row for each case of the fixture (knowledge/estates/hcm/README.md). */
    /** The project with the Fusion column list imported and the document assembled, ready for gate 4. */
    static Path ready(String name) throws Exception {
        Path root = project(name);
        Check.equal(0, hcm(root, "hcm-import-fusion").exit, "import");
        Paths2.Run doc = common(root, "assemble-doc", hcmGroup(root).resolve("mapping.md").toString());
        Check.equal(0, doc.exit, "assemble-doc: " + doc.out);
        Check.equal(0, common(root, "assemble-doc", hcmGroup(root).resolve("extract-request.md").toString()).exit, "assemble the extract request");
        return root;
    }

    static String csv(String... values) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            b.append(i == 0 ? "" : ",").append('"').append(values[i].replace("\"", "\"\"")).append('"');
        }
        return b.append('\n').toString();
    }

    static Paths2.Run gate4(Path root) throws Exception {
        return common(root, "gate", "4", hcmGroup(root).toString());
    }

    /** D135: step 4 is Mary's checklist; the gate keeps two checks. This is the first: every Fusion name exists. */
    public void testGateFourRefusesAFusionNameThatDoesNotExist() throws Exception {
        Path root = ready("names");
        Paths2.Run ok = gate4(root);
        Check.equal(0, ok.exit, "the test group passes: " + ok.out);
        Path sheet = hcmGroup(root).resolve("mapping.csv");
        String good = Files.readString(sheet);
        write(sheet, good.replace("\"PER_JOBS_F\",\"EMPLOYEE_RIGHTS_FLAG\"", "\"PER_JOBS_F\",\"EMPLOYEE_RIGHTS\""));
        Paths2.Run bad = gate4(root);
        Check.equal(3, bad.exit, "a proposed column that is not in the Fusion column list");
        Check.contains(bad.out, "fusion_name", "the check");
        Check.contains(bad.out, "PER_JOBS.EMP_RIGHTS_FLAG part 1", "the row");
        Check.contains(bad.out, "the proposed Fusion column PER_JOBS_F.EMPLOYEE_RIGHTS is not in the Fusion column list", "named");
        // The HCM team's correction is checked as well: a person can mistype a name too.
        String row = good.lines().filter(l -> l.contains("\"PER_JOBS\",\"JOB_ID\"")).findFirst().get();
        write(sheet, good.replace(row, row.replace("\"\",\"\",\"\",\"\",\"\",\"" + S + "PER_JOBS.JOB_ID\"", "\"change\",\"PER_JOBS_F\",\"JOB_KEY\",\"\",\"\",\"" + S + "PER_JOBS.JOB_ID\"")));
        Check.contains(gate4(root).out, "the corrected Fusion column PER_JOBS_F.JOB_KEY is not in the Fusion column list", "a correction");
        write(sheet, good.replace(row, row.replace("\"\",\"\",\"\",\"\",\"\",\"" + S + "PER_JOBS.JOB_ID\"", "\"change\",\"PER_JOBS_F\",\"JOB_CODE\",\"\",\"\",\"" + S + "PER_JOBS.JOB_ID\"")));
        Check.equal(0, gate4(root).exit, "a correction to a column that exists passes");
        write(sheet, good);
        Path paths = hcmGroup(root).resolve("join-paths.csv");
        String goodPaths = Files.readString(paths);
        write(paths, goodPaths.replace("\"2\",\"PER_GRADES_F_TL\"", "\"2\",\"PER_GRADES_TL\""));
        Check.contains(gate4(root).out, "the Fusion table PER_GRADES_TL is not in the Fusion column list", "a join path to a table that does not exist");
        write(paths, goodPaths);
        Path asked = hcmGroup(root).resolve("extract-request.csv");
        String goodAsked = Files.readString(asked);
        write(asked, goodAsked.replace("\"PER_JOBS_F_TL\",\"LANGUAGE\"", "\"PER_JOBS_F_TL\",\"LANG\""));
        Check.contains(gate4(root).out, "extract-request.csv  PER_JOBS_F_TL.LANG  the Fusion column PER_JOBS_F_TL.LANG is not in the Fusion column list",
                "the extract request asks only for columns that exist");
        write(asked, goodAsked);
        Files.delete(root.resolve("knowledge/kb/hcm/fusion/columns.csv"));
        Check.contains(gate4(root).out, "fusion_list_missing", "nothing can be checked without the Fusion column list");
    }

    /** D135, the second check: every quote is in its source, word for word. */
    public void testGateFourRefusesAQuoteItsSourceDoesNotHold() throws Exception {
        Path root = ready("quotes");
        Path evidence = hcmGroup(root).resolve("evidence.csv");
        String good = Files.readString(evidence);
        write(evidence, good.replace("was renamed EMPLOYEE_RIGHTS_FLAG", "is now called EMPLOYEE_RIGHTS_FLAG"));
        Paths2.Run bad = gate4(root);
        Check.equal(3, bad.exit, "a quote that is not in its file");
        Check.contains(bad.out, "the quote is not found word for word in knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md", "named");
        write(evidence, good.replace("evidence/job-and-grade-mapping-notes.md", "evidence/no-such-file.md"));
        Check.contains(gate4(root).out, "does not exist", "a file that is not there");
        // An Oracle document is quoted in evidence-ref.csv, which is not committed; never in evidence.csv.
        String head = "\"evidence_id\",\"source_column_id\",\"file\",\"quote\"\n";
        String oracle = "knowledge/estates/hcm/ref/test-job-notes.txt";
        String first = Files.readString(root.resolve(oracle)).lines().filter(l -> l.trim().length() > 20).findFirst().get().trim();
        write(evidence, good + csv("E90", S + "PER_JOBS.JOB_ID", oracle, first));
        Check.contains(gate4(root).out, "an Oracle document under ref/ is quoted in evidence-ref.csv", "an Oracle quote in the committed file");
        write(evidence, good);
        Path ref = hcmGroup(root).resolve("evidence-ref.csv");
        write(ref, head + csv("E90", S + "PER_JOBS.JOB_ID", oracle, first) + csv("E91", S + "PER_JOBS.JOB_ID", oracle, "This sentence is not in the document."));
        Paths2.Run mixed = gate4(root);
        Check.contains(mixed.out, "evidence-ref.csv  E91  the quote is not found word for word", "the same check for an Oracle document");
        Check.that(!mixed.out.contains("evidence-ref.csv  E90"), "a true Oracle quote passes: " + mixed.out);
        write(ref, head + csv("E90", S + "PER_JOBS.JOB_ID", oracle, first));
        Check.equal(0, gate4(root).exit, "all quotes true");
        // A citation must name a quote that is recorded.
        Path sheet = hcmGroup(root).resolve("mapping.csv");
        write(sheet, Files.readString(sheet).replace("[evidence:E1]", "[evidence:E77]"));
        Check.contains(gate4(root).out, "names no row of evidence.csv or evidence-ref.csv", "a citation of a quote that is not recorded");
    }

    /** The hand-over (D129, D135): each team's steps are gated in its own folder, and the mapping goes back as two files. */
    public void testTheHandOverGoesBothWaysAsFiles() throws Exception {
        Path root = ready("handover");
        Path tool = root.resolve(E + "/job-d");
        Check.equal(2, common(root, "gate", "4", tool.toString()).exit, "step 4 is not gated in the tool's folder");
        Check.equal(2, common(root, "gate", "2", hcmGroup(root).toString()).exit, "a tool's step is not gated in the HCM folder");
        Check.equal(2, common(root, "hcm-request", hcmGroup(root).toString()).exit, "hcm-request is the tool team's");
        Check.equal(3, common(root, "hcm-response", "--group", hcmGroup(root).toString()).exit, "no response before gate 4");
        Check.equal(0, gate4(root).exit, "gate 4");
        Paths2.Run response = common(root, "hcm-response", "--group", hcmGroup(root).toString());
        Check.equal(0, response.exit, "hcm-response: " + response.out);
        Path back = hcmGroup(root).resolve("handover/hcm");
        try (java.util.stream.Stream<Path> files = Files.list(back)) {
            Check.equal(List.of("extract-request.csv", "extract-request.md", "mapping.csv", "mapping.md"), files.map(f -> f.getFileName().toString()).sorted().collect(java.util.stream.Collectors.toList()),
                    "the mapping and the extract request go back, each as a document and a sheet");
        }
        Check.equal(17, rows(back.resolve("mapping.csv")).size(), "the group's mapping rows");
        String document = Files.readString(back.resolve("mapping.md"));
        Check.contains(document, "# HCM mapping: group job-d", "the document people read");
        Check.contains(document, "](../../../../knowledge/estates/hcm/evidence/job-and-grade-mapping-notes.md)", "its links reach the files from the folder it is copied to");
        Path sheet = hcmGroup(root).resolve("mapping.csv");
        write(sheet, Files.readString(sheet) + "\n");
        Check.equal(3, common(root, "hcm-response", "--group", hcmGroup(root).toString()).exit, "no response once gate 4's files changed");
    }

    public void testImportFromPagesAndFromBothSources() throws Exception {
        Path root = project("import");
        Path pages = root.resolve("knowledge/estates/hcm/fusion-pages");
        write(pages.resolve("per_jobs_f.html"), "<html><head><title>PER_JOBS_F</title></head><body><h1>PER_JOBS_F</h1>"
                + "<table><tr><th>Name</th><th>Datatype</th><th>Length</th><th>Not-null</th><th>Comments</th></tr>"
                + "<tr><td>JOB_ID</td><td>NUMBER</td><td>18</td><td>Yes</td><td>Primary key &amp; id</td></tr>"
                + "<tr><td>JOB_CODE</td><td>VARCHAR2</td><td>240</td><td>Yes</td><td>Code of the job</td></tr>"
                + "<tr><td>ONLY_ON_PAGE</td><td>VARCHAR2</td><td>10</td><td>No</td><td></td></tr></table></body></html>");
        write(pages.resolve("per_jobs_f_.html"), "<html><title>PER_JOBS_F_</title><table><tr><th>Name</th><th>Datatype</th></tr>"
                + "<tr><td>AUDIT_COL</td><td>NUMBER</td></tr></table></html>");
        write(pages.resolve("broken.html"), "<html><body>no table here</body></html>");
        Paths2.Run run = hcm(root, "hcm-import-fusion");
        Check.equal(3, run.exit, "a page that cannot be read and differences are errors");
        List<Map<String, String>> cols = rows(out(root, "fusion/columns.csv"));
        Check.that(cols.stream().anyMatch(c -> c.get("column").equals("ONLY_ON_PAGE")), "a column only on the page is kept");
        Check.that(cols.stream().noneMatch(c -> c.get("table").equals("PER_JOBS_F_")), "an audit table is skipped");
        String errors = Files.readString(out(root, "fusion/errors.csv"));
        Check.contains(errors, "unreadable_page", "the broken page");
        Check.contains(errors, "only_in_pages", "a difference between the two sources");
        Check.contains(errors, "only_in_export", "and the other way");
        Files.delete(root.resolve("knowledge/estates/hcm/fusion/columns-export.csv"));
        Files.delete(pages.resolve("broken.html"));
        Check.equal(0, hcm(root, "hcm-import-fusion").exit, "pages alone");
        Check.equal("Primary key & id", rows(out(root, "fusion/columns.csv")).stream().filter(c -> c.get("column").equals("JOB_ID"))
                .findFirst().get().get("comments"), "entities decoded");
        Files.delete(pages.resolve("per_jobs_f.html"));
        Files.delete(pages.resolve("per_jobs_f_.html"));
        Check.equal(2, hcm(root, "hcm-import-fusion").exit, "no column list at all is a usage error");
    }
}
