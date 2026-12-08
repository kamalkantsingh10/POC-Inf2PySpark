package inf2py.slice;

import inf2py.core.Layout;
import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.Estate;
import inf2py.core.Kb;
import inf2py.core.Options;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.core.UsageException;
import inf2py.in.kb.CsvReader;
import inf2py.in.kb.KbFolder;
import inf2py.out.KbWriter;
import inf2py.out.NotOurFolderException;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * {@code slice <kb folder> --step <token> --group <group folder> [--r12-list <csv> | --rows <csv>]
 * [--packet-limit <characters>] [--timestamp <value>]} (FR-9, AD-11): writes
 * {@code <group folder>/slice/<step>/}, with the Knowledge Base's file names and columns and only the slice's
 * rows, {@code group_members.csv}, {@code units.csv} and one packet per unit under {@code packets/}.
 *
 * <p>The group folder is always given: it is where the slice is written, and it holds {@code group.csv}. The
 * selection is {@code group.csv} unless {@code --r12-list} or {@code --rows} names another. The manifest's time is
 * the Knowledge Base's own, unless {@code --timestamp} is given, so cutting again on unchanged input writes the same
 * bytes.
 */
public final class SliceCommand implements Command {

    public static final int DEFAULT_PACKET_LIMIT = 100_000;
    /** The step tokens this version can cut (AD-15); the later steps' slices come with their epics. */
    static final List<String> STEPS = List.of("1", "2", "3", "4", "5", "6-design");
    private static final Set<String> NOT_COPIED = Set.of("schema_tables", "schema", "manifest", "coverage",
            "errors", "unparsed", "group_members", "units");

    private final String jarName;
    private final PrintStream out;

