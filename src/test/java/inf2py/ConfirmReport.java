package inf2py;

import inf2py.in.kb.CsvReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes the extractor confirmation report (Stories 1.9 and 2.5, FR-26): per estate and object type, the count
 * in the source and the count in the Knowledge Base, every difference with its explanation, the errors and the
 * not-read rows, and a byte-identical rerun check. Run with ./build.sh confirm-infa (or confirm-odi).
 */
public final class ConfirmReport {

    private ConfirmReport() {
    }

    public static void main(String[] args) throws Exception {
        String tool = args.length > 0 ? args[0] : "infa";
        if (tool.equals("odi")) {
            odi();
            return;
        }
        List<String> estates = List.of("infa-sample", "infa-sample-2");
        StringBuilder md = new StringBuilder();
        String stamp = "2026-11-26T00:00:00Z";
        md.append("---\ntitle: Knowledge Base confirmation — Informatica extractor\nstatus: awaiting Operator confirmation\n---\n\n");
        md.append("# Knowledge Base confirmation — Informatica extractor\n\n");
        md.append("Written by `./build.sh confirm-infa` (Story 1.9, FR-26), jar version ").append(inf2py.core.Version.VALUE)
                .append(". It compares what each sample export holds with what the Knowledge Base holds, object type by object type, ")
                .append("explains every difference, and checks that a rerun gives byte-identical files. There is no earlier extractor to compare with, ")
                .append("so the export itself is the reference.\n\n");
        md.append("Three counts are compared per object type: **raw**, a plain text count of `<TAG` start tags in the files (outside comments), ")
                .append("made without any XML parser; **found**, the count the extractor's parser observed (`coverage.csv`); and ")
                .append("**written** + **merged**, the rows in the Knowledge Base plus the identical repeats written once (build decision D17).\n\n");
        boolean allExplained = true;
        for (String estate : estates) {
            Path source = Paths2.root().resolve("knowledge/raw-inputs/infa/" + estate);
            Path a = Paths2.temp("confirm").resolve(estate);
            Path b = Paths2.temp("confirm").resolve(estate);
            Paths2.Run run = Paths2.jar("inf2py-infa", Paths2.root(), "extract", source.toString(), "--out", a.toString(), "--timestamp", stamp);
            Paths2.jar("inf2py-infa", Paths2.root(), "extract", source.toString(), "--out", b.toString(), "--timestamp", stamp);
            md.append("## ").append(estate).append("\n\n");
            md.append("Command: `java -jar build/inf2py-infa.jar extract knowledge/raw-inputs/infa/").append(estate).append("` → exit code ")
                    .append(run.exit).append(".\n\n> ").append(run.out.trim().replace(a.toString(), "knowledge/csv/" + estate)).append("\n\n");
            Map<String, Integer> raw = rawCounts(source);
            md.append("| Object type | Table | Raw | Found | Written | Merged | Difference | Explanation |\n|---|---|---|---|---|---|---|---|\n");
            for (String[] row : rows(a, "coverage")) {
                String type = row[0];
                int found = Integer.parseInt(row[2]);
                int diff = Integer.parseInt(row[5]);
                String tag = type.contains(" under ") ? type.substring(0, type.indexOf(" under ")) : type;
                Integer r = raw.get(tag);
                if (type.contains(" under ")) {
                    int sum = 0;
                    for (String[] other : rows(a, "coverage")) {
                        if (other[0].startsWith(tag + " under ")) {
                            sum += Integer.parseInt(other[2]);
                        }
                    }
                    found = sum; // raw counts are per tag; compare with the sum over the tag's parents
                }
                String rawText = type.equals("prm parameter") ? "(lines)" : type.contains(" under ") ? r + " (all parents)" : String.valueOf(r == null ? 0 : r);
                String explanation;
                if (!type.equals("prm parameter") && (r == null || r != found)) {
                    explanation = "**raw and parser counts differ — not explained**";
                    allExplained = false;
                } else if (diff != 0) {
                    explanation = explainDifference(a, type);
                    if (explanation.isEmpty()) {
                        explanation = "**not explained**";
                        allExplained = false;
                    }
                } else if (!row[4].equals("0")) {
                    explanation = "the same object exported in more than one file, identical in every column, written once";
                } else {
                    explanation = "";
                }
                md.append("| `").append(type).append("` | ").append(row[1].isEmpty() ? "—" : "`" + row[1] + "`").append(" | ")
                        .append(rawText).append(" | ").append(row[2]).append(" | ").append(row[3]).append(" | ").append(row[4])
                        .append(" | ").append(row[5]).append(" | ").append(explanation).append(" |\n");
            }
            List<String[]> errors = rows(a, "errors");
            md.append("\n**Errors (").append(errors.size()).append(").** Each is explained below: a fault in the sample export, or a place where lineage cannot be followed (D34).\n\n");
            if (!errors.isEmpty()) {
                md.append("| Kind | Object | Message | Why |\n|---|---|---|---|\n");
                for (String[] e : errors) {
                    md.append("| `").append(e[0]).append("` | `").append(e[3].replace("|", "\\|")).append("` | ")
                            .append(e[4].replace("|", "\\|")).append(" | ").append(why(e)).append(" |\n");
                }
            }
            List<String[]> unparsed = rows(a, "unparsed");
            md.append("\n**Not read (").append(unparsed.size()).append(" rows in `unparsed.csv`).**");
            if (unparsed.isEmpty()) {
                md.append(" Nothing.\n");
            } else {
                md.append("\n\n| File | Path | Type | Count | Example |\n|---|---|---|---|---|\n");
                for (String[] u : unparsed) {
                    String example = u[4].replace("\n", " ").replace("|", "\\|");
                    md.append("| ").append(u[0]).append(" | `").append(u[1]).append("` | ").append(u[2]).append(" | ").append(u[3])
                            .append(" | ").append(example.length() > 80 ? example.substring(0, 80) + "…" : example).append(" |\n");
                }
                md.append("\nComments and lines that are not `name=value` hold no data the export defines; they are listed so nothing is dropped silently.\n");
            }
            List<String> differing = compare(a, b);
            md.append("\n**Rerun.** Extracted twice with `--timestamp ").append(stamp).append("`: ")
                    .append(differing.isEmpty() ? "all " + count(a) + " files byte-identical." : "**files differ: " + differing + "**")
                    .append("\n\n");
            allExplained &= differing.isEmpty();
        }
        md.append("## Result\n\n").append(allExplained
                ? "Every object type's raw count equals the parser's count, and every difference between the source and the Knowledge Base is explained. Reruns are byte-identical.\n\n"
                : "**Some differences are not explained; see the tables above.**\n\n");
        md.append("## Operator confirmation\n\n")
                .append("Epic 1 is not done until the Operator has read this report and confirmed it here (Story 1.9).\n\n")
                .append("- Confirmed by: _(not yet confirmed)_\n- Date:\n- Notes:\n");
        Path report = Paths2.root().resolve("Documents/implementation-artifacts/kb-confirmation-infa.md");
        String old = Files.exists(report) ? Files.readString(report) : "";
        if (old.contains("## Operator confirmation") && !old.contains("_(not yet confirmed)_")) {
            String confirmation = old.substring(old.indexOf("## Operator confirmation"));
            md.setLength(md.indexOf("## Operator confirmation"));
            md.append(confirmation);
            md.append("\n_The report above was regenerated after this confirmation; check that it still says what was confirmed._\n");
        }
        Files.write(report, md.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("wrote " + Paths2.root().relativize(report) + (allExplained ? " (all differences explained)" : " (UNEXPLAINED DIFFERENCES)"));
        if (!allExplained) {
            System.exit(3);
        }
    }

    /** Objects per class, counted in the raw text of ODI exports without an XML parser. */
    static Map<String, Integer> rawOdiCounts(Path estate) throws Exception {
        Map<String, Integer> counts = new TreeMap<>();
        Pattern object = Pattern.compile("<Object\\s+class=\"([^\"]+)\"");
        for (Path f : Paths2.filesUnder(estate, ".xml")) {
            String text = new String(Files.readAllBytes(f), StandardCharsets.ISO_8859_1).replaceAll("(?s)<!--.*?-->", "")
                    .replaceAll("(?s)<!\\[CDATA\\[.*?]]>", "");
            Matcher m = object.matcher(text);
            while (m.find()) {
                String cls = m.group(1);
                counts.merge(cls.substring(cls.lastIndexOf('.') + 1), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Story 2.5: the ODI extractor's confirmation report. */
    static void odi() throws Exception {
        String stamp = "2026-11-26T00:00:00Z";
        StringBuilder md = new StringBuilder();
        md.append("---\ntitle: Knowledge Base confirmation — ODI extractor\nstatus: awaiting Operator confirmation\n---\n\n");
        md.append("# Knowledge Base confirmation — ODI extractor\n\n");
        md.append("Written by `./build.sh confirm-odi` (Story 2.5, FR-26), jar version ").append(inf2py.core.Version.VALUE)
                .append(". ODI publishes no schema for its export, so the reader was built from the exports themselves, and this report is the proof of what it covers: ")
                .append("per object class, the count in the source and in the Knowledge Base, every difference with its explanation, every class and field not read, the errors, and a byte-identical rerun check.\n\n");
        md.append("Counts per class: **raw**, `<Object class=…>` occurrences counted in the raw text without an XML parser; **found**, what the reader observed; ")
                .append("**written** + **merged**, the rows in the Knowledge Base plus the identical repeats written once (D56). ")
                .append("For the two text classes, written means texts placed in their owners' rows (D53).\n\n");
        boolean ok = true;
        Path corpus = java.nio.file.Paths.get(System.getProperty("user.home"), "etl-corpus", "checkmate-odi");
        List<Path> estates = new ArrayList<>();
        estates.add(Paths2.root().resolve("knowledge/raw-inputs/odi/odi-sample"));
        if (Files.isDirectory(corpus)) {
            estates.add(corpus);
        }
        for (Path source : estates) {
            boolean isCorpus = source.equals(corpus);
            String name = source.getFileName().toString();
            Path a = Paths2.temp("confirm").resolve(name);
            Path b = Paths2.temp("confirm").resolve(name);
            Paths2.Run run = Paths2.jar("inf2py-odi", Paths2.root(), "extract", source.toString(), "--out", a.toString(), "--timestamp", stamp);
            Paths2.jar("inf2py-odi", Paths2.root(), "extract", source.toString(), "--out", b.toString(), "--timestamp", stamp);
            md.append("## ").append(name).append(isCorpus ? " (wider test corpus, `~/etl-corpus/`, no licence: counts and class names only)" : "").append("\n\n");
            md.append("Command: `java -jar build/inf2py-odi.jar extract ").append(isCorpus ? "~/etl-corpus/" + name : "knowledge/raw-inputs/odi/" + name)
                    .append("` → exit code ").append(run.exit).append(".\n\n> ")
                    .append(run.out.trim().replace(a.toString(), "knowledge/csv/" + name).replace(source.toString(), name)).append("\n\n");
            Map<String, Integer> raw = rawOdiCounts(source);
            Map<String, Integer> listed = new TreeMap<>();
            for (String[] u : rows(a, "unparsed")) {
                if (u[2].equals("class")) {
                    String cls = u[1].contains(" (") ? u[1].substring(0, u[1].indexOf(" (")) : u[1];
                    listed.merge(cls, Integer.parseInt(u[3]), Integer::sum);
                }
            }
            md.append("| Class | Table | Raw | Found | Written | Merged | Difference | Explanation |\n|---|---|---|---|---|---|---|---|\n");
            for (String[] row : rows(a, "coverage")) {
                int found = Integer.parseInt(row[2]);
                int diff = Integer.parseInt(row[5]);
                Integer r = raw.get(row[0]);
                String why;
                if (r == null || r != found) {
                    why = "**raw and reader counts differ — not explained**";
                    ok = false;
                } else if (diff != 0 && listed.getOrDefault(row[0], 0) == diff) {
                    why = row[0].equals("SnpTxtHeader") || row[0].equals("SnpMtxt") ? diff + " text(s) no object points at, listed in `unparsed.csv`"
                            : "not read, by decision D52 (as amended by D110); listed in `unparsed.csv` with its count";
                } else if (diff != 0) {
                    why = "**not explained**";
                    ok = false;
                } else if (row[0].equals("SnpFKXRef")) {
                    why = "read to resolve each file's internal numbers (D110); no table of its own";
                } else if (!row[4].equals("0")) {
                    why = "the same object exported in more than one file, identical in every field, written once";
                } else {
                    why = "";
                }
                String table = row[0].equals("SnpTrt") ? "`odi_knowledge_modules`, `odi_procedures`"
                        : row[0].equals("SnpTxtHeader") || row[0].equals("SnpMtxt") ? "(owners' text columns)" : row[1].isEmpty() ? "—" : "`" + row[1] + "`";
                md.append("| `").append(row[0]).append("` | ").append(table).append(" | ").append(r)
                        .append(" | ").append(row[2]).append(" | ").append(row[3]).append(" | ").append(row[4]).append(" | ").append(row[5])
                        .append(" | ").append(why).append(" |\n");
            }
            Map<String, Integer> fields = new TreeMap<>();
            for (String[] u : rows(a, "unparsed")) {
                if (u[2].equals("field")) {
                    fields.merge(u[1], Integer.parseInt(u[3]), Integer::sum);
                }
            }
            md.append("\n**Fields not read:** ").append(fields.isEmpty() ? "none." : "").append("\n");
            for (Map.Entry<String, Integer> e : fields.entrySet()) {
                md.append("- `").append(e.getKey()).append("`: ").append(e.getValue()).append("\n");
            }
            List<String[]> errors = rows(a, "errors");
            Map<String, Integer> byKind = new TreeMap<>();
            for (String[] e : errors) {
                byKind.merge(e[0] + (isCorpus ? " in " + e[2] : ""), 1, Integer::sum);
            }
            md.append("\n**Errors (").append(errors.size()).append(").**");
            if (isCorpus) {
                md.append(" By kind and table:\n\n");
                for (Map.Entry<String, Integer> e : byKind.entrySet()) {
                    md.append("- `").append(e.getKey()).append("`: ").append(e.getValue()).append("\n");
                }
                md.append("\nThe corpus holds the same objects exported more than once from different repositories or at different times: duplicates differ in ")
                        .append("audit fields (`last_date`, `int_version`) or internal numbers, so they are reported, not merged. ")
                        .append("The unresolved references are topology Actions exported without their action group (open point O13).\n");
            } else if (!errors.isEmpty()) {
                md.append("\n\n| Kind | Object | Message |\n|---|---|---|\n");
                for (String[] e : errors) {
                    md.append("| `").append(e[0]).append("` | `").append(e[3]).append("` | ").append(e[4].replace("|", "\\|")).append(" |\n");
                }
                md.append("\nEach is a sequence an expression uses that the export does not hold: its definition is needed at step 5.\n");
            } else {
                md.append(" None.\n");
            }
            List<String> differing = compare(a, b);
            md.append("\n**Rerun.** Extracted twice with `--timestamp ").append(stamp).append("`: ")
                    .append(differing.isEmpty() ? "all " + count(a) + " files byte-identical." : "**files differ: " + differing + "**").append("\n\n");
            ok &= differing.isEmpty();
        }
        if (!Files.isDirectory(corpus)) {
            md.append("## Wider test corpus\n\n`~/etl-corpus/checkmate-odi` is not present on this machine: skipped (not a failure).\n\n");
        }
        md.append("## Result\n\n").append(ok ? "Every class's raw count equals the reader's, and every difference is explained. Reruns are byte-identical.\n\n"
                : "**Some differences are not explained; see the tables above.**\n\n");
        md.append("## Operator confirmation\n\nEpic 2 is not done until the Operator has read this report and confirmed it here (Story 2.5).\n\n")
                .append("- Confirmed by: _(not yet confirmed)_\n- Date:\n- Notes:\n");
        Path report = Paths2.root().resolve("Documents/implementation-artifacts/kb-confirmation-odi.md");
        String old = Files.exists(report) ? Files.readString(report) : "";
        if (old.contains("## Operator confirmation") && !old.contains("_(not yet confirmed)_")) {
            md.setLength(md.indexOf("## Operator confirmation"));
            md.append(old.substring(old.indexOf("## Operator confirmation")));
            md.append("\n_The report above was regenerated after this confirmation; check that it still says what was confirmed._\n");
        }
        Files.write(report, md.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("wrote " + Paths2.root().relativize(report) + (ok ? " (all differences explained)" : " (UNEXPLAINED DIFFERENCES)"));
        if (!ok) {
            System.exit(3);
        }
    }

    private static String explainDifference(Path kb, String type) throws Exception {
        int n = 0;
        for (String[] u : rows(kb, "unparsed")) {
            if (u[2].equals("element") && (u[1].endsWith("/" + type) || u[1].equals(type))) {
                n += Integer.parseInt(u[3]);
            }
        }
        return n == 0 ? "" : n + " element(s) not read into a table, each listed in `unparsed.csv`";
    }

    private static String why(String[] e) {
        switch (e[0]) {
            case "duplicate_identifier":
                return "several elements with one name where the export should have unique names; all rows are written";
            case "unresolved_reference":
                return "the export refers to an object it does not contain";
            case "no_instances":
                return "the sample's mappings have no INSTANCE elements, which a PowerCenter export always has";
            case "lineage_stops":
                return "a transformation whose logic is not in its ports (build decision D34); to be described from its definition at step 5";
            case "lineage_break":
                return "a link the lineage needs is missing in the export";
            default:
                return "";
        }
    }

    /** Start tags per element name, counted in the raw text outside comments, without an XML parser. */
    static Map<String, Integer> rawCounts(Path estate) throws Exception {
        Map<String, Integer> counts = new TreeMap<>();
        Pattern tag = Pattern.compile("<([A-Za-z_][A-Za-z0-9_.\\-]*)[\\s/>]");
        for (Path f : Paths2.filesUnder(estate, ".xml")) {
            String text = new String(Files.readAllBytes(f), StandardCharsets.UTF_8).replaceAll("(?s)<!--.*?-->", "")
                    .replaceAll("(?s)<!\\[CDATA\\[.*?]]>", "");
            Matcher m = tag.matcher(text);
            while (m.find()) {
                counts.merge(m.group(1), 1, Integer::sum);
            }
        }
        return counts;
    }

    static List<String[]> rows(Path kb, String table) throws Exception {
        List<String[]> all = CsvReader.read(kb.resolve(table + ".csv"));
        return all.subList(1, all.size());
    }

    static List<String> compare(Path a, Path b) throws Exception {
        List<String> differing = new ArrayList<>();
        List<Path> files = Paths2.filesUnder(a, "");
        for (Path f : files) {
            Path other = b.resolve(a.relativize(f));
            if (!Files.exists(other) || !Arrays.equals(Files.readAllBytes(f), Files.readAllBytes(other))) {
                differing.add(a.relativize(f).toString());
            }
        }
        if (Paths2.filesUnder(b, "").size() != files.size()) {
            differing.add("(file count)");
        }
        return differing;
    }

    static int count(Path folder) throws Exception {
        return Paths2.filesUnder(folder, "").size();
    }
}
