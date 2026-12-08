package inf2py.slice;

import inf2py.core.Kind;
import inf2py.core.Kinds;
import inf2py.core.TableDef;
import inf2py.core.Text;
import inf2py.in.kb.Citations;
import inf2py.in.kb.KbFolder;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Renders the facts of a slice as text blocks for packets (AD-11): each row with its non-empty columns, values
 * kept character for character, and its citation on the block's first line. A block is the smallest piece a
 * split may move: one object with everything below it (a transformation with its ports), never less.
 */
final class Packets {

    /** One block of a packet: what it holds, its citation, and its text. */
    static final class Block {
        final String title;
        final String citation;
        final String text;

        Block(String title, String citation, String text) {
            this.title = title;
            this.citation = citation;
            this.text = text;
        }
    }

    private static final Set<String> SKIPPED = Set.of("row_id", "parent_id");
    private final KbFolder kb;
    private final Selection selection;
    private final Map<String, String> nativeTableOf = new HashMap<>();
    private final Map<String, String> nameOf = new HashMap<>();
    private final Map<String, Map<String, List<String[]>>> nativeRows = new HashMap<>();
    private final Map<String, Integer> kindOrder = new HashMap<>();
    /** Source field or ODI column to its source column row (shared layer), so a hop can cite the source column. */
    private final Map<String, String> scolOf = new HashMap<>();

    Packets(KbFolder kb, Selection selection) throws IOException {
        this.kb = kb;
        this.selection = selection;
        for (String[] o : kb.rows("objects")) {
            nativeTableOf.put(o[0], o[2]);
            nameOf.put(o[0], o[3]);
        }
        for (String[] sc : kb.rows("source_columns")) {
            scolOf.putIfAbsent(sc[1], sc[0]);
        }
        int i = 0;
        for (Kind k : Kinds.all()) {
            kindOrder.put(k.word, i++);
        }
    }

    String name(String id) {
        return nameOf.getOrDefault(id, id);
    }

