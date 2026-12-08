package inf2py.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The definition of one table: name, layer, what it holds, what one row means, its columns in order (AD-9,
 * AD-10). This is the only place a table's columns are declared: the writer takes the header from here and
 * the schema files are generated from here, so they cannot drift.
 */
public final class TableDef {

    /** Layers (AD-10), plus {@code run} for the tables about the run itself (manifest, schema, errors). */
    public static final String INFA = "infa";
    public static final String ODI = "odi";
    public static final String SHARED = "shared";
    public static final String RUN = "run";

    public final String name;
    public final String layer;
    /** One sentence: what the table holds. */
    public final String description;
    /** One sentence: what one row stands for. */
    public final String rowMeaning;
    public final List<ColumnDef> columns;
    /** The kinds (AD-8) of the Row identifiers in this table's key column; empty for a table with no key. */
    public final List<String> kinds;

    public TableDef(String name, String layer, String description, String rowMeaning, List<String> kinds,
            List<ColumnDef> columns) {
        this.name = name;
        this.layer = layer;
        this.description = description;
        this.rowMeaning = rowMeaning;
        this.kinds = Collections.unmodifiableList(new ArrayList<>(kinds));
        this.columns = Collections.unmodifiableList(new ArrayList<>(columns));
        List<String> seen = new ArrayList<>();
        for (ColumnDef column : columns) {
            if (seen.contains(column.name)) {
                throw new IllegalArgumentException(name + ": column " + column.name + " declared twice");
            }
            if (column.meaning == null || column.meaning.trim().isEmpty()) {
                throw new IllegalArgumentException(name + "." + column.name + ": empty meaning");
            }
            seen.add(column.name);
        }
        if (description.trim().isEmpty() || rowMeaning.trim().isEmpty()) {
            throw new IllegalArgumentException(name + ": empty description or row meaning");
        }
    }

    public List<String> header() {
        List<String> names = new ArrayList<>();
        for (ColumnDef column : columns) {
            names.add(column.name);
        }
        return names;
    }

    /** The key column's name, or empty when no single column identifies a row. */
    public String keyColumn() {
        for (ColumnDef column : columns) {
            if (column.isKey) {
                return column.name;
            }
        }
        return "";
    }

    public int index(String columnName) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).name.equals(columnName)) {
                return i;
            }
        }
        return -1;
    }

    public ColumnDef column(String columnName) {
        int i = index(columnName);
        return i < 0 ? null : columns.get(i);
    }
}
