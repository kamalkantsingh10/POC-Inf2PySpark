package inf2py.infa;

import inf2py.core.Index;
import inf2py.core.Kb;
import inf2py.core.Kinds;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.shared.SharedTables;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Builds the shared layer of AD-4 for a PowerCenter estate (Story 1.7): objects, dependencies, entities, columns. */
public final class SharedLayer {

    private SharedLayer() {
    }

    public static void build(Kb kb) {
        for (TableDef def : SharedTables.all()) {
            kb.add(def);
        }
        objects(kb);
        dependencies(kb);
        columns(kb);
        Lineage.build(kb);
        entities(kb);
    }

    /** The native tables of this estate (layer infa), in declaration order. */
    static List<Table> nativeTables(Kb kb) {
        List<Table> out = new ArrayList<>();
        for (Table t : kb.tables()) {
            if (t.def.layer.equals(TableDef.INFA)) {
                out.add(t);
            }
        }
        return out;
    }

    private static void objects(Kb kb) {
        Table objects = kb.table("objects");
        Set<String> seen = new LinkedHashSet<>();
        for (Table t : nativeTables(kb)) {
            ElementSpec spec = t.def.name.equals(ParameterFiles.PARAMETERS.name) || t.def.name.equals(SqlItems.SQL_SELECT_ITEMS.name)
                    || t.def.name.equals(SqlItems.SQL_TABLES.name)
                    ? null : PcSpecs.byTable(t.def.name);
            for (String[] row : t.rows()) {
                String id = t.get(row, "row_id");
                if (!seen.add(id)) {
                    continue; // a duplicate identifier is reported once, for its native table
                }
                objects.row().set("row_id", id).set("kind", kindOf(id)).set("native_table", t.def.name)
                        .set("name", nameOf(t, spec, row)).set("parent_id", t.get(row, "parent_id")).add();
            }
        }
    }

    static String kindOf(String id) {
        int a = id.indexOf("::");
        int b = id.indexOf("::", a + 2);
        return id.substring(a + 2, b);
    }

    private static String nameOf(Table t, ElementSpec spec, String[] row) {
        if (t.def.index("name") >= 0) {
            return t.get(row, "name");
        }
        if (t.def.index("item_text") >= 0) {
            return "item " + t.get(row, "position");
        }
        if (t.def.index("table_name") >= 0) {
            return t.get(row, "table_name");
        }
        if (spec == null || spec.nameAttributes.isEmpty()) {
            return kindOf(t.get(row, "row_id"));
        }
        List<String> parts = new ArrayList<>();
        for (String attribute : spec.nameAttributes) {
            parts.add(t.get(row, attribute.toLowerCase(Locale.ROOT)));
        }
        return String.join(".", parts);
    }

    private static void dependencies(Kb kb) {
        Map<String, Set<String>> deps = new LinkedHashMap<>();
        Table instances = kb.table("instances");
        Index objectsById = new Index(kb.table("objects"), "row_id");
        for (String[] row : instances.rows()) {
            String ref = instances.get(row, "ref_object_id");
            if (ref.isEmpty()) {
                continue;
            }
            String owner = instances.get(row, "parent_id");
            String[] target = objectsById.first(ref);
            if (target != null && objectsById.value(target, "parent_id").equals(owner)) {
                continue; // a transformation of the mapping itself is a child, not a dependency
            }
            String type = instances.get(row, "type").toUpperCase(Locale.ROOT);
            String how = type.equals("SOURCE") ? "reads_source" : type.equals("TARGET") ? "writes_target"
                    : type.equals("MAPPLET") ? "uses_mapplet" : "uses_transformation";
            add(deps, owner, ref, how);
        }
        Table shortcuts = kb.table("shortcuts");
        for (String[] row : shortcuts.rows()) {
            if (!shortcuts.get(row, "ref_object_id").isEmpty()) {
                add(deps, shortcuts.get(row, "row_id"), shortcuts.get(row, "ref_object_id"), "shortcut_to");
            }
        }
        Table sessions = kb.table("sessions");
        for (String[] row : sessions.rows()) {
            if (!sessions.get(row, "mapping_id").isEmpty()) {
                add(deps, sessions.get(row, "row_id"), sessions.get(row, "mapping_id"), "runs_mapping");
            }
        }
        Map<String, String> folderOf = Workflows.folders(kb);
        Table configs = kb.table("config_references");
        Set<String> configIds = Shortcuts.ids(kb.table("session_configs"));
        for (String[] row : configs.rows()) {
            String session = configs.get(row, "parent_id");
            String folder = folderOf.get(session);
            if (folder == null) {
                continue;
            }
            String config = Kinds.root(kb.estate, "folder", folder).child("session_config", configs.get(row, "refobjectname")).toString();
            if (configIds.contains(config)) {
                add(deps, session, config, "uses_config");
            }
        }
        Table cnx = kb.table("connection_references");
        Index extensions = new Index(kb.table("session_extensions"), "row_id");
        Set<String> connections = Shortcuts.ids(kb.table("db_connections"));
        for (String[] row : cnx.rows()) {
            String[] ext = extensions.first(cnx.get(row, "parent_id"));
            if (ext == null) {
                continue;
            }
            String session = extensions.value(ext, "parent_id");
            String folder = folderOf.get(session);
            if (folder == null) {
                continue;
            }
            String connection = Kinds.root(kb.estate, "folder", folder).child("db_connection", cnx.get(row, "connectionname")).toString();
            if (connections.contains(connection)) {
                add(deps, session, connection, "uses_connection");
            }
        }
        Table taskInstances = kb.table("task_instances");
        for (String[] row : taskInstances.rows()) {
            if (!taskInstances.get(row, "ref_object_id").isEmpty()) {
                add(deps, taskInstances.get(row, "parent_id"), taskInstances.get(row, "ref_object_id"), "runs_task");
            }
        }
        Table out = kb.table("dependencies");
        for (Map.Entry<String, Set<String>> e : deps.entrySet()) {
            String[] ends = e.getKey().split("\u0000");
            out.row().set("row_id", ends[0] + "->" + ends[1]).set("from_id", ends[0]).set("to_id", ends[1])
                    .set("dependency", String.join("|", new TreeSet<>(e.getValue()))).add();
        }
    }

