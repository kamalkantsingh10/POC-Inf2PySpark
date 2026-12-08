package inf2py.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Rows of one table grouped by one column's value, in production order. */
public final class Index {

    private final Table table;
    private final Map<String, List<String[]>> groups = new LinkedHashMap<>();

    public Index(Table table, String column) {
        this.table = table;
        int c = table.def.index(column);
        if (c < 0) {
            throw new IllegalArgumentException(table.def.name + " has no column " + column);
        }
        for (String[] row : table.rows()) {
            groups.computeIfAbsent(row[c], k -> new ArrayList<>()).add(row);
        }
    }

    public List<String[]> get(String value) {
        return groups.getOrDefault(value, Collections.emptyList());
    }

    /** The first row with that value, or null. */
    public String[] first(String value) {
        List<String[]> rows = get(value);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public String value(String[] row, String column) {
        return table.get(row, column);
    }

    public Table table() {
        return table;
    }
}
