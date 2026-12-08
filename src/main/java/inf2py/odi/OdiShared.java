package inf2py.odi;

import inf2py.core.Index;
import inf2py.core.Kb;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.core.Text;
import inf2py.shared.SharedTables;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The shared layer of AD-4 for an ODI estate (Story 2.4): objects, dependencies, entities, target and source
 * columns, and column lineage. Same tables and columns as for an Informatica estate, so no later step needs to
 * know which tool a group came from.
 */
public final class OdiShared {

    private OdiShared() {
    }

    public static void build(Kb kb) {
        for (TableDef def : SharedTables.all()) {
            kb.add(def);
        }
        objects(kb);
        columns(kb);
        Ctx c = new Ctx(kb);
        dependencies(kb, c);
        OdiLineage.build(kb, c);
        entities(kb, c);
        mappingCommands(kb);
    }

    /**
     * A mapping's Begin and End Mapping Commands run before and after its load (D127, the ODI side of D124's pre- and
     * post-session SQL): when one holds text, it is an error row the as-is must describe (gate 5).
     */
    private static void mappingCommands(Kb kb) {
        Table exprs = kb.table("odi_expressions");
        for (String[] e : exprs.rows()) {
            String parent = exprs.get(e, "parent_id");
            String which = parent.endsWith(".BEGIN_MAPPING_CMD") ? "Begin Mapping Command"
                    : parent.endsWith(".END_MAPPING_CMD") ? "End Mapping Command" : "";
            String text = exprs.get(e, "txt");
            if (which.isEmpty() || text.trim().isEmpty()) {
                continue;
            }
            kb.error("sql_pre_post", "", "odi_expressions", exprs.get(e, "row_id"), "the " + which + " runs "
                    + (which.startsWith("Begin") ? "before" : "after") + " the mapping's load: `" + text.trim().replace('\n', ' ')
                    + "`; the as-is must describe it");
        }
    }

    /** Indexes over the native tables, shared by the builders. */
    static final class Ctx {
        final Kb kb;
        final Index components;
        final Index componentsByMapping;
        final Index cps;
        final Index cpsByComponent;
        final Index attrs;
        final Index attrsByCp;
        final Index exprs;
        final Index exprsByOwner;
        final Index refsByExpr;
        final Index mapRefs;
        final Index mapRefsByMapping;
        final Index steps;
        final Index lpSteps;
        final Index scenarios;
        final Index kms;
        final Index columnsTable;
        final Index objects;

        Ctx(Kb kb) {
            this.kb = kb;
            components = new Index(kb.table("odi_components"), "row_id");
            componentsByMapping = new Index(kb.table("odi_components"), "parent_id");
            cps = new Index(kb.table("odi_connector_points"), "row_id");
            cpsByComponent = new Index(kb.table("odi_connector_points"), "parent_id");
            attrs = new Index(kb.table("odi_attributes"), "row_id");
            attrsByCp = new Index(kb.table("odi_attributes"), "parent_id");
            exprs = new Index(kb.table("odi_expressions"), "row_id");
            exprsByOwner = new Index(kb.table("odi_expressions"), "parent_id");
            refsByExpr = new Index(kb.table("odi_expression_refs"), "parent_id");
            mapRefs = new Index(kb.table("odi_map_references"), "row_id");
            mapRefsByMapping = new Index(kb.table("odi_map_references"), "parent_id");
            steps = new Index(kb.table("odi_package_steps"), "row_id");
            lpSteps = new Index(kb.table("odi_load_plan_steps"), "row_id");
            scenarios = new Index(kb.table("odi_scenarios"), "row_id");
            kms = new Index(kb.table("odi_knowledge_modules"), "row_id");
            columnsTable = new Index(kb.table("odi_columns"), "row_id");
            objects = new Index(kb.table("objects"), "row_id");
        }

        String v(Index index, String[] row, String column) {
            return index.value(row, column);
        }