    public SliceCommand(String jarName) {
        this(jarName, new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public SliceCommand(String jarName, PrintStream out) {
        this.jarName = jarName;
        this.out = out;
    }

    @Override
    public String usage() {
        return "slice <kb folder> --step <step> --group <group folder> [--r12-list <csv> | --rows <csv>] [--packet-limit <n>] [--timestamp <value>]";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        Options options = new Options(args, Set.of("step", "group", "r12-list", "rows", "packet-limit", "timestamp"));
        if (options.positional.size() != 1) {
            throw new UsageException("give one Knowledge Base folder");
        }
        String step = options.get("step", "");
        if (step.isEmpty()) {
            throw new UsageException("give --step <step>, one of " + String.join(", ", STEPS));
        }
        if (!STEPS.contains(step)) {
            throw new UsageException("step '" + step + "' cannot be sliced by this version; steps: " + String.join(", ", STEPS));
        }
        if (!options.has("group")) {
            throw new UsageException("give --group <group folder>, such as infa/<group>: the slice is written to <group>/slice/<step>/");
        }
        if (options.has("r12-list") && options.has("rows")) {
            throw new UsageException("give at most one of --r12-list and --rows");
        }
        int limit = limit(options);
        KbFolder kb = KbFolder.open(Paths.get(options.positional.get(0)));
        if (kb.isSlice()) {
            throw new UsageException(kb.folder + " is a slice; cut slices from the whole Knowledge Base");
        }
        Path group = Paths.get(options.get("group", ""));
        Path groupAbs = group.toAbsolutePath().normalize();
        String groupName = groupAbs.getFileName() == null ? "" : groupAbs.getFileName().toString();
        if (!groupName.matches("[a-z0-9][a-z0-9-]*")) {
            throw new UsageException("group folder name '" + groupName + "' must be lower-case letters, digits and hyphens");
        }
        Path estateFolder = groupAbs.getParent();
        String estateOfGroup = estateFolder == null || estateFolder.getFileName() == null ? "" : estateFolder.getFileName().toString();
        if (!estateOfGroup.equals(kb.estate)) {
            throw new UsageException("the group folder must be " + kb.estate + "/<group> for this Knowledge Base"
                    + " (estates are independent, AD-5); got " + group);
        }

        Selection selection = new Selection(kb);
        Map<String, String> manifestExtra = new LinkedHashMap<>();
        String selectionKind;
        Path selectionFile;
        if (options.has("r12-list")) {
            selectionKind = "r12-list";
            selectionFile = Paths.get(options.get("r12-list", ""));
            selection.lineage(r12Objects(kb, readColumn(selectionFile, "source_column_id"), selection));
        } else if (options.has("rows")) {
            selectionKind = "rows";
            selectionFile = Paths.get(options.get("rows", ""));
            selection.rows(readColumn(selectionFile, "row_id"));
        } else {
            selectionKind = "group";
            selectionFile = group.resolve(Layout.data("group.csv"));
            selection.group(readColumn(selectionFile, "mapping_id"), kb);
        }
        if (selection.members.isEmpty() && selection.missing.isEmpty()) {
            throw new UsageException(selectionFile + " selects nothing");
        }
        Path handout = group.resolve(Layout.data("handout.csv"));
        if (step.equals("3") && !Files.isRegularFile(handout)) {
            throw new UsageException("step 3 reads " + handout + ", which does not exist; step 2 writes it");
        }

        Path folder = group.resolve("slice").resolve(step);
        try {
            KbWriter.checkFolder(folder);
        } catch (NotOurFolderException e) {
            throw new UsageException(e.getMessage());
        }
        Kb slice = new Kb(kb.estate);
        copyTables(kb, selection, slice);
        for (String id : selection.missing) {
            slice.error("selection_not_found", selectionFile == null ? "" : selectionFile.getFileName().toString(), "", id,
                    "named by the selection, but the Knowledge Base has no such row");
        }
        Table members = slice.add(SliceTables.GROUP_MEMBERS);
        for (Map.Entry<String, String> e : selection.members.entrySet()) {
            members.row().set("row_id", e.getKey()).set("object_id", e.getKey()).set("reason", e.getValue()).add();
        }

        Units units = new Units(kb, selection, new Packets(kb, selection), limit, kb.estate, groupName, step);
        List<Units.Unit> cut = units.cut(step, handout);
        Table unitTable = slice.add(SliceTables.UNITS);
        for (Units.Unit u : cut) {
            unitTable.row().set("unit_id", u.id).set("position", u.position).set("title", u.title)
                    .set("object_id", u.objectId).set("packet", "packets/" + u.id + ".txt")
                    .set("characters", u.text.length()).add();
            if (u.text.length() > limit) {
                slice.error("oversize_unit_part", "", "packets/" + u.id + ".txt", u.objectId, "this packet has "
                        + u.text.length() + " characters, over the limit of " + limit + ": either one block in it (an object"
                        + " with everything below it, never split inside) is larger than the limit, or the unit needs so"
                        + " many parts that the summary of the other parts does not fit; raise --packet-limit");
            }
        }

        manifestExtra.put("step", step);
        manifestExtra.put("selection", selectionKind);
        manifestExtra.put("selection_file", selectionFile == null ? "" : selectionFile.getFileName().toString());
        manifestExtra.put("selection_sha256", selectionFile == null ? "" : Estate.sha256(Files.readAllBytes(selectionFile)));
        manifestExtra.put("packet_limit", Integer.toString(limit));
        manifestExtra.put("group", groupName);
        manifestExtra.put("kb_manifest_sha256", Estate.sha256(Files.readAllBytes(kb.folder.resolve("manifest.csv"))));
        if (step.equals("3")) {
            manifestExtra.put("handout_sha256", Estate.sha256(Files.readAllBytes(handout)));
        }
        for (Map.Entry<String, String> e : manifestExtra.entrySet()) {
            slice.manifest("slice", e.getKey(), e.getValue());
        }
        String timestamp = options.has("timestamp") ? options.get("timestamp", "") : kb.manifestValue("timestamp", "");
        try {
            KbWriter.write(folder, slice, jarName, timestamp);
        } catch (NotOurFolderException e) {
            throw new UsageException(e.getMessage());
        }
        writePackets(folder, cut);

        // Errors the Knowledge Base already had are carried for the agent to read; only the slice's own problems
        // (a selection row not found, an oversize packet) make the exit code 3 (decision D64).
        int own = 0;
        for (String[] e : slice.errors().rows()) {
            if (e[0].equals("selection_not_found") || e[0].equals("oversize_unit_part")) {
                own++;
            }
        }
        out.println("slice " + step + " of " + groupName + ": " + selection.members.size() + " objects, "
                + cut.size() + " units, " + selection.missing.size() + " not found, " + own + " slice errors, "
                + (slice.errors().size() - own) + " Knowledge Base errors carried -> " + folder);
        return own == 0 ? Cli.OK : Cli.FINDINGS;
    }

    private static int limit(Options options) throws UsageException {
        if (!options.has("packet-limit")) {
            return DEFAULT_PACKET_LIMIT;
        }
        try {
            int limit = Integer.parseInt(options.get("packet-limit", ""));
            if (limit < 1000) {
                throw new UsageException("--packet-limit must be at least 1000 characters");
            }
            return limit;
        } catch (NumberFormatException e) {
            throw new UsageException("--packet-limit must be a whole number of characters");
        }
    }

    /** The values of one column of a CSV file the agent or the Operator wrote, in file order, blanks left out. */
    static List<String> readColumn(Path file, String column) throws UsageException, IOException {
        if (!Files.isRegularFile(file)) {
            throw new UsageException("selection file not found: " + file);
        }
        List<String[]> rows = CsvReader.read(file);
        if (rows.isEmpty()) {
            throw new UsageException(file + " is empty; it needs a header with " + column);
        }
        int c = Arrays.asList(rows.get(0)).indexOf(column);
        if (c < 0) {
            throw new UsageException(file + " has no column " + column + "; its header is " + Arrays.toString(rows.get(0)));
        }
        List<String> values = new ArrayList<>();
        for (String[] row : rows.subList(1, rows.size())) {
            if (c < row.length && !row[c].trim().isEmpty() && !values.contains(row[c])) {
                values.add(row[c]);
            }
        }
        return values;
    }

    /** For {@code --r12-list}: each listed source column's object, its source, and the last lineage hop from it. */
    private static Map<String, String> r12Objects(KbFolder kb, List<String> scols, Selection selection) throws IOException {
        Map<String, String[]> byId = new LinkedHashMap<>();
        for (String[] r : kb.rows("source_columns")) {
            byId.put(r[0], r);
        }
        Map<String, String> out = new LinkedHashMap<>();
        Set<String> fields = new HashSet<>();
        for (String id : scols) {
            String[] r = byId.get(id);
            if (r == null) {
                selection.addMissing(id);
                continue;
            }
            out.put(r[1], Selection.CHOSEN);
            out.putIfAbsent(r[2], "lineage of " + id);
            fields.add(r[1]);
        }
        for (String[] h : kb.rows("column_lineage")) {
            if (fields.contains(h[3])) {
                out.putIfAbsent(h[4], "lineage of " + h[3]);
            }
        }
        // The target columns those hops lead to, so their target_columns rows can be cited.
        Set<String> tcols = new HashSet<>();
        for (String[] h : kb.rows("column_lineage")) {
            if (fields.contains(h[3])) {
                tcols.add(h[1]);
            }
        }
        for (String[] t : kb.rows("target_columns")) {
            if (tcols.contains(t[0])) {
                out.putIfAbsent(t[1], "lineage of " + t[0]);
                out.putIfAbsent(t[2], "lineage of " + t[0]);
            }
        }
        return out;
    }

    /** Copies every table of the Knowledge Base, keeping only the slice's rows (see {@link #keep}). */
    private static void copyTables(KbFolder kb, Selection selection, Kb slice) throws IOException {
        Set<String> tcols = new HashSet<>();
        for (String[] t : kb.rows("target_columns")) {
            if (selection.members.containsKey(t[1])) {
                tcols.add(t[0]);
            }
        }
        for (TableDef def : kb.defs().values()) {
            if (NOT_COPIED.contains(def.name) || !kb.has(def.name)) {
                continue;
            }
            Table table = slice.add(def);
            for (String[] row : kb.rows(def.name)) {
                if (keep(def, row, selection.members.keySet(), tcols)) {
                    addRaw(table, row);
                }
            }
        }
        TableDef errors = kb.def("errors");
        for (String[] row : kb.rows("errors")) {
            String objectId = row[errors.index("object_id")];
            // Duplicate identifiers are reported again by the writer for the slice's own tables.
            if (selection.members.containsKey(objectId) && !row[0].equals("duplicate_identifier")) {
                slice.errors().row().set("kind", row[0]).set("file", row[1]).set("location", row[2])
                        .set("object_id", row[3]).set("message", row[4]).add();
            }
        }
        // unparsed.csv describes source files, not objects: every row is kept (decision D62).
        for (String[] row : kb.rows("unparsed")) {
            slice.unparsed().row().set("file", row[0]).set("path", row[1]).set("node_type", row[2])
                    .set("count", row[3]).set("example", row[4]).add();
        }
    }

    private static void addRaw(Table table, String[] row) {
        Table.Row r = table.row();
        List<String> header = table.def.header();
        for (int i = 0; i < header.size(); i++) {
            r.set(header.get(i), i < row.length ? row[i] : "");
        }
        r.add();
    }

    /**
     * Which rows a slice keeps: a row whose Row identifier is a member's; a dependency from a member; an entity of a
     * member target; the target and source columns of member fields; a lineage hop of a kept target column whose
     * objects are all members.
     */
    static boolean keep(TableDef def, String[] row, Set<String> members, Set<String> tcols) {
        switch (def.name) {
            case "dependencies":
                return members.contains(row[def.index("from_id")]);
            case "entities":
                return members.contains(row[def.index("target_id")]);
            case "target_columns":
            case "source_columns":
                return members.contains(row[def.index("object_id")]);
            case "column_lineage": {
                String from = row[def.index("from_object_id")];
                return tcols.contains(row[def.index("target_column_id")]) && (from.isEmpty() || members.contains(from))
                        && members.contains(row[def.index("to_object_id")]);
            }
            default: {
                int key = def.index("row_id");
                return key >= 0 && members.contains(row[key]);
            }
        }
    }

    /** Replaces {@code packets/} with this cut's packets (only after the folder rule has passed). */
    private static void writePackets(Path folder, List<Units.Unit> units) throws IOException {
        Path packets = folder.resolve("packets");
        if (Files.isDirectory(packets)) {
            List<Path> old;
            try (Stream<Path> list = Files.list(packets)) {
                old = list.filter(p -> p.getFileName().toString().matches("\\d{4}\\.txt"))
                        .sorted(Comparator.comparing(Path::toString)).collect(Collectors.toList());
            }
            for (Path p : old) {
                Files.delete(p);
            }
        }
        Files.createDirectories(packets);
        for (Units.Unit u : units) {
            Files.write(packets.resolve(u.id + ".txt"), u.text.getBytes(StandardCharsets.UTF_8));
        }
    }
}
