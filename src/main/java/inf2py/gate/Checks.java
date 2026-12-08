package inf2py.gate;

import inf2py.core.Layout;
import inf2py.core.Estate;
import inf2py.core.UsageException;
import inf2py.in.kb.CsvReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The checks of one step's gate (FR-24, AD-14 to AD-16): first the checks every step shares (the previous step's
 * record, the outputs and their CSV columns, the slice, every citation, every open question and answer), then the
 * step's own checks. Reads only work files and the slice's shared-layer tables (AD-3).
 */
public final class Checks {

    /** One finding. */
    public static final class Finding {
        public final String check;
        public final String file;
        public final String rowId;
        public final String message;

        Finding(String check, String file, String rowId, String message) {
            this.check = check;
            this.file = file;
            this.rowId = rowId;
            this.message = message;
        }
    }

    /** The CSV columns each output must have (AD-16, AD-17). */
    static final Map<String, List<String>> COLUMNS = Map.of(
            "group.csv", List.of("mapping_id"),
            "handout.csv", List.of("line_id", "target_column_id", "source_ids", "logic", "citations", "kind", "through", "description", "depends_on",
                    "null_handling"),
            "r12-list.csv", List.of("source_column_id", "already_mapped"),
            "handout-confirmations.csv", List.of("line_id", "confirmation", "citations"),
            "mapping.csv", List.of("r12_table", "r12_column", "part", "fusion_table", "fusion_column", "outcome", "rows_that_count", "what_to_do", "sureness", "reason", "sources", "decision", "correct_fusion_table", "correct_fusion_column", "decided_by", "comment", "source_column_id"),
            "join-paths.csv", List.of("r12_table", "seq", "fusion_table", "join_condition", "row_filter", "sources"),
            "as-is-not-described.csv", List.of("row_id", "reason"),
            "to-be.csv", List.of("target_column_id", "rule", "source_refs", "replaces", "citations"),
            "findings.csv", List.of("finding_id", "kind", "lines", "what", "why_it_matters", "citations"),
            "finding-verdicts.csv", List.of("finding_id", "verdict", "decided_by", "words", "citations"));

    /** CSV outputs a step writes only when it has something to put in them (D125). */
    static final Set<String> OPTIONAL_CSVS = Set.of("findings.csv", "finding-verdicts.csv");

    /** What a finding is (D125): behaviour the export shows completely that needs a decision before it is rebuilt. */
    static final List<String> FINDING_KINDS = List.of("nondeterministic", "likely-defect", "unreachable", "unused", "rerun-unsafe",
            "conflict", "other");
    static final List<String> VERDICTS = List.of("keep", "change", "design");

    /**
     * What fills a handout line's target column (decision D115): the value of {@code handout.csv}'s {@code kind}.
     * {@code unknown} is for a line whose logic waits on an open question.
     */
    static final List<String> HANDOUT_KINDS = List.of("direct", "expression", "lookup", "sequence", "aggregate", "constant",
            "normalizer", "stored procedure", "custom", "unknown");

    /**
     * The roles an entry of a handout line's {@code depends_on} may have (decision D119): what else, besides the line's
     * source columns, decides its value or which rows reach it.
     */
    static final List<String> DEPENDS_ON_ROLES = List.of("lookup", "lookup key", "source filter", "filter", "join", "router",
            "group by", "sort", "sql", "parameter", "sequence", "procedure", "function", "normalizer", "update strategy", "rank",
            "union", "other");

    /** Shared-layer tables whose keys a {@code [kb:]} citation may name. */
    static final List<String> CITABLE = List.of("objects", "dependencies", "entities", "target_columns",
            "source_columns", "column_lineage");

    final GroupFolder group;
    final Steps.Step step;
    final List<Finding> findings = new ArrayList<>();
    /** The supplied files the step's outputs cite (paths under the group's {@code supplied/} inputs). */
    final Set<String> citedSupplied = new TreeSet<>();
    /** Every [answer:] citation in the step's outputs, as {@code <output>#Q<n>}. */
    final Set<String> citedAnswers = new HashSet<>();
    private Set<String> kbKeys;

    Checks(GroupFolder group, Steps.Step step) {
        this.group = group;
        this.step = step;
    }

    static boolean hasChecks(String token) {
        return List.of("1", "2", "3", "4", "5").contains(token);
    }

    void add(String check, String file, String rowId, String message) {
        findings.add(new Finding(check, file, rowId, message));
    }

    /** Runs every check. {@code checkPrevious} is false when the caller has checked the previous records itself. */
    void run(boolean checkPrevious) throws IOException, UsageException {
        if (checkPrevious) {
            previous();
        }
        outputs();
        slice();
        citations();
        questions();
        switch (step.token) {
            case "1":
                stepOne();
                break;
            case "2":
                stepTwo();
                break;
            case "3":
                stepThree();
                break;
            case "4":
                stepFour();
                break;
            case "5":
                stepFive();
                break;
            default:
                break;
        }
    }

    /** Only the citations, to know the supplied files in scope (for {@code gate --check} and audit). */
    void collectCitations() throws IOException {
        for (String f : group.outputFiles(step)) {
            for (Cites.Cite c : Cites.in(Questions.read(group.resolve(f)))) {
                if (c.form.equals("supplied")) {
                    citedSupplied.add(suppliedPath(c.value));
                }
            }
        }
    }

    // ---- shared checks ------------------------------------------------------------------------------------------

    private void previous() throws IOException, UsageException {
        for (String p : step.previous) {
            if (!Steps.built(p) && !group.exists(Layout.record(p))) {
                // A step this version cannot gate yet (Epic 4's step 4 before it is built) is not required.
                continue;
            }
            List<String> changed = Records.check(group, Steps.get(p));
            for (String c : changed) {
                add("previous_step", Layout.record(p), "", "step " + p + ": " + c);
            }
        }
    }