    private static void add(Map<String, Set<String>> deps, String from, String to, String how) {
        deps.computeIfAbsent(from + "\u0000" + to, k -> new LinkedHashSet<>()).add(how);
    }

    private static void columns(Kb kb) {
        Table tcols = kb.table("target_columns");
        Table fields = kb.table("target_fields");
        for (String[] row : fields.rows()) {
            String id = fields.get(row, "row_id");
            tcols.row().set("row_id", tcol(kb, id)).set("object_id", id).set("target_id", fields.get(row, "parent_id"))
                    .set("column_name", fields.get(row, "name")).set("data_type", fields.get(row, "datatype")).add();
        }
        Table scols = kb.table("source_columns");
        Table sfields = kb.table("source_fields");
        for (String[] row : sfields.rows()) {
            String id = sfields.get(row, "row_id");
            scols.row().set("row_id", kb.estate + "::scol::" + qualified(id)).set("object_id", id)
                    .set("source_id", sfields.get(row, "parent_id")).set("column_name", sfields.get(row, "name"))
                    .set("data_type", sfields.get(row, "datatype")).add();
        }
    }

    /** The shared-layer identifier of a target column: kind tcol with the target field's qualified name (D13). */
    static String tcol(Kb kb, String targetFieldId) {
        return kb.estate + "::tcol::" + qualified(targetFieldId);
    }

    /** The qualified name part of an identifier (after the second "::"). */
    static String qualified(String id) {
        int a = id.indexOf("::");
        return id.substring(id.indexOf("::", a + 2) + 2);
    }

