package inf2py.infa;

import inf2py.core.Index;
import inf2py.core.Kb;
import inf2py.core.Table;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Column lineage for a PowerCenter estate (Story 1.7, AD-4). For each target column loaded by a mapping, the
 * path of its value is followed from the target back to the source columns: through connectors, pass-through
 * ports, the ports and mapping variables an expression names, variable ports, Router and Union port links and
 * mapplet boundaries. Where a value starts without an upstream column (a constant, a sequence, a lookup's
 * return) the last row has an empty from_object_id. Logic the extractor cannot follow (a Java or Stored
 * Procedure transformation, for example) ends the path with a lineage_stops error; a missing link ends it with
 * a lineage_break error. Nothing is guessed.
 */
public final class Lineage {

    /** Transformation types whose logic is not in their ports, so lineage cannot be followed through them. */
    private static final Set<String> OPAQUE = Set.of("java", "custom transformation", "stored procedure",
            "external procedure", "xml parser", "xml generator", "xml source qualifier", "http transformation",
            "sql transformation", "unstructured data", "normalizer", "web service consumer", "data masking");

    private final Kb kb;
    private final Table out;
    private final Map<String, String[]> instances = new HashMap<>();
    private final Index connectorsByOwner;
    private final Index transformations;
    private final Index portsByParent;
    private final Index sourceFieldsByParent;
    private final Index variablesByParent;
    private final Index shortcutsById;
    private final Index instancesByOwner;

    private String tcol;
    private int n;
    private Set<String> visited;

    private Lineage(Kb kb) {
        this.kb = kb;
        this.out = kb.table("column_lineage");
        Table inst = kb.table("instances");
        for (String[] row : inst.rows()) {
            instances.put(inst.get(row, "parent_id") + "\u0000" + inst.get(row, "name"), row);
        }
        connectorsByOwner = new Index(kb.table("connectors"), "parent_id");
        transformations = new Index(kb.table("transformations"), "row_id");
        portsByParent = new Index(kb.table("ports"), "parent_id");
        sourceFieldsByParent = new Index(kb.table("source_fields"), "parent_id");
        variablesByParent = new Index(kb.table("mapping_variables"), "parent_id");
        shortcutsById = new Index(kb.table("shortcuts"), "row_id");
        instancesByOwner = new Index(inst, "parent_id");
    }

    public static void build(Kb kb) {
        new Lineage(kb).run();
    }

    private void run() {
        Table inst = kb.table("instances");
        Index targetFields = new Index(kb.table("target_fields"), "parent_id");
        for (String[] ti : inst.rows()) {
            String owner = inst.get(ti, "parent_id");
            if (!SharedLayer.kindOf(owner).equals("mapping") || !inst.get(ti, "type").equalsIgnoreCase("TARGET")) {
                continue;
            }
            String target = behindShortcut(inst.get(ti, "ref_object_id"));
            for (String[] field : targetFields.get(target)) {
                String fieldId = targetFields.value(field, "row_id");
                String name = targetFields.value(field, "name");
                for (String[] c : connectorsInto(owner, inst.get(ti, "name"), name)) {
                    tcol = SharedLayer.tcol(kb, fieldId);
                    n = countFor(tcol);
                    visited = new HashSet<>();
                    arrive(new ArrayDeque<>(), owner, value(c, "connectors", "frominstance"), value(c, "connectors", "fromfield"),
                            fieldId, 1, value(c, "connectors", "row_id"));
                    counts.put(tcol, n);
                }
            }
        }
    }

    private final Map<String, Integer> counts = new HashMap<>();

    private int countFor(String targetColumn) {
        return counts.getOrDefault(targetColumn, 0);
    }

    private String value(String[] row, String table, String column) {
        return kb.table(table).get(row, column);
    }

    private String behindShortcut(String id) {
        if (!id.isEmpty() && SharedLayer.kindOf(id).equals("shortcut")) {
            String[] s = shortcutsById.first(id);
            return s == null ? "" : shortcutsById.value(s, "ref_object_id");
        }
        return id;
    }

    private void row(int hop, String from, String to, String expression, String nativeId) {
        n++;
        out.row().set("row_id", kb.estate + "::hop::" + SharedLayer.qualified(tcol) + "#" + n)
                .set("target_column_id", tcol).set("hop", hop).set("from_object_id", from).set("to_object_id", to)
                .set("expression", expression).set("native_id", nativeId).add();
    }

    private List<String[]> connectorsInto(String owner, String instance, String field) {
        List<String[]> found = new ArrayList<>();
        for (String[] c : connectorsByOwner.get(owner)) {
            if (value(c, "connectors", "toinstance").equals(instance) && value(c, "connectors", "tofield").equals(field)) {
                found.add(c);
            }
        }
        return found;
    }

