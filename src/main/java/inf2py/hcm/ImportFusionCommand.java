package inf2py.hcm;

import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.Options;
import inf2py.core.Text;
import inf2py.core.UsageException;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * {@code hcm-import-fusion <estate> [--root <project folder>]} (FR-16, Story 4.2): writes
 * {@code knowledge/kb/hcm/fusion/columns.csv}, the only Fusion names step 4 may use, from the column list
 * exported from Fusion ({@code knowledge/estates/hcm/fusion/columns-export.csv}, option B), from an offline copy of
 * Tables and Views for HCM ({@code fusion-pages/*.html}, option A), or both. Never touches the network.
 *
 * <p>When both are given, a column found in only one is kept and listed in {@code fusion/errors.csv} as a difference,
 * and a description missing from the export is taken from the page. Audit tables (name ending {@code _}) are skipped.
 * A page that cannot be read is an error row and the run goes on.
 */
public final class ImportFusionCommand implements Command {

    static final List<String> ERRORS = List.of("kind", "file", "location", "object", "message");
    static final List<String> EXPORT = List.of("table", "column", "data_type", "length", "not_null", "comments");
    private final PrintStream out;

    public ImportFusionCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public ImportFusionCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "hcm-import-fusion [--root <project folder>]";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        Options o = new Options(args, Set.of("root"));
        if (!o.positional.isEmpty()) {
            throw new UsageException("hcm-import-fusion takes no argument: one set of HCM files serves every group");
        }
        HcmFiles f = HcmFiles.of(o.get("root", ""));
        Path release = f.inputs.resolve("fusion/release.txt");
        if (!Files.isRegularFile(release)) {
            throw new UsageException(release + " is missing: one line with the Fusion release (About This Application)");
        }
        String rel = Files.readAllLines(release, StandardCharsets.UTF_8).stream().map(String::trim).filter(s -> !s.isEmpty())
                .findFirst().orElse("");
        List<String[]> errors = new ArrayList<>();
        Map<String, String[]> fromExport = new TreeMap<>(Text::compare);
        Path export = f.inputs.resolve("fusion/columns-export.csv");
        boolean haveExport = Files.isRegularFile(export);
        if (haveExport) {
            List<String> problems = new ArrayList<>();
            for (Map<String, String> r : HcmFiles.read(export, EXPORT, true, problems)) {
                if (r.get("table").trim().endsWith("_")) {
                    continue;
                }
                fromExport.put(HcmFiles.key(r.get("table")) + "." + HcmFiles.key(r.get("column")), new String[] {
                    HcmFiles.key(r.get("table")), HcmFiles.key(r.get("column")), r.get("data_type"), r.get("length"),
                    r.get("not_null"), r.get("comments"), "", rel, "export"});
            }
            for (String p : problems) {
                errors.add(new String[] {"bad_export", "fusion/columns-export.csv", "", "", p});
            }
        }
        Map<String, String[]> fromPages = new TreeMap<>(Text::compare);
        Path pages = f.inputs.resolve("fusion-pages");
        List<Path> pageFiles = new ArrayList<>();
        if (Files.isDirectory(pages)) {
            try (Stream<Path> walk = Files.walk(pages)) {
                pageFiles = walk.filter(p -> Files.isRegularFile(p) && p.toString().toLowerCase(Locale.ROOT).matches(".*\\.html?$"))
                        .sorted().collect(Collectors.toList());
            }
        }
        for (Path p : pageFiles) {
            String page = pages.relativize(p).toString().replace('\\', '/');
            try {
                List<String[]> cols = parsePage(new String(Files.readAllBytes(p), StandardCharsets.UTF_8), page, rel);
                if (cols.isEmpty()) {
                    errors.add(new String[] {"unreadable_page", "fusion-pages/" + page, "", "",
                        "no table name and columns table found (a header with Name and Datatype)"});
                }
                for (String[] c : cols) {
                    if (!c[0].endsWith("_")) {
                        fromPages.put(c[0] + "." + c[1], c);
                    }
                }
            } catch (RuntimeException e) {
                errors.add(new String[] {"unreadable_page", "fusion-pages/" + page, "", "", e.getMessage()});
            }
        }
        if (!haveExport && pageFiles.isEmpty()) {
            throw new UsageException("no Fusion column list: give fusion/columns-export.csv (option B) or fusion-pages/ (option A) in " + f.inputs);
        }
        Map<String, String[]> all = new TreeMap<>(Text::compare);
        all.putAll(fromPages);
        for (Map.Entry<String, String[]> e : fromExport.entrySet()) {
            String[] row = e.getValue().clone();
            String[] page = fromPages.get(e.getKey());
            if (page != null) {
                if (row[5].isEmpty()) {
                    row[5] = page[5];
                }
                row[6] = page[6];
                row[8] = "export, " + page[8];
            }
            all.put(e.getKey(), row);
        }
        if (haveExport && !pageFiles.isEmpty()) {
            for (String k : fromExport.keySet()) {
                if (!fromPages.containsKey(k)) {
                    errors.add(new String[] {"only_in_export", "fusion/columns-export.csv", "", k, "in the export, not in the pages"});
                }
            }
            for (String k : fromPages.keySet()) {
                if (!fromExport.containsKey(k)) {
                    errors.add(new String[] {"only_in_pages", "fusion-pages/" + fromPages.get(k)[8], "", k, "in the pages, not in the export"});
                }
            }
        }
        CsvWriter.write(f.kb.resolve("fusion/columns.csv"), Inputs.FUSION_COLUMNS, new ArrayList<>(all.values()));
        CsvWriter.write(f.kb.resolve("fusion/errors.csv"), ERRORS, errors);
        out.println("hcm-import-fusion: " + all.size() + " columns (" + fromExport.size() + " from the export, "
                + fromPages.size() + " from " + pageFiles.size() + " pages), release " + rel + ", " + errors.size() + " errors -> "
                + f.kb.resolve("fusion/columns.csv"));
        return errors.isEmpty() ? Cli.OK : Cli.FINDINGS;
    }

    private static final Pattern TABLE = Pattern.compile("(?is)<table\\b.*?</table>");
    private static final Pattern ROW = Pattern.compile("(?is)<tr\\b.*?</tr>");
    private static final Pattern CELL = Pattern.compile("(?is)<t([hd])\\b[^>]*>(.*?)</t[hd]>");
    private static final Pattern TITLE = Pattern.compile("(?is)<(title|h1)\\b[^>]*>(.*?)</\\1>");
    private static final Pattern NAME = Pattern.compile("\\b([A-Z][A-Z0-9_$#]{2,})\\b");

    /**
     * The columns of one saved Tables and Views page: the table's name from the page's title or first heading, and the
     * rows of the first table whose header holds {@code Name} and {@code Datatype}. The layout is assumed from Oracle's
     * pages as described in the note; a page laid out otherwise is reported, not guessed (decision D89).
     */
    static List<String[]> parsePage(String html, String page, String release) {
        String table = "";
        Matcher t = TITLE.matcher(html);
        while (t.find() && table.isEmpty()) {
            Matcher n = NAME.matcher(text(t.group(2)));
            if (n.find()) {
                table = n.group(1);
            }
        }
        List<String[]> out = new ArrayList<>();
        if (table.isEmpty()) {
            return out;
        }
        Matcher tables = TABLE.matcher(html);
        while (tables.find()) {
            Matcher rows = ROW.matcher(tables.group());
            Map<String, Integer> header = null;
            while (rows.find()) {
                List<String> cells = new ArrayList<>();
                Matcher c = CELL.matcher(rows.group());
                while (c.find()) {
                    cells.add(text(c.group(2)));
                }
                if (header == null) {
                    Map<String, Integer> h = new LinkedHashMap<>();
                    for (int i = 0; i < cells.size(); i++) {
                        h.put(cells.get(i).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", ""), i);
                    }
                    if (h.containsKey("name") && h.containsKey("datatype")) {
                        header = h;
                    }
                    continue;
                }
                String column = cell(cells, header, "name");
                if (column.isEmpty()) {
                    continue;
                }
                out.add(new String[] {table, HcmFiles.key(column), cell(cells, header, "datatype"), cell(cells, header, "length"),
                    yes(cell(cells, header, "notnull")), cell(cells, header, "comments"), cell(cells, header, "flexfieldmapping"),
                    release, page});
            }
            if (header != null) {
                break;
            }
        }
        return out;
    }

    private static String cell(List<String> cells, Map<String, Integer> header, String name) {
        Integer i = header.get(name);
        return i == null || i >= cells.size() ? "" : cells.get(i);
    }

    private static String yes(String v) {
        String k = v.trim().toLowerCase(Locale.ROOT);
        return k.isEmpty() ? "" : k.equals("yes") || k.equals("y") || k.equals("true") || k.equals("not null") ? "Y" : "N";
    }

    /** Text of an HTML fragment: tags removed, the common entities decoded, runs of white space made one space. */
    static String text(String html) {
        String s = html.replaceAll("(?is)<br\\s*/?>", " ").replaceAll("(?s)<[^>]*>", "");
        Matcher num = Pattern.compile("&#(\\d+);").matcher(s);
        StringBuilder b = new StringBuilder();
        while (num.find()) {
            num.appendReplacement(b, Matcher.quoteReplacement(new String(Character.toChars(Integer.parseInt(num.group(1))))));
        }
        num.appendTail(b);
        s = b.toString().replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&");
        return s.replaceAll("\\s+", " ").trim();
    }
}
