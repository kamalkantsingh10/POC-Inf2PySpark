package inf2py.in.kb;

import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.UsageException;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@code find <folder> <table> --id <id> | --name <pattern> | --where <column>=<value>} (AD-12): prints a header
 * and at most 50 matching rows, each with a citation column ready to copy, then {@code more: <n>} when more
 * matched. The same command is in every jar; it reads a Knowledge Base or a slice through its schema files.
 */
public final class FindCommand implements Command {

    public static final int LIMIT = 50;
    private final PrintStream out;

    public FindCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public FindCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "find (<slice folder> <table> | <kb folder> <table> --step 1 | <work or HCM csv file>) (--id <row id> | --name <pattern with * and ?> | --where <column>=<value>)";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        List<String> positional = new ArrayList<>();
        String mode = null;
        String value = null;
        String step = "";
        for (int i = 0; i < args.size(); i++) {
            String a = args.get(i);
            if (a.equals("--step")) {
                if (i + 1 >= args.size() || !step.isEmpty()) {
                    throw new UsageException("--step needs one value");
                }
                step = args.get(++i);
            } else if (a.equals("--id") || a.equals("--name") || a.equals("--where")) {
                if (mode != null) {
                    throw new UsageException("give exactly one of --id, --name, --where");
                }
                if (i + 1 >= args.size()) {
                    throw new UsageException(a + " needs a value");
                }
                mode = a.substring(2);
                value = args.get(++i);
            } else if (a.startsWith("--")) {
                throw new UsageException("unknown option " + a);
            } else {
                positional.add(a);
            }
        }
        if (positional.size() == 1 && positional.get(0).endsWith(".csv") && mode != null) {
            return findInFile(Paths.get(positional.get(0)), mode, value);
        }
        if (positional.size() != 2 || mode == null) {
            throw new UsageException("give a folder, a table and one of --id, --name, --where");
        }
        Path folder = Paths.get(positional.get(0));
        String table = positional.get(1);
        if (!Files.isRegularFile(folder.resolve("schema_tables.csv")) || !Files.isRegularFile(folder.resolve("manifest.csv"))) {
            throw new UsageException(folder + " is not a Knowledge Base or slice folder (no schema_tables.csv and manifest.csv)");
        }
        // A whole Knowledge Base is read only by step 1, which looks up the mappings the Operator names (AD-12, Story 3.1);
        // every other step reads its own slice.
        if (!KbFolder.open(folder).isSlice() && !step.equals("1")) {
            throw new UsageException(folder + " is a whole Knowledge Base: find reads it only with --step 1 (picking a group);"
                    + " every other step uses find on its slice, <group folder>/slice/<step>/");
        }
        List<String> tables = new ArrayList<>();
        String key = "";
        for (String[] row : rows(folder, "schema_tables")) {
            tables.add(row[0]);
            if (row[0].equals(table)) {
                key = row[4];
            }
        }
        if (!tables.contains(table)) {
            throw new UsageException("no table '" + table + "'. Tables: " + String.join(", ", tables));
        }
        List<String[]> all = CsvReader.read(folder.resolve(table + ".csv"));
        List<String> header = Arrays.asList(all.get(0));
        int column;
        Pattern pattern = null;
        if (mode.equals("id")) {
            column = header.indexOf(key);
            if (column < 0) {
                throw new UsageException("table '" + table + "' has no Row identifier; use --where. Columns: " + String.join(", ", header));
            }
        } else if (mode.equals("name")) {
            column = header.indexOf("name");
            if (column < 0) {
                throw new UsageException("table '" + table + "' has no name column; use --where. Columns: " + String.join(", ", header));
            }
            pattern = glob(value);
        } else {
            int eq = value.indexOf('=');
            if (eq <= 0) {
                throw new UsageException("--where needs <column>=<value>");
            }
            column = header.indexOf(value.substring(0, eq));
            if (column < 0) {
                throw new UsageException("table '" + table + "' has no column '" + value.substring(0, eq) + "'. Columns: "
                        + String.join(", ", header));
            }
            value = value.substring(eq + 1);
        }
        int keyColumn = key.isEmpty() ? -1 : header.indexOf(key);
        List<String[]> matched = new ArrayList<>();
        int total = 0;
        for (String[] row : all.subList(1, all.size())) {
            String cell = row[column];
            boolean match = pattern != null ? pattern.matcher(cell).matches() : cell.equals(value);
            if (match) {
                total++;
                if (matched.size() < LIMIT) {
                    String[] withCitation = Arrays.copyOf(row, row.length + 1);
                    withCitation[row.length] = keyColumn < 0 ? "" : Citations.kb(row[keyColumn]);
                    matched.add(withCitation);
                }
            }
        }
        List<String> outHeader = new ArrayList<>(header);
        outHeader.add("citation");
        out.print(CsvWriter.render(outHeader, matched));
        if (total > LIMIT) {
            out.println("more: " + (total - LIMIT));
        }
        out.flush();
        return Cli.OK;
    }

    /**
     * {@code find} over one CSV file a step or the HCM step writes (Story 4.6): the mapping sheet, join paths, picks.
     * The Row identifier is the {@code row_id} column when there is one; a mapping-sheet row is cited {@code [map:]}.
     */
    private int findInFile(Path file, String mode, String value) throws UsageException, IOException {
        if (!Files.isRegularFile(file)) {
            throw new UsageException("file not found: " + file);
        }
        List<String[]> all = CsvReader.read(file);
        if (all.isEmpty()) {
            throw new UsageException(file + " is empty");
        }
        List<String> header = Arrays.asList(all.get(0));
        int key = header.indexOf("row_id");
        boolean map = file.getFileName().toString().equals("mapping-sheet.csv");
        int column;
        Pattern pattern = null;
        if (mode.equals("id")) {
            column = key;
            if (column < 0) {
                throw new UsageException(file.getFileName() + " has no row_id column; use --where. Columns: " + String.join(", ", header));
            }
        } else if (mode.equals("name")) {
            column = header.indexOf("name");
            if (column < 0) {
                throw new UsageException(file.getFileName() + " has no name column; use --where. Columns: " + String.join(", ", header));
            }
            pattern = glob(value);
        } else {
            int eq = value.indexOf('=');
            if (eq <= 0) {
                throw new UsageException("--where needs <column>=<value>");
            }
            column = header.indexOf(value.substring(0, eq));
            if (column < 0) {
                throw new UsageException(file.getFileName() + " has no column '" + value.substring(0, eq) + "'. Columns: " + String.join(", ", header));
            }
            value = value.substring(eq + 1);
        }
        List<String[]> matched = new ArrayList<>();
        int total = 0;
        for (String[] row : all.subList(1, all.size())) {
            String cell = column < row.length ? row[column] : "";
            if (pattern != null ? pattern.matcher(cell).matches() : cell.equals(value)) {
                total++;
                if (matched.size() < LIMIT) {
                    String[] withCitation = Arrays.copyOf(row, header.size() + 1);
                    for (int i = 0; i < withCitation.length; i++) {
                        withCitation[i] = withCitation[i] == null ? "" : withCitation[i];
                    }
                    withCitation[header.size()] = key < 0 ? "" : map ? "[map:" + Citations.escape(row[key]) + "]" : Citations.kb(row[key]);
                    matched.add(withCitation);
                }
            }
        }
        List<String> outHeader = new ArrayList<>(header);
        outHeader.add("citation");
        out.print(CsvWriter.render(outHeader, matched));
        if (total > LIMIT) {
            out.println("more: " + (total - LIMIT));
        }
        out.flush();
        return Cli.OK;
    }

    private static List<String[]> rows(Path folder, String table) throws IOException {
        List<String[]> all = CsvReader.read(folder.resolve(table + ".csv"));
        return all.subList(1, all.size());
    }

    /** A name pattern: '*' any run of characters, '?' one character; case is ignored; nothing else is special. */
    static Pattern glob(String pattern) {
        StringBuilder regex = new StringBuilder();
        for (char c : pattern.toCharArray()) {
            if (c == '*') {
                regex.append(".*");
            } else if (c == '?') {
                regex.append('.');
            } else {
                regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);
    }
}