    /** A mapplet boundary crossed on the way in: the mapping (or outer mapplet) and the mapplet instance's name. */
    private static final class Frame {
        final String owner;
        final String instance;

        Frame(String owner, String instance) {
            this.owner = owner;
            this.instance = instance;
        }
    }

    /** The value reaches toObjectId from (instance, field) of owner, over the native link nativeId. */
    private void arrive(Deque<Frame> ctx, String owner, String instanceName, String field, String toObjectId, int hop,
            String nativeId) {
        String key = owner + "|" + instanceName + "|" + field + "|" + stack(ctx);
        String[] inst = instances.get(owner + "\u0000" + instanceName);
        if (inst == null) {
            breakAt(hop, toObjectId, nativeId, "the instance '" + instanceName + "' is not in " + owner);
            return;
        }
        String ref = behindShortcut(value(inst, "instances", "ref_object_id"));
        String kind = ref.isEmpty() ? "" : SharedLayer.kindOf(ref);
        if (kind.equals("source")) {
            String fieldId = childNamed(sourceFieldsByParent, ref, field);
            if (fieldId == null) {
                breakAt(hop, toObjectId, nativeId, "source " + ref + " has no column '" + field + "'");
                return;
            }
            row(hop, fieldId, toObjectId, "", nativeId);
        } else if (kind.equals("transformation")) {
            String[] port = port(ref, field, true);
            if (port == null) {
                breakAt(hop, toObjectId, nativeId, "transformation " + ref + " has no output port '" + field + "'");
                return;
            }
            row(hop, value(port, "ports", "row_id"), toObjectId, value(port, "ports", "expression"), nativeId);
            if (visited.add(key)) { // the row is always written; the walk upstream happens once
                inside(ctx, owner, instanceName, ref, port, hop + 1);
            }
        } else if (kind.equals("mapplet")) {
            String[] outPort = mappletPort(ref, field, "output transformation");
            if (outPort == null) {
                breakAt(hop, toObjectId, nativeId, "mapplet " + ref + " has no output port '" + field + "'");
                return;
            }
            String portId = value(outPort, "ports", "row_id");
            row(hop, portId, toObjectId, "", nativeId);
            Deque<Frame> inner = new ArrayDeque<>(ctx);
            inner.push(new Frame(owner, instanceName));
            String outInstance = instanceOf(ref, value(outPort, "ports", "parent_id"));
            if (visited.add(key)) {
                follow(inner, ref, outInstance, field, portId, hop + 1);
            }
        } else {
            breakAt(hop, toObjectId, nativeId, "the instance '" + instanceName + "' uses an object not in this estate");
        }
    }

    /** Follows the connectors into (instance, field) of owner; the value then goes on to toObjectId. */
    private void follow(Deque<Frame> ctx, String owner, String instanceName, String field, String toObjectId, int hop) {
        List<String[]> links = connectorsInto(owner, instanceName, field);
        if (links.isEmpty()) {
            String[] inst = instances.get(owner + "\u0000" + instanceName);
            String ref = inst == null ? "" : value(inst, "instances", "ref_object_id");
            if (isType(ref, "input transformation") && !ctx.isEmpty()) {
                Deque<Frame> outer = new ArrayDeque<>(ctx);
                Frame f = outer.pop();
                follow(outer, f.owner, f.instance, field, toObjectId, hop);
                return;
            }
            breakAt(hop, toObjectId, toObjectId, "nothing is connected to '" + field + "' of instance '" + instanceName + "' in " + owner);
            return;
        }
        for (String[] c : links) {
            arrive(ctx, owner, value(c, "connectors", "frominstance"), value(c, "connectors", "fromfield"), toObjectId, hop,
                    value(c, "connectors", "row_id"));
        }
    }

