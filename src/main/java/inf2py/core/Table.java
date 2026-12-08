package inf2py.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The rows of one table, in production order. Rows are filled by column name, so order mistakes cannot happen. */
public final class Table {

    public final TableDef def;
    private final List<String[]> rows = new ArrayList<>();

    public Table(TableDef def) {
        this.def = def;
    }

    /** Starts a row; every column not set is written as an empty cell. */
    public Row row() {
        return new Row();
    }

    public List<String[]> rows() {
        return Collections.unmodifiableList(rows);
    }

    public int size() {
        return rows.size();
    }

    /** The value of a column in a row of this table. */
    public String get(String[] row, String column) {
        int i = def.index(column);
        if (i < 0) {
            throw new IllegalArgumentException(def.name + " has no column " + column);
        }
        return row[i];
    }

    /** Changes one cell of a row already added (used for values known only after every file is read). */
    public void set(String[] row, String column, String value) {
        int i = def.index(column);
        if (i < 0 || value == null) {
            throw new IllegalArgumentException(def.name + ": cannot set " + column);
        }
        row[i] = value;
    }

    /** A row being filled. */
    public final class Row {
        private final String[] values = new String[def.columns.size()];

        private Row() {
            java.util.Arrays.fill(values, "");
        }

        public Row set(String column, String value) {
            int i = def.index(column);
            if (i < 0) {
                throw new IllegalArgumentException(def.name + " has no column " + column);
            }
            if (value == null) {
                throw new IllegalArgumentException(def.name + "." + column + ": null value; write \"\" for none");
            }
            values[i] = value;
            return this;
        }

        public Row set(String column, long value) {
            return set(column, Long.toString(value));
        }

        public Row set(String column, boolean value) {
            return set(column, value ? "true" : "false");
        }

        /** A copy of the values set so far. */
        public String[] values() {
            return values.clone();
        }

        public String[] add() {
            String[] copy = values.clone();
            rows.add(copy);
            return copy;
        }
    }
}