        /** The mapping a component belongs to, walking up nested components. */
        String mappingOf(String componentId) {
            String at = componentId;
            for (int i = 0; i < 20 && !at.isEmpty(); i++) {
                if (kindOf(at).equals("odi_mapping")) {
                    return at;
                }
                String[] c = components.first(at);
                at = c == null ? "" : v(components, c, "parent_id");
            }
            return "";
        }

        /** The object a map reference stands for ("" when not in the estate). */
        String refTarget(String mapRefId) {
            String[] r = mapRefId.isEmpty() ? null : mapRefs.first(mapRefId);
            return r == null ? "" : v(mapRefs, r, "ref_object_id");
        }

        /** For a DATASTORE or FILE component: the datastore it uses. */
        String datastoreOf(String componentId) {
            String[] c = components.first(componentId);
            if (c == null) {
                return "";
            }
            String target = refTarget(v(components, c, "i_map_ref_id"));
            return kindOf(target).equals("odi_datastore") ? target : "";
        }

        String typeOf(String componentId) {
            String[] c = components.first(componentId);
            return c == null ? "" : v(components, c, "type_name");
        }

        boolean isDatastore(String componentId) {
            String t = typeOf(componentId);
            return t.equals("DATASTORE") || t.equals("FILE");
        }

        /** The component an attribute belongs to (attribute -> connector point -> component). */
        String componentOfAttr(String attrId) {
            String at = attrId;
            for (int i = 0; i < 10 && !at.isEmpty(); i++) {
                String k = kindOf(at);
                if (k.equals("odi_component")) {
                    return at;
                }
                String[] row = k.equals("odi_attribute") ? attrs.first(at) : k.equals("odi_connector_point") ? cps.first(at) : null;
                at = row == null ? "" : (k.equals("odi_attribute") ? v(attrs, row, "parent_id") : v(cps, row, "parent_id"));
            }
            return "";
        }

        /** The datastore column an attribute of a datastore component stands for, or "". */
        String columnOfAttr(String attrId) {
            String[] a = attrs.first(attrId);
            if (a == null) {
                return "";
            }
            String byRef = refTarget(v(attrs, a, "i_data_map_ref_id"));
            if (kindOf(byRef).equals("odi_column")) {
                return byRef;
            }
            String ds = datastoreOf(componentOfAttr(attrId));
            if (ds.isEmpty()) {
                return "";
            }
            String candidate = ds.replace("::odi_datastore::", "::odi_column::") + "." + inf2py.core.RowId.escape(v(attrs, a, "name"));
            return columnsTable.first(candidate) == null ? "" : candidate;
        }