    /** The object's own row, without what is below it. */
    Block objectRow(String id, int depth) throws IOException {
        String kind = selection.kind(id);
        StringBuilder text = new StringBuilder();
        text.append(heading(depth)).append(' ').append(kind).append(' ').append(name(id)).append("  ")
                .append(Citations.kb(id)).append('\n');
        String table = nativeTableOf.getOrDefault(id, "");
        List<String[]> rows = nativeRows(table, id);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.size() > 1) {
                // Two rows with one identifier are both written (AD-8); errors.csv has the duplicate_identifier row.
                text.append("(row ").append(i + 1).append(" of ").append(rows.size()).append(" with this identifier)\n");
            }
            appendColumns(text, kb.def(table), rows.get(i));
        }
        return new Block(kind + " " + name(id), Citations.kb(id), text.toString());
    }

    /** The object and everything below it that is in the slice, depth first, as one block. */
    Block subtree(String id, int depth) throws IOException {
        StringBuilder text = new StringBuilder();
        appendSubtree(text, id, depth);
        return new Block(selection.kind(id) + " " + name(id), Citations.kb(id), text.toString());
    }

    private void appendSubtree(StringBuilder text, String id, int depth) throws IOException {
        text.append(objectRow(id, depth).text);
        for (String child : orderedChildren(id)) {
            appendSubtree(text, child, depth + 1);
        }
    }

    /** The children of an object that are in the slice, in registry order of their kinds, then by position. */
    List<String> orderedChildren(String id) throws IOException {
        List<String> children = new ArrayList<>();
        for (String c : selection.children(id)) {
            if (selection.members.containsKey(c)) {
                children.add(c);
            }
        }
        Map<String, Long> position = new HashMap<>();
        for (String c : children) {
            position.put(c, position(c));
        }
        children.sort((a, b) -> {
            int ka = kindOrder.getOrDefault(selection.kind(a), Integer.MAX_VALUE);
            int kb2 = kindOrder.getOrDefault(selection.kind(b), Integer.MAX_VALUE);
            if (ka != kb2) {
                return Integer.compare(ka, kb2);
            }
            int p = Long.compare(position.get(a), position.get(b));
            return p != 0 ? p : Text.compare(a, b);
        });
        return children;
    }

    /** Every object below this one that is in the slice. */
    Set<String> subtreeIds(String id) {
        Set<String> out = new LinkedHashSet<>();
        List<String> work = new ArrayList<>(List.of(id));
        while (!work.isEmpty()) {
            String c = work.remove(work.size() - 1);
            if (out.add(c)) {
                for (String child : selection.children(c)) {
                    if (selection.members.containsKey(child)) {
                        work.add(child);
                    }
                }
            }
        }
        return out;
    }

    /** A row of any table, rendered like an object's row, cited by the table's key. */
    Block tableRow(String table, String[] row, String title, int depth) {
        TableDef def = kb.def(table);
        int key = def.index(def.keyColumn());
        String citation = key < 0 ? "" : Citations.kb(row[key]);
        StringBuilder text = new StringBuilder();
        text.append(heading(depth)).append(' ').append(title).append("  ").append(citation).append('\n');
        appendColumns(text, def, row);
        return new Block(title, citation, text.toString());
    }

    /** Several rows as one block under a heading (lineage of one target column, the dependencies of a unit). */
    Block rowsBlock(String heading, String citation, String table, Collection<String[]> rows, int depth) {
        TableDef def = kb.def(table);
        int key = def.index(def.keyColumn());
        StringBuilder text = new StringBuilder();
        text.append(heading(depth)).append(' ').append(heading).append(citation.isEmpty() ? "" : "  " + citation).append('\n');
        for (String[] row : rows) {
            text.append(heading(depth + 1)).append(' ').append(table).append(" row  ")
                    .append(key < 0 ? "" : Citations.kb(row[key])).append('\n');
            appendColumns(text, def, row);
        }
        return new Block(heading, citation, text.toString());
    }

    /**
     * Lineage hops of one target column, one line each in hop order: the hop's citation, where the value comes
     * from and where it goes, each cited, then the expression on that hop exactly as extracted.
     */
    Block hopsBlock(String heading, String citation, List<String[]> hops, int depth) {
        StringBuilder text = new StringBuilder();
        text.append(heading(depth)).append(' ').append(heading).append("  ").append(citation).append('\n');
        for (String[] h : hops) {
            text.append("hop ").append(h[2]).append("  ").append(Citations.kb(h[0])).append("  from ")
                    .append(h[3].isEmpty() ? "(where the value starts)" : name(h[3]) + " " + Citations.kb(h[3]))
                    .append(scolOf.containsKey(h[3]) ? " (source column " + Citations.kb(scolOf.get(h[3])) + ")" : "")
                    .append("  to ").append(name(h[4])).append(' ').append(Citations.kb(h[4])).append('\n');
            if (!h[5].isEmpty()) {
                text.append(h[5].indexOf('\n') >= 0 ? "expression:\n<<<\n" + h[5] + "\n>>>\n" : "expression: " + h[5] + "\n");
            }
        }
        return new Block(heading, citation, text.toString());
    }

    /** Dependency rows, one line each: what kind of dependency, on what, cited. */
    Block dependenciesBlock(String heading, List<String[]> deps, int depth) {
        StringBuilder text = new StringBuilder();
        text.append(heading(depth)).append(' ').append(heading).append('\n');
        for (String[] d : deps) {
            text.append(name(d[1])).append(' ').append(d[3]).append(' ').append(name(d[2])).append("  ")
                    .append(Citations.kb(d[2])).append("  (dependency ").append(Citations.kb(d[0])).append(")\n");
        }
        return new Block(heading, "", text.toString());
    }

    private void appendColumns(StringBuilder text, TableDef def, String[] row) {
        for (int i = 0; i < def.columns.size() && i < row.length; i++) {
            String column = def.columns.get(i).name;
            String value = row[i];
            if (SKIPPED.contains(column) || value.isEmpty()) {
                continue;
            }
            if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
                // Exact text: the value sits alone between the two fence lines, nothing added or trimmed.
                text.append(column).append(":\n<<<\n").append(value).append("\n>>>\n");
            } else {
                text.append(column).append(": ").append(value).append('\n');
            }
        }
    }

    private long position(String id) throws IOException {
        String table = nativeTableOf.getOrDefault(id, "");
        List<String[]> rows = nativeRows(table, id);
        if (rows.isEmpty()) {
            return Long.MAX_VALUE;
        }
        String[] row = rows.get(0);
        int p = kb.def(table).index("position");
        if (p < 0 || row[p].isEmpty()) {
            return Long.MAX_VALUE;
        }
        try {
            return Long.parseLong(row[p]);
        } catch (NumberFormatException e) {
            return Long.MAX_VALUE;
        }
    }

    /** The native rows with this identifier: one, or more when the identifier is duplicated (AD-8). */
    List<String[]> nativeRows(String table, String id) throws IOException {
        if (table.isEmpty() || !kb.has(table)) {
            return List.of();
        }
        Map<String, List<String[]>> rows = nativeRows.get(table);
        if (rows == null) {
            rows = new HashMap<>();
            int key = kb.def(table).index("row_id");
            for (String[] r : kb.rows(table)) {
                rows.computeIfAbsent(r[key], k -> new ArrayList<>()).add(r);
            }
            nativeRows.put(table, rows);
        }
        return rows.getOrDefault(id, List.of());
    }

    String nativeTable(String id) {
        return nativeTableOf.getOrDefault(id, "");
    }

    private static String heading(int depth) {
        return "=".repeat(Math.max(2, depth + 2));
    }
}