    /** The value of an output-side port, produced by its transformation's logic. */
    private void inside(Deque<Frame> ctx, String owner, String instanceName, String transformation, String[] port, int hop) {
        String portId = value(port, "ports", "row_id");
        String portType = value(port, "ports", "porttype").toUpperCase(Locale.ROOT);
        String type = typeOf(transformation);
        String name = value(port, "ports", "name");
        String expression = value(port, "ports", "expression");
        if (OPAQUE.contains(type)) {
            row(hop, "", portId, expression, portId);
            kb.error("lineage_stops", "", "column_lineage", portId, "lineage is not followed through a " + type
                    + " transformation: its logic is not in its ports; target column " + tcol);
            return;
        }
        if (type.equals("input transformation")) {
            if (!ctx.isEmpty()) {
                Deque<Frame> outer = new ArrayDeque<>(ctx);
                Frame f = outer.pop();
                follow(outer, f.owner, f.instance, name, portId, hop);
            } else {
                breakAt(hop, portId, portId, "a mapplet input port reached outside any mapping");
            }
            return;
        }
        if (type.startsWith("lookup") && portType.contains("LOOKUP")) {
            row(hop, "", portId, expression, portId); // the value is the lookup table's
            return;
        }
        if (type.startsWith("sequence") || (type.equals("rank") && name.equalsIgnoreCase("RANKINDEX"))) {
            row(hop, "", portId, expression, portId); // a value the transformation generates (NEXTVAL, CURRVAL, RANKINDEX)
            return;
        }
        if (type.equals("router") && !portType.contains("INPUT")) {
            String ref = value(port, "ports", "ref_field");
            String[] in = ref.isEmpty() ? null : port(transformation, ref, false);
            if (in == null) {
                row(hop, "", portId, expression, portId);
                kb.error("lineage_stops", "", "column_lineage", portId, "router output port '" + name
                        + "' names no input port in REF_FIELD; target column " + tcol);
                return;
            }
            row(hop, value(in, "ports", "row_id"), portId, "", portId);
            follow(ctx, owner, instanceName, value(in, "ports", "name"), value(in, "ports", "row_id"), hop + 1);
            return;
        }
        if (type.equals("union transformation") && !portType.contains("INPUT")) {
            List<String[]> inputs = unionInputs(transformation, port);
            if (inputs.isEmpty()) {
                row(hop, "", portId, expression, portId);
                kb.error("lineage_stops", "", "column_lineage", portId, "no input ports match union output port '" + name + "'; target column " + tcol);
            }
            for (String[] in : inputs) {
                row(hop, value(in, "ports", "row_id"), portId, "", portId);
                follow(ctx, owner, instanceName, value(in, "ports", "name"), value(in, "ports", "row_id"), hop + 1);
            }
            return;
        }
        if (portType.contains("INPUT")) {
            follow(ctx, owner, instanceName, name, portId, hop); // a pass-through port
            return;
        }
        if (expression.isEmpty()) {
            row(hop, "", portId, "", portId);
            kb.error("lineage_stops", "", "column_lineage", portId, "output port '" + name + "' of a " + type
                    + " transformation has no expression and no input; target column " + tcol);
            return;
        }
        boolean any = false;
        for (String reference : Expressions.references(expression)) {
            if (reference.startsWith(":LKP.") || reference.startsWith(":SP.")) {
                String called = reference.substring(reference.indexOf('.') + 1);
                String id = calledTransformation(owner, called);
                row(hop, id, portId, "", portId);
                if (id.isEmpty()) {
                    kb.error("lineage_break", "", "column_lineage", portId, "the expression calls " + reference
                            + ", which is not in this estate; target column " + tcol);
                }
                any = true;
                continue;
            }
            if (reference.startsWith("$$")) {
                String variable = variable(owner, reference);
                any = true;
                if (variable != null) {
                    row(hop, variable, portId, "", variable);
                } else {
                    row(hop, "", portId, expression, portId);
                    kb.error("lineage_break", "", "column_lineage", portId, "the expression uses " + reference
                            + ", which is not declared as a parameter or variable of " + owner + "; target column " + tcol);
                }
                continue;
            }
            String[] used = sibling(transformation, reference, name);
            if (used == null) {
                continue; // a function name, a keyword or a built-in variable, not a port
            }
            any = true;
            String usedId = value(used, "ports", "row_id");
            String usedType = value(used, "ports", "porttype").toUpperCase(Locale.ROOT);
            row(hop, usedId, portId, usedType.contains("INPUT") ? "" : value(used, "ports", "expression"), portId);
            if (usedType.contains("INPUT")) {
                follow(ctx, owner, instanceName, value(used, "ports", "name"), usedId, hop + 1);
            } else if (visited.add("port|" + usedId + "|" + stack(ctx))) {
                inside(ctx, owner, instanceName, transformation, used, hop + 1);
            }
        }
        if (!any) {
            row(hop, "", portId, expression, portId); // a constant or a built-in: the value starts here
        }
    }

    /** The mapplet frames the walk is inside, outermost last, so two instances of one mapplet are told apart. */
    private static String stack(Deque<Frame> ctx) {
        StringBuilder out = new StringBuilder();
        for (Frame f : ctx) {
            out.append(f.owner).append('/').append(f.instance).append('>');
        }
        return out.toString();
    }

    private void breakAt(int hop, String toObjectId, String nativeId, String message) {
        row(hop, "", toObjectId, "", nativeId);
        kb.error("lineage_break", "", "column_lineage", toObjectId, message + "; target column " + tcol);
    }

    private String typeOf(String transformation) {
        String[] tr = transformations.first(transformation);
        return tr == null ? "" : transformations.value(tr, "type").toLowerCase(Locale.ROOT);
    }

    private boolean isType(String transformation, String type) {
        return !transformation.isEmpty() && typeOf(transformation).equals(type);
    }

