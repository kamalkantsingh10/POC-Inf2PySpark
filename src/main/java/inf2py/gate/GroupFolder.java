package inf2py.gate;

import inf2py.core.Layout;
import inf2py.core.Estate;
import inf2py.core.Text;
import inf2py.core.UsageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A group folder, and the fingerprint scope of each step in it (AD-14). There are two kinds (D129): a tool's group
 * folder {@code infa/<group>} or {@code odi/<group>}, where every step but step 4 is gated, and the HCM team's folder
 * for the group, {@code hcm/<group>}, where step 4 is gated. In scope of a step: its parts, CSV companions,
 * {@code .questions.md} and {@code .answers.md} files, {@code slice/<step>/} except its {@code manifest.csv}, the
 * previous steps' record files, and every supplied file the outputs cite. Never in scope: an assembled
 * {@code <output>.md}, review files, {@code progress.csv}, and the gate's own files.
 */
public final class GroupFolder {

    public final Path folder;
    /** The team folder's name: the estate of a tool ({@code infa}, {@code odi}), or {@code hcm}. */
    public final String estate;
    public final String group;
    /** Whether this is the HCM team's folder for the group. */
    public final boolean hcm;
    /** The project root: the folder holding {@code knowledge/} and the team folders. */
    public final Path root;

    private GroupFolder(Path folder, String estate, String group) {
        this.folder = folder;
        this.estate = estate;
        this.group = group;
        this.hcm = estate.equals(Layout.HCM_TEAM);
        this.root = folder.getParent().getParent() == null ? folder.getParent() : folder.getParent().getParent();
    }

    /** The answers of a document or CSV output: {@code inputs/answers/<output>.answers.md}. */
    public String answers(String output) {
        return Layout.answers(output);
    }

    /** A file people handed over for the group: {@code inputs/supplied/<path>}. */
    public String supplied(String path) {
        return Layout.SUPPLIED + path;
    }

    /** A step's output file. The HCM team's files of step 4 are at the top of its folder; answers are with the inputs. */
    public String output(Steps.Step step, String name) {
        if (step.hcm && !name.endsWith(".answers.md") && !name.contains(".parts")) {
            return name;
        }
        return Layout.place(name);
    }

    public static GroupFolder open(String path) throws UsageException {
        Path folder = Paths.get(path).toAbsolutePath().normalize();
        if (!Files.isDirectory(folder)) {
            throw new UsageException("group folder not found: " + path);
        }
        String group = folder.getFileName() == null ? "" : folder.getFileName().toString();
        Path parent = folder.getParent();
        String estate = parent == null || parent.getFileName() == null ? "" : parent.getFileName().toString();
        if (!group.matches("[a-z0-9][a-z0-9-]*") || !estate.matches("[a-z0-9][a-z0-9-]*")) {
            throw new UsageException("the group folder must be infa/<group>, odi/<group> or hcm/<group>, lower-case letters,"
                    + " digits and hyphens; got " + path);
        }
        return new GroupFolder(folder, estate, group);
    }

    /** Stops a step being gated in the other team's folder. */
    public void mustHold(Steps.Step step) throws UsageException {
        if (step.hcm && !hcm) {
            throw new UsageException("step " + step.token + " is the HCM team's: it is gated in hcm/<group>, not in " + estate
                    + "/" + group);
        }
        if (!step.hcm && hcm) {
            throw new UsageException("step " + step.token + " is gated in the tool's group folder (infa/<group> or"
                    + " odi/<group>), not in hcm/" + group);
        }
    }

    /** A path of the group: under the project root when it starts with {@code knowledge/} or {@code hcm/}. */
    public Path resolve(String relative) {
        String file = relative.contains("#") ? relative.substring(0, relative.indexOf('#')) : relative;
        return Layout.fromRoot(file) ? root.resolve(file) : folder.resolve(file);
    }

    public boolean exists(String relative) {
        return Files.isRegularFile(resolve(relative));
    }