        /** Datastore components of a mapping that are written: some attribute of theirs has an expression. */
        boolean isWritten(String componentId) {
            for (String[] cp : cpsByComponent.get(componentId)) {
                for (String[] a : attrsByCp.get(v(cpsByComponent, cp, "row_id"))) {
                    if (!exprsByOwner.get(v(attrsByCp, a, "row_id")).isEmpty()) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    static String kindOf(String id) {
        int a = id.indexOf("::");
        return a < 0 ? "" : id.substring(a + 2, id.indexOf("::", a + 2));
    }

    /** The last part of the qualified name, unescaped: the object's own name. */
    static String nameOf(String id) {
        String q = id.substring(id.indexOf("::", id.indexOf("::") + 2) + 2);
        int cut = -1;
        for (int i = 0; i < q.length(); i++) {
            char c = q.charAt(i);
            if (c == '\\') {
                i++;
            } else if (c == '.' || c == '#') {
                cut = i;
            }
        }
        return q.substring(cut + 1).replace("\\.", ".").replace("\\:", ":").replace("\\\\", "\\");
    }

    static String qualified(String id) {
        int a = id.indexOf("::");
        return id.substring(id.indexOf("::", a + 2) + 2);
    }

    private static void objects(Kb kb) {
        Table objects = kb.table("objects");
        Set<String> seen = new HashSet<>();
        for (Table t : kb.tables()) {
            if (!t.def.layer.equals(TableDef.ODI)) {
                continue;
            }
            for (String[] row : t.rows()) {
                String id = t.get(row, "row_id");
                if (seen.add(id)) {
                    objects.row().set("row_id", id).set("kind", kindOf(id)).set("native_table", t.def.name)
                            .set("name", nameOf(id)).set("parent_id", t.get(row, "parent_id")).add();
                }
            }
        }
    }

    private static void columns(Kb kb) {
        Table cols = kb.table("odi_columns");
        Table tcols = kb.table("target_columns");
        Table scols = kb.table("source_columns");
        for (String[] row : cols.rows()) {
            String id = cols.get(row, "row_id");
            String q = qualified(id);
            tcols.row().set("row_id", kb.estate + "::tcol::" + q).set("object_id", id).set("target_id", cols.get(row, "parent_id"))
                    .set("column_name", cols.get(row, "col_name")).set("data_type", cols.get(row, "source_dt")).add();
            scols.row().set("row_id", kb.estate + "::scol::" + q).set("object_id", id).set("source_id", cols.get(row, "parent_id"))
                    .set("column_name", cols.get(row, "col_name")).set("data_type", cols.get(row, "source_dt")).add();
        }
    }

    private static final Pattern START_SCEN = Pattern.compile("-SCEN_NAME=\"?([^\\s\"]+)\"?(?:.*?-SCEN_VERSION=\"?([^\\s\"]+)\"?)?", Pattern.DOTALL);

    private static void dependencies(Kb kb, Ctx c) {
        Map<String, Set<String>> deps = new LinkedHashMap<>();
        Set<String> objectIds = new HashSet<>();
        for (String[] o : kb.table("objects").rows()) {
            objectIds.add(o[0]);
        }
        // Package steps: what each step runs.
        Table steps = kb.table("odi_package_steps");
        for (String[] s : steps.rows()) {
            String step = steps.get(s, "row_id");
            add(deps, step, steps.get(s, "i_mapping_id"), "runs_mapping");
            add(deps, step, steps.get(s, "i_trt_id"), "runs_procedure");
            add(deps, step, steps.get(s, "i_var_id"), "uses_variable");
            Matcher m = START_SCEN.matcher(steps.get(s, "action_text"));
            if (m.find()) {
                String scen = scenario(kb, c, m.group(1), m.group(2));
                if (!scen.isEmpty()) {
                    add(deps, step, scen, "runs_scenario");
                } else {
                    kb.error("unresolved_reference", "", "odi_package_steps", step, "the scenario '" + m.group(1) + "'"
                            + (m.group(2) == null ? "" : " version '" + m.group(2) + "'")
                            + " this package step starts is not in this estate, or is in it in several versions with none named"
                            + "; export the scenario, or the project holding the mapping or package it was generated from");
                }
            }
        }
        // Scenarios: what each one was generated from.
        Table scens = kb.table("odi_scenarios");
        for (String[] s : scens.rows()) {
            String scen = scens.get(s, "row_id");
            add(deps, scen, scens.get(s, "i_mapping_id"), "scenario_of");
            add(deps, scen, scens.get(s, "i_package_id"), "scenario_of");
            add(deps, scen, scens.get(s, "i_trt_id"), "scenario_of");
            add(deps, scen, scens.get(s, "i_var_id"), "scenario_of");
        }
        // Load plan steps: the scenario each run-scenario step runs.
        Table lps = kb.table("odi_load_plan_steps");
        for (String[] s : lps.rows()) {
            add(deps, lps.get(s, "row_id"), lps.get(s, "scenario_id"), "runs_scenario");
        }
        // Mappings: reusable mappings, knowledge modules and datastores they use.
        Table comps = kb.table("odi_components");
        for (String[] comp : comps.rows()) {
            String id = comps.get(comp, "row_id");
            String mapping = c.mappingOf(id);
            String target = c.refTarget(comps.get(comp, "i_map_ref_id"));
            String type = comps.get(comp, "type_name");
            if (type.equals("REUSABLEMAPPING") && kindOf(target).equals("odi_mapping")) {
                add(deps, mapping, target, "uses_mapping");
            } else if (c.isDatastore(id) && kindOf(target).equals("odi_datastore")) {
                add(deps, mapping, target, c.isWritten(id) ? "writes_datastore" : "reads_datastore");
            }
        }
        Table refs = kb.table("odi_map_references");
        for (String[] r : refs.rows()) {
            String target = refs.get(r, "ref_object_id");
            String k = kindOf(target);
            if (k.equals("odi_knowledge_module") || k.equals("odi_procedure")) {
                add(deps, refs.get(r, "parent_id"), target, "uses_knowledge_module");
            }
        }
        Table out = kb.table("dependencies");
        for (Map.Entry<String, Set<String>> e : deps.entrySet()) {
            String[] ends = e.getKey().split("\u0000");
            if (objectIds.contains(ends[0]) && objectIds.contains(ends[1])) {
                out.row().set("row_id", ends[0] + "->" + ends[1]).set("from_id", ends[0]).set("to_id", ends[1])
                        .set("dependency", String.join("|", new TreeSet<>(e.getValue()))).add();
            }
        }
    }

    /** The scenario of a name and version in the estate; with no version given, only when one version exists. */
    private static String scenario(Kb kb, Ctx c, String name, String version) {
        List<String> found = new ArrayList<>();
        Table scens = kb.table("odi_scenarios");
        for (String[] s : scens.rows()) {
            if (scens.get(s, "scen_name").equals(name) && (version == null || version.equals("-1") || scens.get(s, "scen_version").equals(version))) {
                found.add(scens.get(s, "row_id"));
            }
        }
        return found.size() == 1 ? found.get(0) : "";
    }

    private static void add(Map<String, Set<String>> deps, String from, String to, String how) {
        if (from == null || to == null || from.isEmpty() || to.isEmpty()) {
            return;
        }
        deps.computeIfAbsent(from + "\u0000" + to, k -> new LinkedHashSet<>()).add(how);
    }

    private static final Pattern VARIABLE = Pattern.compile("#(?:[A-Za-z0-9_]+\\.)*[A-Za-z_][A-Za-z0-9_]*");

    private static void entities(Kb kb, Ctx c) {
        Table entities = kb.table("entities");
        Map<String, Set<String>> writers = new LinkedHashMap<>();
        Table comps = kb.table("odi_components");
        for (String[] comp : comps.rows()) {
            String id = comps.get(comp, "row_id");
            if (c.isDatastore(id) && c.isWritten(id)) {
                String ds = c.datastoreOf(id);
                String mapping = c.mappingOf(id);
                if (!ds.isEmpty() && !mapping.isEmpty() && !isReusable(kb, mapping)) {
                    writers.computeIfAbsent(ds, k -> new TreeSet<>(Text::compare)).add(mapping);
                }
            }
        }
        Index deps = new Index(kb.table("dependencies"), "to_id");
        for (Map.Entry<String, Set<String>> e : writers.entrySet()) {
            TreeSet<String> runners = new TreeSet<>(Text::compare);
            Set<String> mappings = new LinkedHashSet<>();
            for (String mapping : e.getValue()) {
                collectMappings(kb, mapping, mappings);
                runners(deps, mapping, runners, 0);
            }
            int transformations = 0;
            int lookups = 0;
            int expressions = 0;
            Set<String> customKms = new HashSet<>();
            Set<String> variables = new HashSet<>();
            for (String mapping : mappings) {
                for (String[] comp : c.componentsByMapping.get(mapping)) {
                    String t = c.v(c.componentsByMapping, comp, "type_name");
                    if (!t.equals("DATASTORE") && !t.equals("FILE") && !t.endsWith("SIGNATURE")) {
                        transformations++;
                    }
                    if (t.equals("LOOKUP")) {
                        lookups++;
                    }
                }
                for (String[] r : c.mapRefsByMapping.get(mapping)) {
                    String km = c.v(c.mapRefsByMapping, r, "ref_object_id");
                    String[] row = c.kms.first(km);
                    if (row != null && c.v(c.kms, row, "km_origin").equals("custom")) {
                        customKms.add(km);
                    }
                }
            }
            Table exprs = kb.table("odi_expressions");
            for (String[] ex : exprs.rows()) {
                String id = exprs.get(ex, "row_id");
                if (!mappings.contains(mappingOfExpression(c, id))) {
                    continue;
                }
                String txt = exprs.get(ex, "txt");
                List<String[]> refs = c.refsByExpr.get(id);
                boolean bare = refs.size() == 1 && c.v(c.refsByExpr, refs.get(0), "ref_text").equals(txt.trim());
                if (!txt.isEmpty() && !bare) {
                    expressions++;
                }
                Matcher m = VARIABLE.matcher(txt);
                while (m.find()) {
                    variables.add(m.group());
                }
            }
            String ds = e.getKey();
            entities.row().set("row_id", kb.estate + "::entity::" + qualified(ds)).set("target_id", ds)
                    .set("mapping_ids", String.join("|", e.getValue())).set("workflow_ids", String.join("|", runners))
                    .set("transformation_count", transformations).set("lookup_count", lookups).set("expression_count", expressions)
                    .set("sql_override_count", 0).set("custom_km_count", customKms.size()).set("parameter_count", variables.size()).add();
        }
    }

    private static boolean isReusable(Kb kb, String mapping) {
        Index m = new Index(kb.table("odi_mappings"), "row_id");
        String[] row = m.first(mapping);
        return row != null && m.value(row, "is_reusable").equals("Y");
    }

    /** The mapping and every reusable mapping it uses, at any depth. */
    private static void collectMappings(Kb kb, String mapping, Set<String> out) {
        if (!out.add(mapping)) {
            return;
        }
        for (String[] d : kb.table("dependencies").rows()) {
            if (d[1].equals(mapping) && d[3].contains("uses_mapping")) {
                collectMappings(kb, d[2], out);
            }
        }
    }

    /** Packages and load plans that run an object, through package steps, scenarios and load plan steps. */
    private static void runners(Index depsByTo, String object, Set<String> out, int depth) {
        if (depth > 20) {
            return;
        }
        for (String[] d : depsByTo.get(object)) {
            String from = depsByTo.value(d, "from_id");
            String k = kindOf(from);
            if (k.equals("odi_step")) {
                String pkg = from.substring(0, from.lastIndexOf('.')).replace("::odi_step::", "::odi_package::");
                if (out.add(pkg)) {
                    runners(depsByTo, pkg, out, depth + 1);
                }
            } else if (k.equals("odi_load_plan_step")) {
                String q = qualified(from);
                String lp = from.substring(0, from.indexOf("::odi_load_plan_step::")) + "::odi_load_plan::" + q.substring(0, indexAfterGlobal(q));
                out.add(lp);
            } else if (k.equals("odi_scenario")) {
                runners(depsByTo, from, out, depth + 1);
            }
        }
    }

    /** In "_global.LP.root.step", the end of "_global.LP". */
    private static int indexAfterGlobal(String q) {
        int first = q.indexOf('.');
        int i = first + 1;
        while (i < q.length()) {
            if (q.charAt(i) == '\\') {
                i += 2;
                continue;
            }
            if (q.charAt(i) == '.') {
                return i;
            }
            i++;
        }
        return q.length();
    }

    static String mappingOfExpression(Ctx c, String exprId) {
        String at = exprId;
        for (int i = 0; i < 12 && !at.isEmpty(); i++) {
            if (kindOf(at).equals("odi_mapping")) {
                return at;
            }
            String[] o = c.objects.first(at);
            at = o == null ? "" : c.objects.value(o, "parent_id");
        }
        return "";
    }
}