    private void outputs() throws IOException {
        for (String d : step.documents) {
            List<String> parts = parts(d);
            if (parts.isEmpty()) {
                add("output_missing", group.output(step, d + ".parts/"), "", "the step's document '" + d + "' has no parts in " + group.output(step, d + ".parts/"));
            }
        }
        for (String name : step.csvs) {
            String c = group.output(step, name);
            if (!group.exists(c)) {
                if (OPTIONAL_CSVS.contains(name)) {
                    continue;
                }
                add("output_missing", c, "", "the step's CSV " + c + " does not exist");
                continue;
            }
            List<String> expected = COLUMNS.get(name);
            List<String[]> rows = CsvReader.read(group.resolve(c));
            if (expected != null) {
                List<String> header = rows.isEmpty() ? List.of() : Arrays.asList(rows.get(0));
                if (!header.equals(expected)) {
                    add("csv_columns", c, "", c + " must have exactly the columns " + expected + "; it has " + header);
                }
            }
            for (int i = 1; i < rows.size(); i++) {
                if (!rows.isEmpty() && rows.get(i).length != rows.get(0).length) {
                    add("csv_columns", c, "", c + " line " + (i + 1) + " has " + rows.get(i).length + " values, the header "
                            + rows.get(0).length);
                }
            }
        }
    }

    private void slice() throws IOException {
        if (!step.hasSlice) {
            return;
        }
        String dir = "slice/" + step.token;
        if (!group.exists(dir + "/manifest.csv")) {
            add("slice_missing", dir + "/", "", "the step's slice " + dir + "/ does not exist; cut it with slice --step " + step.token);
            return;
        }
        Map<String, String> m = new HashMap<>();
        for (String[] r : body(group.resolve(dir + "/manifest.csv"))) {
            if (r.length == 3 && r[0].equals("slice")) {
                m.put(r[1], r[2]);
            }
        }
        if (!step.token.equals(m.get("step"))) {
            add("slice_stale", dir + "/manifest.csv", "", "the slice was cut for step " + m.get("step") + ", not " + step.token);
        }
        String file = m.getOrDefault("selection_file", "");
        if (m.getOrDefault("selection", "").equals("group") || file.equals("r12-list.csv")) {
            file = Layout.data(file);
            if (!group.exists(file)) {
                add("slice_stale", dir + "/manifest.csv", "", "the slice was cut from " + file + ", which is not in the group folder");
            } else if (!Estate.sha256(Files.readAllBytes(group.resolve(file))).equals(m.get("selection_sha256"))) {
                add("slice_stale", dir + "/manifest.csv", "", file + " changed since the slice was cut; cut it again");
            }
        }
        if (m.containsKey("handout_sha256") && group.exists(Layout.data("handout.csv"))
                && !Estate.sha256(Files.readAllBytes(group.resolve(Layout.data("handout.csv")))).equals(m.get("handout_sha256"))) {
            add("slice_stale", dir + "/manifest.csv", "", Layout.data("handout.csv") + " changed since the slice was cut; cut it again");
        }
        for (String[] e : body(group.resolve(dir + "/errors.csv"))) {
            if (e[0].equals("selection_not_found") || e[0].equals("oversize_unit_part")) {
                add("slice_error", dir + "/errors.csv", e[3], e[0] + ": " + e[4]);
            }
        }
    }

    Set<String> kbKeys() throws IOException {
        if (kbKeys == null) {
            kbKeys = new HashSet<>();
            String dir = "slice/" + step.token + "/";
            for (String t : CITABLE) {
                if (group.exists(dir + t + ".csv")) {
                    for (String[] r : body(group.resolve(dir + t + ".csv"))) {
                        kbKeys.add(r[0]);
                    }
                }
            }
        }
        return kbKeys;
    }

    /** What a {@code [kb:]} citation may name: rows of the step's slice, or for the HCM team the requested columns. */
    private Set<String> citable() throws IOException {
        if (!group.hcm) {
            return kbKeys();
        }
        Set<String> ids = new HashSet<>();
        for (Map<String, String> r : hcmRows(Layout.R12_REQUEST)) {
            ids.add(r.get("source_column_id"));
            ids.add(r.get("source_id"));
        }
        return ids;
    }