    /** The files the step's own agent wrote: parts, CSV companions, questions and answers files that exist. */
    public List<String> outputFiles(Steps.Step step) throws IOException {
        Set<String> out = new TreeSet<>(Text::compare);
        for (String d : step.documents) {
            out.addAll(filesUnder(output(step, d + ".parts")));
            add(out, output(step, d + ".answers.md"));
        }
        for (String c : step.csvs) {
            add(out, output(step, c));
        }
        for (String q : step.questionFiles) {
            add(out, output(step, q + ".questions.md"));
            add(out, output(step, q + ".answers.md"));
        }
        return new ArrayList<>(out);
    }

    /** The fingerprint scope of a step, sorted: outputs, slice, previous records and cited supplied files. */
    public List<String> scope(Steps.Step step, Set<String> citedSupplied) throws IOException {
        Set<String> out = new TreeSet<>(Text::compare);
        out.addAll(outputFiles(step));
        if (step.hasSlice) {
            for (String f : filesUnder("slice/" + step.token + "/")) {
                if (!f.equals("slice/" + step.token + "/manifest.csv")) {
                    out.add(f);
                }
            }
        }
        for (String p : step.previous) {
            add(out, Layout.record(p));
        }
        for (String s : citedSupplied) {
            add(out, supplied(s));
        }
        if (step.token.equals("4")) {
            // Step 4 read the request, the jar's and Mary's files of the group, and the collected HCM files (not the
            // queries or the reference documents); the files every group shares count by this group's rows.
            for (String f : filesUnder("")) {
                // The assembled document is made from the parts, which are in scope.
                boolean assembled = step.documents.contains(f.endsWith(".md") ? f.substring(0, f.length() - 3) : "");
                if (!f.startsWith(Layout.CHECKS) && !f.startsWith(Layout.HANDOVER) && !assembled) {
                    out.add(f);
                }
            }
            // What the two checks read: the Fusion column list, and the files this group quotes.
            add(out, Layout.HCM_KB + "fusion/columns.csv");
            for (String csv : List.of("evidence.csv", "evidence-ref.csv")) {
                for (String[] e : Checks.body(folder.resolve(csv))) {
                    if (e.length > 2 && e[2].startsWith(Layout.HCM_FILES) && !e[2].contains("..")) {
                        add(out, e[2]);
                    }
                }
            }
        }
        if (step.token.equals("5")) {
            // Step 5 read the HCM team's mapping for the group, as a person copied it in.
            out.addAll(filesUnder(Layout.HCM_RESPONSE));
        }
        return new ArrayList<>(out);
    }

    /** SHA-256 of each file, by relative path. */
    public Map<String, String> fingerprints(List<String> files) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        for (String f : files) {
            out.put(f, f.contains("#group=") ? groupRowsHash(f) : Estate.sha256(Files.readAllBytes(resolve(f))));
        }
        return out;
    }

    /** The SHA-256 of an estate-wide file's rows that belong to this group (its header, then its rows in order). */
    private String groupRowsHash(String entry) throws IOException {
        List<String[]> rows = inf2py.in.kb.CsvReader.read(resolve(entry));
        StringBuilder text = new StringBuilder();
        if (rows.isEmpty()) {
            return Estate.sha256(new byte[0]);
        }
        java.util.List<String> header = java.util.Arrays.asList(rows.get(0));
        int g = header.indexOf("group");
        int gs = header.indexOf("groups");
        text.append(String.join("\u0001", header)).append('\n');
        for (String[] r : rows.subList(1, rows.size())) {
            boolean ours = (g >= 0 && g < r.length && r[g].equals(group))
                    || (gs >= 0 && gs < r.length && java.util.Arrays.asList(r[gs].split("\\|")).contains(group));
            if (ours) {
                text.append(String.join("\u0001", r)).append('\n');
            }
        }
        return Estate.sha256(text.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private void add(Set<String> out, String relative) {
        if (exists(relative)) {
            out.add(relative);
        }
    }

    /** Every file under a sub-folder, as relative paths with '/'; empty when the folder is missing. */
    public List<String> filesUnder(String relative) throws IOException {
        Path dir = relative.isEmpty() ? folder : resolve(relative);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        Path base = Layout.fromRoot(relative) ? root : folder;
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile).map(p -> base.relativize(p).toString().replace('\\', '/'))
                    .sorted(Text::compare).collect(Collectors.toList());
        }
    }
}