    /** A port of the transformation by exact name; with two of one name, the output-side or input-side one. */
    private String[] port(String transformation, String name, boolean outputSide) {
        String[] fallback = null;
        for (String[] p : portsByParent.get(transformation)) {
            if (!value(p, "ports", "name").equals(name)) {
                continue;
            }
            String t = value(p, "ports", "porttype").toUpperCase(Locale.ROOT);
            boolean output = t.contains("OUTPUT") || t.contains("VARIABLE") || t.contains("LOOKUP") || t.contains("RETURN");
            boolean input = t.contains("INPUT");
            if (outputSide ? output : input) {
                return p;
            }
            fallback = fallback == null ? p : fallback;
        }
        return fallback;
    }

    /** Another port of the same transformation named in an expression: exact case first, then any case. */
    private String[] sibling(String transformation, String reference, String self) {
        String[] anyCase = null;
        for (String[] p : portsByParent.get(transformation)) {
            String name = value(p, "ports", "name");
            if (name.equals(self) && !value(p, "ports", "porttype").toUpperCase(Locale.ROOT).contains("INPUT")) {
                continue;
            }
            if (name.equals(reference)) {
                return p;
            }
            if (anyCase == null && name.equalsIgnoreCase(reference)) {
                anyCase = p;
            }
        }
        return anyCase;
    }

    private String childNamed(Index index, String parent, String name) {
        for (String[] row : index.get(parent)) {
            if (index.value(row, "name").equals(name)) {
                return index.value(row, "row_id");
            }
        }
        return null;
    }

    private String[] mappletPort(String mapplet, String name, String transformationType) {
        for (String[] i : instancesByOwner.get(mapplet)) {
            String ref = value(i, "instances", "ref_object_id");
            if (isType(ref, transformationType)) {
                for (String[] p : portsByParent.get(ref)) {
                    if (value(p, "ports", "name").equals(name)) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    private String instanceOf(String owner, String transformation) {
        for (String[] i : instancesByOwner.get(owner)) {
            if (value(i, "instances", "ref_object_id").equals(transformation)) {
                return value(i, "instances", "name");
            }
        }
        return "";
    }

    private List<String[]> unionInputs(String transformation, String[] outputPort) {
        String group = value(outputPort, "ports", "group");
        List<String[]> ports = portsByParent.get(transformation);
        int index = 0;
        for (String[] p : ports) {
            if (value(p, "ports", "group").equals(group)) {
                if (p == outputPort) {
                    break;
                }
                index++;
            }
        }
        Map<String, List<String[]>> byGroup = new java.util.LinkedHashMap<>();
        for (String[] p : ports) {
            if (value(p, "ports", "porttype").toUpperCase(Locale.ROOT).contains("INPUT") && !value(p, "ports", "group").equals(group)) {
                byGroup.computeIfAbsent(value(p, "ports", "group"), k -> new ArrayList<>()).add(p);
            }
        }
        List<String[]> found = new ArrayList<>();
        for (List<String[]> g : byGroup.values()) {
            if (index < g.size()) {
                found.add(g.get(index));
            }
        }
        return found;
    }

    /**
     * The transformation a :LKP. or :SP. call names: an instance of the mapping or mapplet by that name, then a
     * transformation of the mapping or mapplet, then a reusable one in the same folder; exact case first, then
     * any case (PowerCenter ignores case). Never another folder (review finding 7).
     */
    private String calledTransformation(String owner, String name) {
        for (boolean exact : new boolean[] {true, false}) {
            for (String[] i : instancesByOwner.get(owner)) {
                String n = value(i, "instances", "name");
                if ((exact ? n.equals(name) : n.equalsIgnoreCase(name)) && !value(i, "instances", "ref_object_id").isEmpty()) {
                    return value(i, "instances", "ref_object_id");
                }
            }
            String folder = folderOf(owner);
            for (String[] t : kb.table("transformations").rows()) {
                String n = value(t, "transformations", "name");
                String parent = value(t, "transformations", "parent_id");
                if ((exact ? n.equals(name) : n.equalsIgnoreCase(name)) && (parent.equals(owner) || parent.equals(folder))) {
                    return value(t, "transformations", "row_id");
                }
            }
        }
        return "";
    }

    private String folderOf(String owner) {
        String[] o = kb.table("mappings").rows().stream().filter(r -> value(r, "mappings", "row_id").equals(owner)).findFirst()
                .orElse(kb.table("mapplets").rows().stream().filter(r -> value(r, "mapplets", "row_id").equals(owner)).findFirst().orElse(null));
        return o == null ? "" : o[1];
    }

    private String variable(String owner, String name) {
        for (String[] v : variablesByParent.get(owner)) {
            if (value(v, "mapping_variables", "name").equalsIgnoreCase(name)) {
                return value(v, "mapping_variables", "row_id");
            }
        }
        return null;
    }
}