    private void citations() throws IOException {
        for (String f : group.outputFiles(step)) {
            String text = Questions.read(group.resolve(f));
            for (Cites.Cite c : Cites.in(text)) {
                switch (c.form) {
                    case "kb":
                        if (!citable().contains(c.value)) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + (group.hcm
                                    ? " names no column or table of " + Layout.R12_REQUEST
                                    : " names no row of slice/" + step.token + "/"));
                        }
                        break;
                    case "supplied": {
                        String path = suppliedPath(c.value);
                        citedSupplied.add(path);
                        if (path.isEmpty() || path.contains("..") || !group.exists(group.supplied(path))) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + " names no file under "
                                    + group.supplied(""));
                        }
                        break;
                    }
                    case "answer": {
                        java.util.regex.Matcher m = Cites.ANSWER.matcher(c.value);
                        if (!m.matches()) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + " is not [answer:<output>#Q<n>]");
                            break;
                        }
                        citedAnswers.add(m.group(1) + "#Q" + Integer.parseInt(m.group(2)));
                        Steps.Step owner = Steps.ofOutput(m.group(1));
                        String file = group.answers(m.group(1));
                        String answer = Questions.answers(group.resolve(file)).get(Integer.parseInt(m.group(2)));
                        if (answer == null || answer.isEmpty()) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + " cites an answer that "
                                    + file + " does not hold");
                        }
                        break;
                    }
                    case "finding": {
                        Set<String> ids = new HashSet<>();
                        for (String[] fr : csv("findings.csv")) {
                            ids.add(fr[0]);
                        }
                        if (!ids.contains(c.value)) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + " names no finding of data/findings.csv");
                        }
                        break;
                    }
                    case "evidence": {
                        Set<String> ids = new HashSet<>();
                        for (String file : List.of("evidence.csv", "evidence-ref.csv")) {
                            for (String[] e : body(group.resolve(file))) {
                                ids.add(e[0]);
                            }
                        }
                        if (!group.hcm || !ids.contains(c.value)) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + " names no row of evidence.csv or evidence-ref.csv");
                        }
                        break;
                    }
                    case "map":
                        if (Steps.ORDER.indexOf(step.token) < Steps.ORDER.indexOf("4")) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + ": the map: form is checked from step 4 on"
                                    + " and cannot be used in step " + step.token);
                        } else if (!mapRows().contains(c.value)) {
                            add("citation", f, c.value, "line " + c.line + ": " + c.raw + " names no R12 column of the HCM mapping ("
                                    + mappingFile() + ", source_column_id)");
                        }
                        break;
                    default:
                        break;
                }
            }
        }
    }

    static String suppliedPath(String value) {
        int hash = value.indexOf('#');
        String path = hash < 0 ? value : value.substring(0, hash);
        return path.replace('\\', '/');
    }

    private void questions() throws IOException {
        for (String output : step.outputs()) {
            boolean isDoc = step.documents.contains(output);
            String file = group.output(step, isDoc ? output + ".parts/" : output + ".questions.md");
            String text;
            if (isDoc) {
                text = joinedParts(output);
            } else if (group.exists(file)) {
                text = Questions.read(group.resolve(file));
            } else {
                continue;
            }
            Questions.Parsed parsed = Questions.parse(text, !isDoc);
            for (String p : parsed.problems) {
                add("question_shape", file, "", p);
            }
            Map<Integer, String> answers = Questions.answers(group.resolve(group.output(step, output + ".answers.md")));
            Set<Integer> asked = new LinkedHashSet<>();
            for (Questions.Question q : parsed.questions) {
                asked.add(q.number);
                String answer = answers.get(q.number);
                boolean answered = answer != null && !answer.isEmpty();
                if (!q.inlineAnswer.isEmpty() && (!answered || !answer.contains(q.inlineAnswer))) {
                    add("answer_not_recorded", file, "Q" + q.number, "Q" + q.number + " has an answer typed in the document"
                            + " that " + group.output(step, output + ".answers.md") + " does not hold; record it there");
                }
                if (!answered) {
                    add("open_question", file, "Q" + q.number, "Q" + q.number + " has no answer in " + group.output(step, output
                            + ".answers.md") + ": " + q.text);
                } else if (!citedAnswers.contains(output + "#Q" + q.number) && !parsed.noChange.contains(q.number)) {
                    add("answer_not_used", file, "Q" + q.number, "Q" + q.number + " is answered but neither cited as [answer:"
                            + output + "#Q" + q.number + "] nor listed under 'No change:'");
                }
            }
            for (Integer n : answers.keySet()) {
                if (!asked.contains(n)) {
                    add("answer_without_question", group.output(step, output + ".answers.md"), "Q" + n, "an answer to Q" + n + ", which "
                            + output + " does not ask");
                }
            }
        }
    }

    /** The parts of a document, in file-name order (only {@code .md} files). */
    List<String> parts(String document) throws IOException {
        List<String> out = new ArrayList<>();
        for (String f : group.filesUnder(group.output(step, document + ".parts"))) {
            if (f.endsWith(".md")) {
                out.add(f);
            }
        }
        return out;
    }

    String joinedParts(String document) throws IOException {
        StringBuilder text = new StringBuilder();
        for (String p : parts(document)) {
            String part = Questions.read(group.resolve(p));
            text.append(part);
            if (!part.endsWith("\n")) {
                text.append('\n');
            }
        }
        return text.toString();
    }

    static List<String[]> body(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        List<String[]> all = CsvReader.read(file);
        return all.isEmpty() ? all : all.subList(1, all.size());
    }

    List<String[]> sliceRows(String table) throws IOException {
        return body(group.resolve("slice/" + step.token + "/" + table + ".csv"));
    }

    List<String[]> csv(String name) throws IOException {
        return body(group.resolve(Layout.data(name)));
    }

    // ---- step 1: the group holds everything its mappings depend on ----------------------------------------------

    private void stepOne() throws IOException {
        Set<String> members = new HashSet<>();
        Set<String> chosen = new HashSet<>();
        for (String[] m : sliceRows("group_members")) {
            members.add(m[0]);
            if (m[2].equals("chosen")) {
                chosen.add(m[0]);
            }
        }
        List<String[]> group = csv("group.csv");
        if (group.isEmpty()) {
            add("group_empty", "data/group.csv", "", "group.csv chooses no mapping");
        }
        for (String[] g : group) {
            if (!chosen.contains(g[0])) {
                add("group_member", "data/group.csv", g[0], "a chosen mapping that slice/1 does not hold as chosen");
            }
        }
        // What the chosen mappings need: the mappings, everything below them, and what they depend on, transitively.
        Map<String, List<String>> children = new HashMap<>();
        for (String[] o : sliceRows("objects")) {
            children.computeIfAbsent(o[4], k -> new ArrayList<>()).add(o[0]);
        }
        Map<String, List<String[]>> depsFrom = new HashMap<>();
        for (String[] d : sliceRows("dependencies")) {
            depsFrom.computeIfAbsent(d[1], k -> new ArrayList<>()).add(d);
        }
        Set<String> needed = new LinkedHashSet<>();
        List<String> work = new ArrayList<>(chosen);
        while (!work.isEmpty()) {
            String id = work.remove(work.size() - 1);
            if (!needed.add(id)) {
                continue;
            }
            work.addAll(children.getOrDefault(id, List.of()));
            for (String[] d : depsFrom.getOrDefault(id, List.of())) {
                if (!members.contains(d[2])) {
                    add("dependency_missing", "slice/1/group_members.csv", d[2], id + " " + d[3] + " " + d[2]
                            + ", which is not in the group");
                } else {
                    work.add(d[2]);
                }
            }
        }
        // A dependency the export does not hold (an unresolved reference, a sequence not exported) stops the group
        // until an answered question about it is recorded in the step's document.
        Set<String> settled = settledByAnswers("groups");
        for (String[] e : sliceRows("errors")) {
            if ((e[0].equals("unresolved_reference") || e[0].equals("lineage_break")) && needed.contains(e[3])
                    && !settled.contains(e[3])) {
                add("dependency_not_exported", "slice/1/errors.csv", e[3], e[0] + ": " + e[4]
                        + ". Ask for it in groups.md (an open question citing " + "[kb:" + e[3] + "]) and record the answer");
            }
        }
    }

    /** The [kb:] objects that an answered question of this document cites, in its text. */
    private Set<String> settledByAnswers(String document) throws IOException {
        Set<String> out = new HashSet<>();
        String text = joinedParts(document);
        Questions.Parsed parsed = Questions.parse(text, false);
        Map<Integer, String> answers = Questions.answers(group.resolve(group.answers(document)));
        String[] lines = text.split("\n", -1);
        for (Questions.Question q : parsed.questions) {
            String answer = answers.get(q.number);
            if (answer == null || answer.isEmpty()) {
                continue;
            }
            // The question's block: from its heading to the next heading.
            StringBuilder block = new StringBuilder();
            for (int i = q.line - 1; i < lines.length; i++) {
                if (i > q.line - 1 && lines[i].startsWith("#")) {
                    break;
                }
                block.append(lines[i]).append('\n');
            }
            for (Cites.Cite c : Cites.in(block.toString())) {
                if (c.form.equals("kb")) {
                    out.add(c.value);
                }
            }
        }
        return out;
    }

    // ---- step 2: the handout covers every target column, the R12 list every source column read -----------------

    private void stepTwo() throws IOException {
        Set<String> chosen = new HashSet<>();
        for (String[] m : sliceRows("group_members")) {
            if (m[2].equals("chosen")) {
                chosen.add(m[0]);
            }
        }
        Set<String> targets = new HashSet<>();
        for (String[] d : sliceRows("dependencies")) {
            if (chosen.contains(d[1]) && (d[3].equals("writes_target") || d[3].equals("writes_datastore"))) {
                targets.add(d[2]);
            }
        }
        Set<String> tcols = new LinkedHashSet<>();
        Set<String> allTcols = new HashSet<>();
        for (String[] t : sliceRows("target_columns")) {
            allTcols.add(t[0]);
            if (targets.contains(t[2])) {
                tcols.add(t[0]);
            }
        }
        Set<String> scolIds = new HashSet<>();
        Map<String, String> scolOfObject = new HashMap<>();
        for (String[] s : sliceRows("source_columns")) {
            scolIds.add(s[0]);
            scolOfObject.put(s[1], s[0]);
        }
        Set<String> read = new LinkedHashSet<>();
        for (String[] h : sliceRows("column_lineage")) {
            if (tcols.contains(h[1]) && scolOfObject.containsKey(h[3])) {
                read.add(scolOfObject.get(h[3]));
            }
        }
        Set<String> covered = new HashSet<>();
        Set<String> lineIds = new HashSet<>();
        Set<String> citedByLines = new HashSet<>();
        for (String[] line : csv("handout.csv")) {
            if (line.length < 5) {
                continue;
            }
            if (!lineIds.add(line[0])) {
                add("handout_line", "data/handout.csv", line[0], "line_id " + line[0] + " is used twice");
            }
            if (line[0].trim().isEmpty()) {
                add("handout_line", "data/handout.csv", "", "a line without line_id");
            }
            if (!allTcols.contains(line[1])) {
                add("handout_line", "data/handout.csv", line[1], "line " + line[0] + " names a target column that slice/2 does not hold");
            }
            covered.add(line[1]);
            for (String s : line[2].isEmpty() ? new String[0] : line[2].split("\\|")) {
                if (!scolIds.contains(s)) {
                    add("handout_line", "data/handout.csv", s, "line " + line[0] + " names a source column that slice/2 does not hold");
                } else {
                    // A source column the handout shows feeding a value is read, even where lineage does not reach it
                    // (the key of a lookup, the input of a normalizer): decision D76.
                    read.add(s);
                }
            }
            if (Cites.in(line[4]).isEmpty()) {
                add("handout_line", "data/handout.csv", line[0], "line " + line[0] + " cites nothing");
            }
            if (line.length > 5 && !HANDOUT_KINDS.contains(line[5])) {
                add("handout_line", "data/handout.csv", line[0], "line " + line[0] + " has kind '" + line[5] + "'; allowed: " + HANDOUT_KINDS);
            }
            // The deep pass (D119): every line is said in plain words, and what else it depends on is listed.
            if (line.length > 7 && line[7].trim().isEmpty()) {
                add("handout_line", "data/handout.csv", line[0], "line " + line[0] + " has no description: say in plain words what"
                        + " fills the column (the deep pass over the mapping's whole flow)");
            }
            if (line.length > 8) {
                boolean lookup = false;
                for (String entry : line[8].isEmpty() ? new String[0] : line[8].split("\\s*\\|\\s*")) {
                    int colon = entry.indexOf(':');
                    String role = colon < 0 ? "" : entry.substring(0, colon).trim();
                    if (!DEPENDS_ON_ROLES.contains(role) || entry.substring(colon + 1).trim().isEmpty()) {
                        add("handout_line", "data/handout.csv", line[0], "line " + line[0] + " has the depends_on entry '" + entry
                                + "'; write <role>: <what>, the role one of " + DEPENDS_ON_ROLES);
                    }
                    lookup |= role.equals("lookup");
                }
                if (line[5].equals("lookup") && (line.length < 10 || line[9].trim().isEmpty())) {
                    add("handout_line", "data/handout.csv", line[0], "line " + line[0] + " is filled by a lookup: null_handling must say"
                            + " what it gets when no row matches (D126)");
                }
                if (line[5].equals("lookup") && !lookup) {
                    add("handout_line", "data/handout.csv", line[0], "line " + line[0] + " is filled by a lookup but its depends_on"
                            + " names no 'lookup:' entry (the lookup table and the column it returns)");
                }
            }
            for (Cites.Cite c : Cites.in(line[4])) {
                if (c.form.equals("kb")) {
                    citedByLines.add(c.value);
                }
            }
        }
        for (String t : tcols) {
            if (!covered.contains(t)) {
                add("target_column_missing", "data/handout.csv", t, "a target column of the group with no handout line");
            }
        }
        Set<String> listed = new LinkedHashSet<>();
        for (String[] r : csv("r12-list.csv")) {
            if (r.length < 2) {
                continue;
            }
            if (!listed.add(r[0])) {
                add("r12_list", "r12-list.csv", r[0], "listed twice");
            }
            if (!r[1].equals("true") && !r[1].equals("false")) {
                add("r12_list", "r12-list.csv", r[0], "already_mapped must be true or false, found '" + r[1] + "'");
            }
        }
        for (String s : read) {
            if (!listed.contains(s)) {
                add("source_column_missing", "data/r12-list.csv", s, "a source column the group reads, not in the R12 list");
            }
        }
        // A column used only in a filter, join or router condition is read too but no lineage reaches it, so the gate
        // requires only that a listed column is a source column of the group's slice; whether it belongs is the
        // review's judgement (decision D76).
        for (String s : listed) {
            if (!scolIds.contains(s)) {
                add("r12_list", "r12-list.csv", s, "not a source column of the group's slice");
            }
        }
        // Findings (D125): recorded completely; they never stop step 2, a missing verdict stops step 3.
        Set<String> findingIds = new HashSet<>();
        String handoutText = joinedParts("handout");
        for (String[] fr : csv("findings.csv")) {
            if (fr.length < 6) {
                continue;
            }
            if (!fr[0].matches("F\\d+") || !findingIds.add(fr[0])) {
                add("finding", "data/findings.csv", fr[0], "finding_id must be F<n>, used once; found '" + fr[0] + "'");
            }
            for (String k : fr[1].split("\\s*\\|\\s*")) {
                if (!FINDING_KINDS.contains(k)) {
                    add("finding", "data/findings.csv", fr[0], fr[0] + " has kind '" + k + "'; allowed: " + FINDING_KINDS);
                }
            }
            for (String l : fr[2].split("\\s*\\|\\s*")) {
                if (!lineIds.contains(l)) {
                    add("finding", "data/findings.csv", fr[0], fr[0] + " names the line '" + l + "', which data/handout.csv does not have");
                }
            }
            if (fr[3].trim().isEmpty() || fr[4].trim().isEmpty()) {
                add("finding", "data/findings.csv", fr[0], fr[0] + " must say what happens and why it matters");
            }
            if (Cites.in(fr[5]).isEmpty()) {
                add("finding", "data/findings.csv", fr[0], fr[0] + " cites nothing: cite the rows that show what happens");
            }
            if (!handoutText.contains("### " + fr[0] + ".")) {
                add("finding", Layout.parts("handout") + "/", fr[0], fr[0] + " is not in the handout's 'Findings for the owner' section (### "
                        + fr[0] + ".)");
            }
        }
        // Logic the export does not hold for the chosen mappings (a stored procedure, a normalizer, a Java or custom
        // transformation, a sequence not exported) must be asked about, and answered, before the handout passes:
        // decision D114. An answer already recorded at step 1 counts.
        Set<String> needed = neededByChosen(chosen);
        Set<String> settled = new HashSet<>(settledByAnswers("handout"));
        settled.addAll(settledByAnswers("groups"));
        // Every table an SQL override reads (D124) is named by the handout: in a line's depends_on, or as a source.
        Set<String> named = new HashSet<>();
        Map<String, String> sourceName = new HashMap<>();
        for (String[] o : sliceRows("objects")) {
            sourceName.put(o[0], o[3]);
        }
        for (String[] line : csv("handout.csv")) {
            if (line.length > 8) {
                java.util.regex.Matcher w = java.util.regex.Pattern.compile("[A-Za-z_][A-Za-z0-9_$#]*").matcher(line[8]);
                while (w.find()) {
                    named.add(w.group().toUpperCase(java.util.Locale.ROOT));
                }
            }
        }
        for (String[] sc : sliceRows("source_columns")) {
            named.add(sourceName.getOrDefault(sc[2], "").toUpperCase(java.util.Locale.ROOT));
        }
        for (String[] t : sliceRows("sql_tables")) {
            String bare = t[4].toUpperCase(java.util.Locale.ROOT);
            if (!bare.equals("DUAL") && !named.contains(bare) && !settled.contains(t[0]) && !citedByLines.contains(t[0])) {
                add("sql_table_not_named", "slice/2/sql_tables.csv", t[0], "the SQL override " + t[1] + " reads " + t[3]
                        + ", which no line of the handout names: add it to depends_on of the lines it affects (sql: or lookup:)");
            }
        }
        for (String[] e : sliceRows("errors")) {
            // A computed item of an SQL override (D118) is covered by the line that quotes it, or by an answered question.
            if (e[0].equals("sql_override") && !settled.contains(e[3]) && !citedByLines.contains(e[3])) {
                add("sql_override_not_described", "slice/2/errors.csv", e[3], e[4] + ". Cite [kb:" + e[3]
                        + "] on the handout line it fills, quoting the item and saying what it does, or ask about it");
            }
            if ((e[0].equals("lineage_stops") || e[0].equals("lineage_break")) && needed.contains(e[3]) && !settled.contains(e[3])) {
                add("logic_not_captured", "slice/2/errors.csv", e[3], e[0] + ": " + e[4]
                        + ". Ask for the missing logic by name in handout.md (an open question citing [kb:" + e[3]
                        + "]) and record the answer");
            }
        }
    }

    /** The chosen mappings, everything below them, and what they depend on that the slice holds, transitively. */
    private Set<String> neededByChosen(Set<String> chosen) throws IOException {
        Map<String, List<String>> children = new HashMap<>();
        for (String[] o : sliceRows("objects")) {
            children.computeIfAbsent(o[4], k -> new ArrayList<>()).add(o[0]);
        }
        Map<String, List<String[]>> depsFrom = new HashMap<>();
        for (String[] d : sliceRows("dependencies")) {
            depsFrom.computeIfAbsent(d[1], k -> new ArrayList<>()).add(d);
        }
        Set<String> needed = new LinkedHashSet<>();
        List<String> work = new ArrayList<>(chosen);
        while (!work.isEmpty()) {
            String id = work.remove(work.size() - 1);
            if (!needed.add(id)) {
                continue;
            }
            work.addAll(children.getOrDefault(id, List.of()));
            for (String[] d : depsFrom.getOrDefault(id, List.of())) {
                work.add(d[2]);
            }
        }
        return needed;
    }

    // ---- step 3: every handout line is confirmed, corrected or open with an answer ------------------------------

    private void stepThree() throws IOException {
        Set<String> lines = new LinkedHashSet<>();
        for (String[] l : csv("handout.csv")) {
            lines.add(l[0]);
        }
        Map<String, Integer> rowsPerLine = new HashMap<>();
        for (String[] r : csv("handout-confirmations.csv")) {
            if (r.length < 3) {
                continue;
            }
            rowsPerLine.merge(r[0], 1, Integer::sum);
            if (!lines.contains(r[0])) {
                add("confirmation", "data/handout-confirmations.csv", r[0], "a confirmation of a line handout.csv does not have");
            }
            List<Cites.Cite> cites = Cites.in(r[2]);
            if (cites.isEmpty()) {
                add("confirmation", "data/handout-confirmations.csv", r[0], "line " + r[0] + " cites nothing; cite the group owner's response");
            }
            switch (r[1]) {
                case "confirmed":
                    break;
                case "corrected":
                case "open": {
                    boolean answered = false;
                    for (Cites.Cite c : cites) {
                        answered |= c.form.equals("answer") && c.value.startsWith("handout-confirmations#");
                    }
                    if (!answered) {
                        add("confirmation", "data/handout-confirmations.csv", r[0], "line " + r[0] + " is " + r[1]
                                + " and cites no answer of handout-confirmations.answers.md");
                    }
                    break;
                }
                default:
                    add("confirmation", "data/handout-confirmations.csv", r[0], "confirmation must be confirmed, corrected or open, found '" + r[1] + "'");
            }
        }
        for (String l : lines) {
            int n = rowsPerLine.getOrDefault(l, 0);
            if (n == 0) {
                add("line_not_confirmed", "data/handout-confirmations.csv", l, "handout line " + l + " has no row");
            } else if (n > 1) {
                add("confirmation", "data/handout-confirmations.csv", l, "handout line " + l + " has " + n + " rows");
            }
        }
        // Every finding of the handout has the owner's verdict, in their words, resting on what they said (D125).
        Map<String, Integer> verdictsPer = new HashMap<>();
        Set<String> findings = new LinkedHashSet<>();
        for (String[] fr : csv("findings.csv")) {
            findings.add(fr[0]);
        }
        for (String[] v : csv("finding-verdicts.csv")) {
            if (v.length < 5) {
                continue;
            }
            verdictsPer.merge(v[0], 1, Integer::sum);
            if (!findings.contains(v[0])) {
                add("finding_verdict", "data/finding-verdicts.csv", v[0], "a verdict on " + v[0] + ", which data/findings.csv does not have");
            }
            if (!VERDICTS.contains(v[1])) {
                add("finding_verdict", "data/finding-verdicts.csv", v[0], v[0] + " has verdict '" + v[1] + "'; allowed: " + VERDICTS);
            }
            if (v[2].trim().isEmpty()) {
                add("finding_verdict", "data/finding-verdicts.csv", v[0], v[0] + ": decided_by is empty: name who gave the verdict"
                        + (v[1].equals("design") ? " and who will decide in the design" : ""));
            }
            if (v[3].trim().isEmpty()) {
                add("finding_verdict", "data/finding-verdicts.csv", v[0], v[0] + ": words is empty: record what they said");
            }
            boolean supplied = false;
            for (Cites.Cite c : Cites.in(v[4])) {
                supplied |= c.form.equals("supplied");
            }
            if (!supplied) {
                add("finding_verdict", "data/finding-verdicts.csv", v[0], v[0] + " cites no [supplied:] response: a verdict rests on"
                        + " something the person said");
            }
        }
        for (String f : findings) {
            int n = verdictsPer.getOrDefault(f, 0);
            if (n == 0) {
                add("finding_without_verdict", "data/finding-verdicts.csv", f, "finding " + f + " has no verdict: the group owner"
                        + " says keep, change or design (data/findings.csv)");
            } else if (n > 1) {
                add("finding_verdict", "data/finding-verdicts.csv", f, f + " has " + n + " verdicts");
            }
        }
    }

    // ---- step 4: the HCM mapping (D135) ------------------------------------------------------------------------
    // Step 4 is worked by Mary from a checklist and decided by the HCM team. The gate checks the two things an
    // author cannot be trusted to check alone: every Fusion name exists, and every quote is in its source.

    private Set<String> mapRows;

    String hcmInput(String file) {
        return Layout.HCM_FILES + file;
    }

    /** A file of the HCM team's mapping for the group, as a person copied it into a tool's group folder. */
    static String response(String file) {
        return Layout.HCM_RESPONSE + file;
    }

    /** The mapping of the group: the HCM team's own file, or its copy in a tool's group folder. */
    String mappingFile() {
        return group.hcm ? "mapping.csv" : response("mapping.csv");
    }

    List<Map<String, String>> hcmRows(String relative) throws IOException {
        List<Map<String, String>> out = new ArrayList<>();
        Path file = group.resolve(relative);
        if (!Files.isRegularFile(file)) {
            return out;
        }
        List<String[]> rows = CsvReader.read(file);
        List<String> header = rows.isEmpty() ? List.of() : Arrays.asList(rows.get(0));
        for (String[] r : rows.isEmpty() ? List.<String[]>of() : rows.subList(1, rows.size())) {
            Map<String, String> m = new HashMap<>();
            for (int i = 0; i < header.size(); i++) {
                m.put(header.get(i), i < r.length ? r[i] : "");
            }
            out.add(m);
        }
        return out;
    }

    /** What a {@code [map:]} citation may name: an R12 column the mapping has a row for. */
    Set<String> mapRows() throws IOException {
        if (mapRows == null) {
            mapRows = new HashSet<>();
            for (Map<String, String> r : hcmRows(mappingFile())) {
                mapRows.add(r.get("source_column_id"));
            }
        }
        return mapRows;
    }

    /** The Fusion table and column a mapping row ends on: the HCM team's correction when it gave one. */
    static String[] target(Map<String, String> m) {
        boolean corrected = !m.getOrDefault("correct_fusion_table", "").trim().isEmpty();
        return new String[] {(corrected ? m.get("correct_fusion_table") : m.getOrDefault("fusion_table", "")).trim(),
            (corrected ? m.get("correct_fusion_column") : m.getOrDefault("fusion_column", "")).trim()};
    }

    static final List<String> EVIDENCE = List.of("evidence_id", "source_column_id", "file", "quote");

    /**
     * Check 2: every quote is in its source, word for word ({@link inf2py.core.Quotes}). {@code evidence.csv} quotes
     * the HCM team's own files; {@code evidence-ref.csv}, which is never committed, quotes Oracle documents under
     * {@code ref/}.
     */
    private void quotes(String csv, boolean oracle) throws IOException {
        if (!group.exists(csv)) {
            return;
        }
        List<String[]> all = CsvReader.read(group.resolve(csv));
        if (all.isEmpty() || !Arrays.asList(all.get(0)).equals(EVIDENCE)) {
            add("csv_columns", csv, "", csv + " must have exactly the columns " + EVIDENCE);
            return;
        }
        for (Map<String, String> e : hcmRows(csv)) {
            String id = e.get("evidence_id");
            String file = e.get("file").replace('\\', '/');
            boolean inRef = file.startsWith(Layout.HCM_REF);
            if (!file.startsWith(Layout.HCM_FILES) || file.contains("..") || inRef != oracle) {
                add("quote", csv, id, oracle ? "file must be an Oracle document under " + Layout.HCM_REF
                        : "file must be a collected file under " + Layout.HCM_FILES + " (an Oracle document under ref/ is quoted in"
                                + " evidence-ref.csv, which is not committed)");
                continue;
            }
            if (!group.exists(file)) {
                add("quote", csv, id, "the file " + file + " does not exist");
                continue;
            }
            String text = new String(Files.readAllBytes(group.resolve(file)), java.nio.charset.StandardCharsets.UTF_8);
            if (!inf2py.core.Quotes.holds(text, inf2py.core.Quotes.isHtml(file), e.get("quote"))) {
                add("quote", csv, id, "the quote is not found word for word in " + file);
            }
        }
    }

    private void stepFour() throws IOException {
        if (!group.exists(Layout.R12_REQUEST)) {
            add("request_missing", Layout.R12_REQUEST, "", "the R12 columns of the group are not here: the tool's team writes them"
                    + " with hcm-request and a person copies handover/r12-columns.csv to " + Layout.R12_REQUEST);
        }
        // Check 1: every Fusion table and column named exists in the Fusion column list.
        String list = Layout.HCM_KB + "fusion/columns.csv";
        Set<String> tables = new HashSet<>();
        Set<String> columns = new HashSet<>();
        for (Map<String, String> c : hcmRows(list)) {
            tables.add(c.get("table").trim().toUpperCase(java.util.Locale.ROOT));
            columns.add((c.get("table").trim() + "." + c.get("column").trim()).toUpperCase(java.util.Locale.ROOT));
        }
        if (columns.isEmpty()) {
            add("fusion_list_missing", list, "", "the Fusion column list is not there or is empty: run hcm-import-fusion");
            return;
        }
        for (Map<String, String> m : hcmRows("mapping.csv")) {
            String row = m.get("r12_table") + "." + m.get("r12_column") + (m.get("part").isEmpty() ? "" : " part " + m.get("part"));
            for (String[] name : List.of(new String[] {m.get("fusion_table").trim(), m.get("fusion_column").trim(), "proposed"},
                    new String[] {m.get("correct_fusion_table").trim(), m.get("correct_fusion_column").trim(), "corrected"})) {
                if (name[0].isEmpty() && name[1].isEmpty()) {
                    continue;
                }
                if (!columns.contains((name[0] + "." + name[1]).toUpperCase(java.util.Locale.ROOT))) {
                    add("fusion_name", "mapping.csv", row, "the " + name[2] + " Fusion column " + name[0] + "." + name[1]
                            + " is not in the Fusion column list");
                }
            }
        }
        for (Map<String, String> j : hcmRows("join-paths.csv")) {
            if (!tables.contains(j.get("fusion_table").trim().toUpperCase(java.util.Locale.ROOT))) {
                add("fusion_name", "join-paths.csv", j.get("r12_table") + " " + j.get("seq"), "the Fusion table " + j.get("fusion_table")
                        + " is not in the Fusion column list");
            }
        }
        // The same check on the extract request (D136): what the HCM team is asked to deliver must exist.
        for (Map<String, String> x : hcmRows("extract-request.csv")) {
            String name = x.getOrDefault("fusion_table", "").trim() + "." + x.getOrDefault("fusion_column", "").trim();
            if (!columns.contains(name.toUpperCase(java.util.Locale.ROOT))) {
                add("fusion_name", "extract-request.csv", name, "the Fusion column " + name + " is not in the Fusion column list");
            }
        }
        quotes("evidence.csv", false);
        quotes("evidence-ref.csv", true);
    }

    /** The kinds an as-is must describe or list as not described (Story 5.4, decision D104). */
    static final Set<String> DESCRIBED_KINDS = Set.of("transformation", "port", "connector", "workflow_link", "odi_component",
            "odi_attribute", "odi_connection", "odi_step", "odi_load_plan_step");

    private void stepFive() throws IOException {
        for (String f : List.of("mapping.csv")) {
            if (!group.exists(response(f))) {
                add("hcm_mapping_missing", response(f), "", "the HCM team's mapping for the group is not here: the HCM team writes"
                        + " it with hcm-response and a person copies its handover/hcm folder to " + Layout.HCM_RESPONSE);
            }
        }
        // The mapping must be of the R12 list as it is now: the list may have changed since it was handed over.
        Set<String> mapped = new HashSet<>();
        for (Map<String, String> r : hcmRows(response("mapping.csv"))) {
            mapped.add(r.get("source_column_id"));
        }
        if (group.exists(response("mapping.csv"))) {
            for (String[] r : csv("r12-list.csv")) {
                if (!mapped.contains(r[0])) {
                    add("hcm_mapping_stale", response("mapping.csv"), r[0], "an R12 list column the HCM team's mapping"
                            + " does not hold: run hcm-request again and hand the new list over");
                }
            }
        }
        // Everything cited anywhere in the as-is.
        Set<String> cited = new HashSet<>();
        for (Cites.Cite c : Cites.in(joinedParts("as-is") + "\n" + joinedParts("handout"))) {
            if (c.form.equals("kb")) {
                cited.add(c.value);
            }
        }
        Map<String, String> notDescribed = new HashMap<>();
        for (String[] r : csv("as-is-not-described.csv")) {
            if (r.length >= 2) {
                if (r[1].trim().isEmpty()) {
                    add("as_is_not_described", "data/as-is-not-described.csv", r[0], "a row left out with no reason");
                }
                notDescribed.put(r[0], r[1]);
                if (!kbKeys().contains(r[0])) {
                    add("as_is_not_described", "data/as-is-not-described.csv", r[0], "names no row of slice/5/");
                }
            }
        }
        Map<String, String> reason = new HashMap<>();
        for (String[] m : sliceRows("group_members")) {
            reason.put(m[0], m[2]);
        }
        for (String[] o : sliceRows("objects")) {
            String why = reason.getOrDefault(o[0], "");
            if (DESCRIBED_KINDS.contains(o[1]) && !why.startsWith("context: ") && !cited.contains(o[0]) && !notDescribed.containsKey(o[0])) {
                add("as_is_missing", Layout.parts("as-is") + "/", o[0], "a " + o[1] + " of the group neither cited in the as-is nor listed in as-is-not-described.csv");
            }
        }
        // Pre- and post-session SQL (D124) runs around the load: the as-is must describe it, citing it.
        Set<String> settledFive = settledByAnswers("as-is");
        for (String[] e : sliceRows("errors")) {
            if (e[0].equals("sql_pre_post") && !cited.contains(e[3]) && !settledFive.contains(e[3])) {
                add("pre_post_sql_not_described", "slice/5/errors.csv", e[3], e[4] + ". Describe it in the as-is, citing [kb:"
                        + e[3] + "]");
            }
        }
        // A to-be row for a target column a finding affects cites the finding, whose verdict it follows (D125).
        Map<String, String> lineTarget = new HashMap<>();
        for (String[] l : csv("handout.csv")) {
            lineTarget.put(l[0], l.length > 1 ? l[1] : "");
        }
        Map<String, Set<String>> findingsOf = new HashMap<>();
        for (String[] fr : csv("findings.csv")) {
            for (String l : fr.length > 2 ? fr[2].split("\\s*\\|\\s*") : new String[0]) {
                findingsOf.computeIfAbsent(lineTarget.getOrDefault(l, ""), k -> new LinkedHashSet<>()).add(fr[0]);
            }
        }
        for (String[] r : csv("to-be.csv")) {
            for (String fid : findingsOf.getOrDefault(r[0], Set.of())) {
                if (r.length < 5 || !r[4].contains("[finding:" + fid + "]")) {
                    add("finding_not_followed", "data/to-be.csv", r[0], "finding " + fid + " affects this column: cite [finding:" + fid
                            + "] and follow its verdict (data/finding-verdicts.csv)");
                }
            }
        }
        // The to-be: every target column the chosen mappings write, one row each, its sources in the landing layout.
        Set<String> chosen = new HashSet<>();
        for (String[] m : sliceRows("group_members")) {
            if (m[2].equals("chosen")) {
                chosen.add(m[0]);
            }
        }
        Set<String> targets = new HashSet<>();
        for (String[] d : sliceRows("dependencies")) {
            if (chosen.contains(d[1]) && (d[3].equals("writes_target") || d[3].equals("writes_datastore"))) {
                targets.add(d[2]);
            }
        }
        Set<String> tcols = new LinkedHashSet<>();
        for (String[] t : sliceRows("target_columns")) {
            if (targets.contains(t[2])) {
                tcols.add(t[0]);
            }
        }
        // What the new code may read: the Fusion columns the HCM team's mapping ends on.
        Set<String> layout = new HashSet<>();
        for (Map<String, String> l : hcmRows(response("mapping.csv"))) {
            String[] t = target(l);
            if (!t[0].isEmpty()) {
                layout.add((t[0] + "." + t[1]).toUpperCase(java.util.Locale.ROOT));
            }
        }
        Map<String, Integer> rowsPer = new HashMap<>();
        for (String[] r : csv("to-be.csv")) {
            if (r.length < 5) {
                continue;
            }
            rowsPer.merge(r[0], 1, Integer::sum);
            if (!tcols.contains(r[0])) {
                add("to_be", "data/to-be.csv", r[0], "not a target column of the group");
            }
            if (r[1].trim().isEmpty()) {
                add("to_be", "data/to-be.csv", r[0], "a target column with no rule");
            }
            boolean hasMap = false;
            for (Cites.Cite c : Cites.in(r[4])) {
                hasMap |= c.form.equals("map");
            }
            for (String ref : r[2].isEmpty() ? new String[0] : r[2].split("\\|")) {
                if (!layout.contains(ref.trim().toUpperCase(java.util.Locale.ROOT))) {
                    add("to_be_source", "data/to-be.csv", r[0], "the source " + ref + " is not a Fusion column the HCM mapping ends on ("
                            + response("mapping.csv") + ")");
                }
            }
            if (!r[2].isEmpty() && !hasMap) {
                add("to_be", "data/to-be.csv", r[0], "a row with sources cites no row of the HCM mapping ([map:<source_column_id>])");
            }
            if (Cites.in(r[4]).isEmpty()) {
                add("to_be", "data/to-be.csv", r[0], "a row that cites nothing");
            }
        }
        for (String t : tcols) {
            if (!rowsPer.containsKey(t)) {
                add("to_be_missing", "data/to-be.csv", t, "a target column of the group with no row in to-be.csv");
            } else if (rowsPer.get(t) > 1) {
                add("to_be", "data/to-be.csv", t, "a target column with " + rowsPer.get(t) + " rows; write one, describing every mapping that writes it");
            }
        }
    }
}
