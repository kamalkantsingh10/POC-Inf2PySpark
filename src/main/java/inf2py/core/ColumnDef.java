package inf2py.core;

/**
 * One column of a table: its name, what it means, and what it points at (AD-10).
 * Immutable: start with {@link #of} or {@link #key} and add to it.
 */
public final class ColumnDef {

    public final String name;
    /** One plain sentence. Never empty. */
    public final String meaning;
    public final boolean isKey;
    /** The table this column's values are found in, or empty. */
    public final String refTable;
    public final String refColumn;
    /** What to know before joining or parsing this column, or empty. */
    public final String note;

    private ColumnDef(String name, String meaning, boolean isKey, String refTable, String refColumn, String note) {
        this.name = name;
        this.meaning = meaning;
        this.isKey = isKey;
        this.refTable = refTable;
        this.refColumn = refColumn;
        this.note = note;
    }

    public static ColumnDef of(String name, String meaning) {
        return new ColumnDef(name, meaning, false, "", "", "");
    }

    /** The column that identifies a row of its table. */
    public static ColumnDef key(String name, String meaning) {
        return new ColumnDef(name, meaning, true, "", "", "");
    }

    /** Every non-empty value of this column is a value of {@code table.column}. */
    public ColumnDef references(String table, String column) {
        return new ColumnDef(name, meaning, isKey, table, column, note);
    }

    public ColumnDef note(String text) {
        return new ColumnDef(name, meaning, isKey, refTable, refColumn, text);
    }
}