    private static void entities(Kb kb) {
        Table entities = kb.table("entities");
        Table targets = kb.table("targets");
        Table instances = kb.table("instances");
        Index instancesByRef = new Index(instances, "ref_object_id");
        Index instancesByOwner = new Index(instances, "parent_id");
        Index transformations = new Index(kb.table("transformations"), "row_id");
        Index portsByParent = new Index(kb.table("ports"), "parent_id");
        Index attrsByParent = new Index(kb.table("transformation_attributes"), "parent_id");
        Index varsByParent = new Index(kb.table("mapping_variables"), "parent_id");
        Index sessionsByMapping = new Index(kb.table("sessions"), "mapping_id");
        Index sessionInstances = new Index(kb.table("session_instances"), "parent_id");
        Index attributesByParent = new Index(kb.table("attributes"), "parent_id");
        Index objectsById = new Index(kb.table("objects"), "row_id");
        Index taskInstancesByRef = new Index(kb.table("task_instances"), "ref_object_id");
        Index shortcutsByRef = new Index(kb.table("shortcuts"), "ref_object_id");
        for (String[] target : targets.rows()) {
            String targetId = targets.get(target, "row_id");
            Set<String> refs = new LinkedHashSet<>();
            refs.add(targetId);
            for (String[] s : shortcutsByRef.get(targetId)) {
                refs.add(shortcutsByRef.value(s, "row_id"));
            }
            TreeSet<String> mappings = new TreeSet<>(inf2py.core.Text::compare);
            for (String ref : refs) {
                for (String[] i : instancesByRef.get(ref)) {
                    String owner = instancesByRef.value(i, "parent_id");
                    if (SharedLayer.kindOf(owner).equals("mapping")) {
                        mappings.add(owner);
                    }
                }
            }
            TreeSet<String> workflows = new TreeSet<>(inf2py.core.Text::compare);
            int transformationCount = 0;
            int lookups = 0;
            int expressions = 0;
            int overrides = 0;
            int parameters = 0;
            for (String mapping : mappings) {
                Set<String> owners = new LinkedHashSet<>();
                collectOwners(mapping, instancesByOwner, owners);
                for (String owner : owners) {
                    parameters += varsByParent.get(owner).size();
                    for (String[] i : instancesByOwner.get(owner)) {
                        if (!instancesByOwner.value(i, "type").equalsIgnoreCase("TRANSFORMATION")) {
                            continue;
                        }
                        transformationCount++;
                        String ref = instancesByOwner.value(i, "ref_object_id");
                        String[] tr = transformations.first(ref);
                        if (tr == null) {
                            continue;
                        }
                        if (transformations.value(tr, "type").toLowerCase(Locale.ROOT).startsWith("lookup")) {
                            lookups++;
                        }
                        for (String[] p : portsByParent.get(ref)) {
                            String e = portsByParent.value(p, "expression");
                            if (!e.isEmpty() && !e.equals(portsByParent.value(p, "name"))) {
                                expressions++;
                            }
                        }
                        for (String[] a : attrsByParent.get(ref)) {
                            if (isOverride(attrsByParent.value(a, "name")) && !attrsByParent.value(a, "value").trim().isEmpty()) {
                                overrides++;
                            }
                        }
                    }
                }
                for (String[] s : sessionsByMapping.get(mapping)) {
                    String session = sessionsByMapping.value(s, "row_id");
                    for (String[] si : sessionInstances.get(session)) {
                        for (String[] a : attributesByParent.get(sessionInstances.value(si, "row_id"))) {
                            if (isOverride(attributesByParent.value(a, "name")) && !attributesByParent.value(a, "value").trim().isEmpty()) {
                                overrides++;
                            }
                        }
                    }
                    workflowsRunning(session, taskInstancesByRef, objectsById, workflows, 0);
                }
            }
            entities.row().set("row_id", kb.estate + "::entity::" + qualified(targetId)).set("target_id", targetId)
                    .set("mapping_ids", String.join("|", mappings)).set("workflow_ids", String.join("|", workflows))
                    .set("transformation_count", transformationCount).set("lookup_count", lookups)
                    .set("expression_count", expressions).set("sql_override_count", overrides).set("custom_km_count", 0)
                    .set("parameter_count", parameters).add();
        }
    }

    private static boolean isOverride(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.equals("sql query") || n.equals("source filter") || n.equals("user defined join")
                || n.equals("lookup sql override") || n.equals("pre sql") || n.equals("post sql");
    }

    /** The mapping and every mapplet it uses, directly or through other mapplets. */
    private static void collectOwners(String owner, Index instancesByOwner, Set<String> out) {
        if (!out.add(owner)) {
            return;
        }
        for (String[] i : instancesByOwner.get(owner)) {
            String ref = instancesByOwner.value(i, "ref_object_id");
            if (!ref.isEmpty() && kindOf(ref).equals("mapplet")) {
                collectOwners(ref, instancesByOwner, out);
            }
        }
    }

    /** The workflows that run a session or worklet, directly or through worklets. */
    private static void workflowsRunning(String task, Index taskInstancesByRef, Index objectsById, Set<String> out, int depth) {
        if (depth > 20) {
            return;
        }
        for (String[] ti : taskInstancesByRef.get(task)) {
            String owner = taskInstancesByRef.value(ti, "parent_id");
            String kind = kindOf(owner);
            if (kind.equals("workflow")) {
                out.add(owner);
            } else if (kind.equals("worklet")) {
                workflowsRunning(owner, taskInstancesByRef, objectsById, out, depth + 1);
            }
        }
        // A non-reusable session or worklet sits inside its workflow: its parent chain leads there.
        String[] obj = objectsById.first(task);
        String parent = obj == null ? "" : objectsById.value(obj, "parent_id");
        while (!parent.isEmpty()) {
            if (kindOf(parent).equals("workflow")) {
                out.add(parent);
                break;
            }
            String[] p = objectsById.first(parent);
            parent = p == null ? "" : objectsById.value(p, "parent_id");
        }
    }
}
