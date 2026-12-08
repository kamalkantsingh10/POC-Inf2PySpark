package inf2py.infa;

import inf2py.core.Kb;
import inf2py.core.Kinds;
import inf2py.core.RowId;
import inf2py.core.Table;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Resolves what sessions and task instances refer to, and checks link ends (Story 1.6). A session runs the
 * mapping named in its folder; a task instance runs a session, worklet or task, reusable (folder level) or
 * inside its workflow or worklet. A Start task has nothing to refer to. Anything not found is an
 * unresolved_reference error.
 */
public final class Workflows {

    private Workflows() {
    }

    public static void resolve(Kb kb) {
        Map<String, String> folderOf = folders(kb);
        Set<String> mappings = Shortcuts.ids(kb.table("mappings"));
        Table sessions = kb.table("sessions");
        for (String[] row : sessions.rows()) {
            String folder = folderOf.get(sessions.get(row, "row_id"));
            String mapping = Kinds.root(kb.estate, "folder", folder).child("mapping", sessions.get(row, "mappingname")).toString();
            if (mappings.contains(mapping)) {
                sessions.set(row, "mapping_id", mapping);
            } else {
                kb.error("unresolved_reference", "", "sessions", sessions.get(row, "row_id"), "the mapping '"
                        + sessions.get(row, "mappingname") + "' this session runs is not in folder " + folder + " of this estate");
            }
        }
        Set<String> sessionIds = Shortcuts.ids(sessions);
        Set<String> workletIds = Shortcuts.ids(kb.table("worklets"));
        Set<String> taskIds = Shortcuts.ids(kb.table("tasks"));
        Table instances = kb.table("task_instances");
        Map<String, RowId> owners = owners(kb, folderOf);
        Set<String> names = new HashSet<>();
        for (String[] row : instances.rows()) {
            names.add(instances.get(row, "parent_id") + "\u0000" + instances.get(row, "name"));
            String type = instances.get(row, "tasktype");
            if (type.equalsIgnoreCase("Start")) {
                continue;
            }
            RowId owner = owners.get(instances.get(row, "parent_id"));
            if (owner == null) {
                kb.error("unresolved_reference", "", "task_instances", instances.get(row, "row_id"),
                        "the mapping, mapplet, workflow or worklet this row sits in could not be identified; its reference is not resolved");
                continue;
            }
            RowId folder = Kinds.root(kb.estate, "folder", folderOf.get(instances.get(row, "parent_id")));
            String kind = type.equalsIgnoreCase("Session") ? "session" : type.equalsIgnoreCase("Worklet") ? "worklet" : "task";
            Set<String> ids = kind.equals("session") ? sessionIds : kind.equals("worklet") ? workletIds : taskIds;
            String name = instances.get(row, "taskname");
            String local = owner.child(kind, name).toString();
            String reusable = folder.child(kind, name).toString();
            boolean isReusable = instances.get(row, "reusable").equalsIgnoreCase("YES");
            String first = isReusable ? reusable : local;
            String second = isReusable ? local : reusable;
            String found = ids.contains(first) ? first : ids.contains(second) ? second : "";
            if (found.isEmpty()) {
                kb.error("unresolved_reference", "", "task_instances", instances.get(row, "row_id"), "the "
                        + type.toLowerCase(Locale.ROOT) + " '" + name + "' this task instance runs is not in this estate");
            } else {
                instances.set(row, "ref_object_id", found);
            }
        }
        Table links = kb.table("workflow_links");
        for (String[] row : links.rows()) {
            for (String end : List.of("fromtask", "totask")) {
                if (!names.contains(links.get(row, "parent_id") + "\u0000" + links.get(row, end))) {
                    kb.error("unresolved_reference", "", "workflow_links", links.get(row, "row_id"), "the task instance '"
                            + links.get(row, end) + "' this link names is not in its workflow or worklet");
                }
            }
        }
    }

    /** For every row of the folder-level object tables: the folder name it sits in, found through parent_id. */
    static Map<String, String> folders(Kb kb) {
        Map<String, String> parentOf = new HashMap<>();
        Map<String, String> folderNames = new HashMap<>();
        Table folders = kb.table("folders");
        for (String[] row : folders.rows()) {
            folderNames.put(folders.get(row, "row_id"), folders.get(row, "name"));
        }
        for (String table : List.of("mappings", "mapplets", "sessions", "workflows", "worklets", "tasks", "task_instances")) {
            Table t = kb.table(table);
            for (String[] row : t.rows()) {
                parentOf.put(t.get(row, "row_id"), t.get(row, "parent_id"));
            }
        }
        Map<String, String> out = new HashMap<>();
        for (String id : parentOf.keySet()) {
            String at = id;
            for (int depth = 0; depth < 20 && at != null && !folderNames.containsKey(at); depth++) {
                at = parentOf.get(at);
            }
            if (at != null && folderNames.containsKey(at)) {
                out.put(id, folderNames.get(at));
            }
        }
        for (Map.Entry<String, String> e : folderNames.entrySet()) {
            out.put(e.getKey(), e.getValue());
        }
        return out;
    }

    /** Workflow and worklet identifiers, rebuilt through the registry, by their identifier text. */
    private static Map<String, RowId> owners(Kb kb, Map<String, String> folderOf) {
        Map<String, RowId> out = new HashMap<>();
        Map<String, String> parent = new HashMap<>();
        Map<String, String[]> rows = new HashMap<>();
        for (String table : List.of("workflows", "worklets")) {
            Table t = kb.table(table);
            for (String[] row : t.rows()) {
                parent.put(t.get(row, "row_id"), t.get(row, "parent_id"));
                rows.put(t.get(row, "row_id"), new String[] {table, t.get(row, "name")});
            }
        }
        for (String id : rows.keySet()) {
            RowId built = build(kb, id, parent, rows, folderOf);
            if (built != null) {
                out.put(id, built);
            }
        }
        return out;
    }

    private static RowId build(Kb kb, String id, Map<String, String> parent, Map<String, String[]> rows,
            Map<String, String> folderOf) {
        String[] r = rows.get(id);
        if (r == null) {
            return null;
        }
        String kind = r[0].equals("workflows") ? "workflow" : "worklet";
        String p = parent.get(id);
        RowId parentId = rows.containsKey(p) ? build(kb, p, parent, rows, folderOf)
                : Kinds.root(kb.estate, "folder", folderOf.getOrDefault(id, ""));
        return parentId == null ? null : parentId.child(kind, r[1]);
    }
}
