package inf2py.hcm;

import inf2py.core.Layout;
import inf2py.core.UsageException;
import inf2py.in.kb.CsvReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Where the files of step 4 are (AD-17, D129): the files people collect in {@code knowledge/estates/hcm/}, with the
 * reference documents in its {@code ref/}; the files every group shares in {@code hcm/master/}; and one folder per
 * group, {@code hcm/<group>/}. One set of HCM files serves Informatica and ODI alike. Paths are resolved from the
 * project root, the folder holding {@code knowledge/} and {@code hcm/}.
 */
public final class HcmFiles {

    public final Path root;
    public final Path inputs;
    public final Path out;
    /** Built once from the collected files: {@code knowledge/kb/hcm/} (the Fusion column list, the threshold). */
    public final Path kb;
    public final Path ref;

    private HcmFiles(Path root) {
        this.root = root;
        this.inputs = root.resolve(Layout.HCM_FILES);
        this.out = root.resolve(Layout.HCM_SHARED);
        this.kb = root.resolve(Layout.HCM_KB);
        this.ref = root.resolve(Layout.HCM_REF);
    }

    /** The HCM files, from the project root (the working folder, or {@code --root}). */
    public static HcmFiles of(String rootOption) throws UsageException {
        Path root = Paths.get(rootOption.isEmpty() ? "" : rootOption).toAbsolutePath().normalize();
        if (!Files.isDirectory(root.resolve(Layout.HCM_FILES))) {
            throw new UsageException("no HCM files: " + root.resolve(Layout.HCM_FILES)
                    + " does not exist (see " + Layout.HCM_QUERIES + "README.md)");
        }
        return new HcmFiles(root);
    }

    public Path groupOut(String group) {
        return root.resolve(Layout.HCM).resolve(group);
    }

    /** A CSV file's rows as maps by column name, header checked; empty when the file is missing and optional. */
    public static List<Map<String, String>> read(Path file, List<String> columns, boolean required, List<String> problems)
            throws IOException {
        List<Map<String, String>> out = new ArrayList<>();
        if (!Files.isRegularFile(file)) {
            if (required) {
                problems.add(file + " is missing");
            }
            return out;
        }
        List<String[]> rows = CsvReader.read(file);
        if (rows.isEmpty()) {
            problems.add(file + " is empty; it needs the header " + columns);
            return out;
        }
        List<String> header = Arrays.asList(rows.get(0));
        for (String c : columns) {
            if (!header.contains(c)) {
                problems.add(file + " has no column " + c + "; its header is " + header);
                return out;
            }
        }
        for (int i = 1; i < rows.size(); i++) {
            String[] r = rows.get(i);
            Map<String, String> m = new LinkedHashMap<>();
            for (int c = 0; c < header.size(); c++) {
                m.put(header.get(c), c < r.length ? r[c] : "");
            }
            out.add(m);
        }
        return out;
    }

    /** Upper case, trimmed: R12 and Fusion names are compared this way. */
    public static String key(String name) {
        return name.trim().toUpperCase(Locale.ROOT);
    }

    /** The kind of a data type: text, number, date or other (guard G2). */
    public static String typeKind(String dataType) {
        String t = key(dataType);
        if (t.isEmpty()) {
            return "";
        }
        if (t.startsWith("VARCHAR") || t.startsWith("CHAR") || t.startsWith("NVARCHAR") || t.startsWith("NCHAR")
                || t.equals("V") || t.equals("C") || t.equals("STRING") || t.equals("CLOB") || t.equals("TEXT")) {
            return "text";
        }
        if (t.startsWith("NUMBER") || t.equals("N") || t.startsWith("DECIMAL") || t.startsWith("INTEGER")
                || t.startsWith("FLOAT") || t.equals("I") || t.startsWith("NUMERIC")) {
            return "number";
        }
        if (t.startsWith("DATE") || t.startsWith("TIMESTAMP") || t.equals("D") || t.equals("T")) {
            return "date";
        }
        return "other";
    }

    /** The words of a name or description, for token overlap: upper case, split on anything not a letter or digit. */
    public static List<String> tokens(String text) {
        List<String> out = new ArrayList<>();
        for (String t : key(text).split("[^A-Z0-9]+")) {
            if (t.length() > 1 && !out.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    /** Jaccard overlap of two token lists, 0 to 1. */
    public static double overlap(List<String> a, List<String> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        int both = 0;
        for (String t : a) {
            if (b.contains(t)) {
                both++;
            }
        }
        return (double) both / (a.size() + b.size() - both);
    }

    /** A confidence written with two decimals (conventions). */
    public static String conf(double c) {
        double v = Math.max(0, Math.min(1, c));
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
