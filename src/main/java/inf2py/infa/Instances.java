package inf2py.infa;

import inf2py.core.Kb;
import inf2py.core.RowId;
import inf2py.core.Table;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Resolves what each instance uses (Story 1.5) and checks each connector's ends. An instance's object is
 * looked up in the folder of its mapping: a source by database definition and name, a target, a mapplet, a
 * reusable transformation, a transformation of the same mapping, or a shortcut of that name. A reference not
 * found is an errors.csv row of kind unresolved_reference.
 */
public final class Instances {

    private Instances() {
    }

    public static void resolve(Kb kb) {
        Table instances = kb.table("instances");
        Set<String> sources = Shortcuts.ids(kb.table("sources"));
        Set<String> targets = Shortcuts.ids(kb.table("targets"));
        Set<String> mapplets = Shortcuts.ids(kb.table("mapplets"));
        Set<String> transformations = Shortcuts.ids(kb.table("transformations"));
        Map<String, String> shortcutTargets = new HashMap<>();
        Table shortcuts = kb.table("shortcuts");
        for (String[] row : shortcuts.rows()) {
            shortcutTargets.put(shortcuts.get(row, "row_id"), shortcuts.get(row, "ref_object_id"));
        }
        Map<String, RowId> owners = owners(kb);
        for (String[] row : instances.rows()) {
            RowId owner = owners.get(instances.get(row, "parent_id"));
            String name = instances.get(row, "transformation_name");
            String type = instances.get(row, "type").toUpperCase(Locale.ROOT);
            if (owner == null) {
                kb.error("unresolved_reference", "", "instances", instances.get(row, "row_id"),
                        "the mapping, mapplet, workflow or worklet this row sits in could not be identified; its reference is not resolved");
                continue;
            }
            RowId folder = owners.get("folder:" + instances.get(row, "parent_id"));
            String candidate;
            switch (type) {
                case "SOURCE":
                    candidate = folder.child("source", instances.get(row, "dbdname"), name).toString();
                    candidate = pick(candidate, sources, folder, name, shortcutTargets);
                    break;
                case "TARGET":
                    candidate = pick(folder.child("target", name).toString(), targets, folder, name, shortcutTargets);
                    break;
                case "MAPPLET":
                    candidate = pick(folder.child("mapplet", name).toString(), mapplets, folder, name, shortcutTargets);
                    break;
                default:
                    String local = owner.child("transformation", name).toString();
                    String reusable = folder.child("transformation", name).toString();
                    boolean isReusable = instances.get(row, "reusable").equalsIgnoreCase("YES");
                    String first = isReusable ? reusable : local;
                    String second = isReusable ? local : reusable;
                    candidate = transformations.contains(first) ? first
                            : transformations.contains(second) ? second
                            : pick(first, transformations, folder, name, shortcutTargets);
                    break;
            }
            if (candidate.isEmpty()) {
                kb.error("unresolved_reference", "", "instances", instances.get(row, "row_id"), "the " + type.toLowerCase(Locale.ROOT)
                        + " '" + name + "' this instance uses is not in this estate");
            } else {
                instances.set(row, "ref_object_id", candidate);
            }
        }
        checkConnectors(kb);
    }

    /** The candidate when it exists; else the object behind a shortcut of that name; else empty. */
    private static String pick(String candidate, Set<String> ids, RowId folder, String name,
            Map<String, String> shortcutTargets) {
        if (ids.contains(candidate)) {
            return candidate;
        }
        String shortcut = folder.child("shortcut", name).toString();
        String behind = shortcutTargets.get(shortcut);
        return behind == null ? "" : behind.isEmpty() ? shortcut : behind;
    }

    /** Mapping and mapplet ids by their identifier text, and "folder:" + id to their folder. */
    private static Map<String, RowId> owners(Kb kb) {
        Map<String, RowId> out = new HashMap<>();
        for (String table : List.of("mappings", "mapplets")) {
            Table t = kb.table(table);
            for (String[] row : t.rows()) {
                RowId folder = inf2py.core.Kinds.root(kb.estate, "folder", folderName(kb, t.get(row, "parent_id")));
                RowId owner = folder.child(table.equals("mappings") ? "mapping" : "mapplet", t.get(row, "name"));
                out.put(owner.toString(), owner);
                out.put("folder:" + owner, folder);
            }
        }
        return out;
    }

    private static String folderName(Kb kb, String folderId) {
        Table folders = kb.table("folders");
        for (String[] row : folders.rows()) {
            if (folders.get(row, "row_id").equals(folderId)) {
                return folders.get(row, "name");
            }
        }
        return "";
    }

    /** Each connector's instances must exist in its mapping or mapplet. */
    private static void checkConnectors(Kb kb) {
        Table instances = kb.table("instances");
        Set<String> known = new HashSet<>();
        Set<String> ownersWithInstances = new HashSet<>();
        for (String[] row : instances.rows()) {
            known.add(instances.get(row, "parent_id") + "\u0000" + instances.get(row, "name"));
            ownersWithInstances.add(instances.get(row, "parent_id"));
        }
        Table connectors = kb.table("connectors");
        Map<String, Integer> withoutInstances = new java.util.TreeMap<>();
        for (String[] row : connectors.rows()) {
            String owner = connectors.get(row, "parent_id");
            if (!ownersWithInstances.contains(owner)) {
                withoutInstances.merge(owner, 1, Integer::sum);
                continue;
            }
            for (String end : List.of("frominstance", "toinstance")) {
                if (!known.contains(owner + "\u0000" + connectors.get(row, end))) {
                    kb.error("unresolved_reference", "", "connectors", connectors.get(row, "row_id"), "the instance '"
                            + connectors.get(row, end) + "' this connector names is not in its mapping or mapplet");
                }
            }
        }
        for (Map.Entry<String, Integer> e : withoutInstances.entrySet()) {
            kb.error("no_instances", "", "connectors", e.getKey(), "this mapping or mapplet has " + e.getValue()
                    + " connectors but no INSTANCE elements, so the instances its connectors name cannot be resolved;"
                    + " a PowerCenter export normally holds an INSTANCE for every source, target and transformation used");
        }
    }
}
