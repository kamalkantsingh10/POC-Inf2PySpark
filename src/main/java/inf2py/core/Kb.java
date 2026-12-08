package inf2py.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** An in-memory Knowledge Base or slice: its tables in declaration order, and the extra manifest entries. */
public final class Kb {

    public final String estate;
    private final Map<String, Table> tables = new LinkedHashMap<>();
    private final List<String[]> manifestEntries = new ArrayList<>();

    public Kb(String estate) {
        this.estate = estate;
        add(RunTables.ERRORS);
        add(RunTables.UNPARSED);
    }

    public Table add(TableDef def) {
        if (tables.containsKey(def.name)) {
            throw new IllegalArgumentException("table " + def.name + " added twice");
        }
        Table table = new Table(def);
        tables.put(def.name, table);
        return table;
    }

    public Table table(String name) {
        Table table = tables.get(name);
        if (table == null) {
            throw new IllegalArgumentException("no table " + name);
        }
        return table;
    }

    public boolean has(String name) {
        return tables.containsKey(name);
    }

    public Collection<Table> tables() {
        return tables.values();
    }

    public Table errors() {
        return table(RunTables.ERRORS.name);
    }

    public Table unparsed() {
        return table(RunTables.UNPARSED.name);
    }

    public void error(String kind, String file, String location, String objectId, String message) {
        errors().row().set("kind", kind).set("file", file).set("location", location).set("object_id", objectId)
                .set("message", message).add();
    }

    /** An extra manifest row, such as the source files and their versions. */
    public void manifest(String entry, String name, String value) {
        manifestEntries.add(new String[] {entry, name, value});
    }

    public List<String[]> manifestEntries() {
        return manifestEntries;
    }
}
