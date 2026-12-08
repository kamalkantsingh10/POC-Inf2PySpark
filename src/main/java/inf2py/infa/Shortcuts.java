package inf2py.infa;

import inf2py.core.Kb;
import inf2py.core.Kinds;
import inf2py.core.RowId;
import inf2py.core.Table;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Links each shortcut to the object it stands for (Story 1.4): the shortcut row keeps its own identifier and
 * gets ref_object_id; an object not in this estate is an errors.csv row of kind unresolved_reference.
 */
public final class Shortcuts {

    private Shortcuts() {
    }

    public static void resolve(Kb kb) {
        Table shortcuts = kb.table("shortcuts");
        java.util.List<String[]> rows = shortcuts.rows();
        for (String[] row : rows) {
            String type = shortcuts.get(row, "objecttype").toUpperCase(Locale.ROOT);
            String folder = shortcuts.get(row, "foldername");
            String name = shortcuts.get(row, "refobjectname");
            RowId folderId = Kinds.root(kb.estate, "folder", folder);
            RowId target;
            String table;
            switch (type) {
                case "SOURCE":
                    target = folderId.child("source", shortcuts.get(row, "dbdname"), name);
                    table = "sources";
                    break;
                case "TARGET":
                    target = folderId.child("target", name);
                    table = "targets";
                    break;
                case "MAPPING":
                    target = folderId.child("mapping", name);
                    table = "mappings";
                    break;
                case "MAPPLET":
                    target = folderId.child("mapplet", name);
                    table = "mapplets";
                    break;
                case "TRANSFORMATION":
                    target = folderId.child("transformation", name);
                    table = "transformations";
                    break;
                default:
                    unresolved(kb, row, shortcuts, "a shortcut to an object of type " + type + " is not resolved by this extractor");
                    continue;
            }
            boolean global = shortcuts.get(row, "referencetype").equalsIgnoreCase("GLOBAL");
            boolean sameRepository = ids(kb.table("repositories")).contains(
                    Kinds.root(kb.estate, "repository", shortcuts.get(row, "repositoryname")).toString());
            if (global && !sameRepository) {
                unresolved(kb, row, shortcuts, "a GLOBAL shortcut to repository " + shortcuts.get(row, "repositoryname")
                        + ", which is not in this estate; " + target + " in this estate is not assumed to be the same object");
            } else if (kb.has(table) && ids(kb.table(table)).contains(target.toString())) {
                shortcuts.set(row, "ref_object_id", target.toString());
            } else {
                String where = shortcuts.get(row, "referencetype").equalsIgnoreCase("GLOBAL")
                        ? " (a GLOBAL shortcut: the object is in repository " + shortcuts.get(row, "repositoryname") + ")"
                        : "";
                unresolved(kb, row, shortcuts, "the object it points at, " + target + ", is not in this estate" + where);
            }
        }
    }

    private static void unresolved(Kb kb, String[] row, Table shortcuts, String message) {
        kb.error("unresolved_reference", "", "shortcuts", shortcuts.get(row, "row_id"), message);
    }

    static Set<String> ids(Table table) {
        Set<String> ids = new HashSet<>();
        int key = table.def.index("row_id");
        for (String[] row : table.rows()) {
            ids.add(row[key]);
        }
        return ids;
    }
}
