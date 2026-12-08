package inf2py.odi;

import inf2py.core.Kb;
import inf2py.core.Table;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Column lineage for an ODI estate (Story 2.4, AD-4). Each attribute of a written datastore component that has
 * an expression is a target column. Its value is followed back through the expression's references
 * (SnpMapExprRef) to the attributes they name, through their own expressions, to attributes of source datastore
 * components, which stand for source columns. A reference into a reusable mapping is followed inside it, and its
 * input signature leads back out to the calling mapping. An expression with no reference starts the value (a
 * constant); a reference that cannot be followed is a lineage_break error. Nothing is guessed.
 */
final class OdiLineage {

    private final Kb kb;
    private final OdiShared.Ctx c;
    private final Table out;
    private final Map<String, Integer> counts = new HashMap<>();
    private String tcol;
    private int n;
    private Set<String> visited;
    private final Set<String> reportedFunctions = new HashSet<>();

    private OdiLineage(Kb kb, OdiShared.Ctx c) {
        this.kb = kb;
        this.c = c;
        this.out = kb.table("column_lineage");
    }

    static void build(Kb kb, OdiShared.Ctx c) {
        new OdiLineage(kb, c).run();
    }

    /** A reusable-mapping component the walk entered: where to come back out. */
    private static final class Frame {
        final String component;

        Frame(String component) {
            this.component = component;
        }
    }

    private void run() {
        Table comps = kb.table("odi_components");
        for (String[] comp : comps.rows()) {
            String id = comps.get(comp, "row_id");
            if (!c.isDatastore(id) || !c.isWritten(id) || isReusableMapping(c.mappingOf(id))) {
                continue;
            }
            for (String[] cp : c.cpsByComponent.get(id)) {
                for (String[] a : c.attrsByCp.get(c.v(c.cpsByComponent, cp, "row_id"))) {
                    String attr = c.v(c.attrsByCp, a, "row_id");
                    List<String[]> exprs = c.exprsByOwner.get(attr);
                    if (exprs.isEmpty()) {
                        continue;
                    }
                    String column = c.columnOfAttr(attr);
                    if (column.isEmpty()) {
                        kb.error("lineage_break", "", "column_lineage", attr, "the target attribute has no datastore column of its name");
                        continue;
                    }
                    tcol = kb.estate + "::tcol::" + OdiShared.qualified(column);
                    n = counts.getOrDefault(tcol, 0);
                    visited = new HashSet<>();
                    for (String[] e : exprs) {
                        row(1, attr, column, c.v(c.exprsByOwner, e, "txt"), c.v(c.exprsByOwner, e, "row_id"));
                        expression(new ArrayDeque<>(), c.v(c.exprsByOwner, e, "row_id"), attr, 2);
                    }
                    counts.put(tcol, n);
                }
            }
        }
    }

    private boolean isReusableMapping(String mapping) {
        Table m = kb.table("odi_mappings");
        for (String[] row : m.rows()) {
            if (m.get(row, "row_id").equals(mapping)) {
                return m.get(row, "is_reusable").equals("Y");
            }
        }
        return false;
    }

    private void row(int hop, String from, String to, String expression, String nativeId) {
        n++;
        out.row().set("row_id", kb.estate + "::hop::" + OdiShared.qualified(tcol) + "#" + n).set("target_column_id", tcol)
                .set("hop", hop).set("from_object_id", from).set("to_object_id", to).set("expression", expression)
                .set("native_id", nativeId).add();
    }

    /** The value of {@code to} is computed by expression {@code expr}: follow every reference it holds. */
    private void expression(Deque<Frame> ctx, String expr, String to, int hop) {
        List<String[]> refs = c.refsByExpr.get(expr);
        if (refs.isEmpty()) {
            String[] e = c.exprs.first(expr);
            row(hop, "", to, e == null ? "" : c.v(c.exprs, e, "txt"), expr); // a constant: the value starts here
            return;
        }
        for (String[] r : refs) {
            String refId = c.v(c.refsByExpr, r, "row_id");
            String attr = c.v(c.refsByExpr, r, "i_ref_map_attr_id");
            Deque<Frame> next = ctx;
            if (attr.isEmpty()) {
                String mapRef = c.v(c.refsByExpr, r, "i_ref_map_ref_id");
                String target = c.refTarget(mapRef);
                String k = OdiShared.kindOf(target);
                String adapter = adapter(mapRef);
                if (adapter.equals("IUserFunction") && target.isEmpty() && reportedFunctions.add(refId)) {
                    // O30: a user function the export names but does not hold; its arguments are still followed.
                    kb.error("lineage_break", "", "column_lineage", refId, "the user function " + c.v(c.refsByExpr, r, "ref_text")
                            + " the expression uses is not in this estate; its definition is needed; target column " + tcol);
                }
                if (adapter.equals("IUserFunction") || c.v(c.refsByExpr, r, "i_ref_map_comp_id").length() > 0) {
                    continue; // a function name or a component name, not a value
                }
                if (adapter.equals("ISequence") || adapter.equals("IVariable")) {
                    row(hop, target, to, "", refId);
                    if (target.isEmpty()) {
                        kb.error("lineage_break", "", "column_lineage", refId, "the " + (adapter.equals("ISequence") ? "sequence " : "variable ")
                                + c.v(c.refsByExpr, r, "ref_text") + " the expression uses is not in this estate; its definition is needed; target column " + tcol);
                    }
                    continue;
                }
                if (k.equals("odi_attribute")) {
                    attr = target; // an attribute of a reusable mapping, reached through the calling component
                    String caller = c.componentOfAttr(to);
                    next = new ArrayDeque<>(ctx);
                    next.push(new Frame(callerComponent(caller, to)));
                } else {
                    row(hop, "", to, "", refId);
                    kb.error("lineage_break", "", "column_lineage", refId, "the reference " + c.v(c.refsByExpr, r, "ref_text")
                            + " names no attribute in this estate; target column " + tcol);
                    continue;
                }
            }
            attribute(next, attr, to, hop, refId);
        }
    }

    private String adapter(String mapRefId) {
        String[] r = mapRefId.isEmpty() ? null : c.mapRefs.first(mapRefId);
        return r == null ? "" : c.v(c.mapRefs, r, "adapter_intf_type");
    }

    /** For a reference from the calling mapping into a reusable mapping: the REUSABLEMAPPING component used. */
    private String callerComponent(String component, String fromAttr) {
        return component;
    }

    /** The value reaches {@code to} from attribute {@code attr} (over native row {@code nativeId}). */
    private void attribute(Deque<Frame> ctx, String attr, String to, int hop, String nativeId) {
        String component = c.componentOfAttr(attr);
        String type = c.typeOf(component);
        List<String[]> exprs = c.exprsByOwner.get(attr);
        if (c.isDatastore(component) && exprs.isEmpty()) {
            row(hop, attr, to, "", nativeId);
            String column = c.columnOfAttr(attr);
            if (column.isEmpty()) {
                row(hop + 1, "", attr, "", attr);
                kb.error("lineage_break", "", "column_lineage", attr, "the source attribute has no datastore column of its name; target column " + tcol);
            } else {
                row(hop + 1, column, attr, "", attr);
            }
            return;
        }
        if (type.equals("REUSABLEMAPPING") && exprs.isEmpty()) {
            // An output of a reusable mapping as used here: inside, it is the input of that mapping's OUTPUTSIGNATURE.
            row(hop, attr, to, "", nativeId);
            String inner = signatureAttribute(c.refTarget(c.v(c.components, c.components.first(component), "i_map_ref_id")),
                    "OUTPUTSIGNATURE", OdiShared.nameOf(attr));
            if (inner.isEmpty()) {
                row(hop + 1, "", attr, "", attr);
                kb.error("lineage_break", "", "column_lineage", attr, "the reusable mapping this component uses is not in this estate,"
                        + " or has no output " + OdiShared.nameOf(attr) + "; target column " + tcol);
                return;
            }
            Deque<Frame> inside = new ArrayDeque<>(ctx);
            inside.push(new Frame(component));
            if (visited.add(inner + "|" + stack(inside))) {
                attribute(inside, inner, attr, hop + 1, inner);
            }
            return;
        }
        if (type.equals("INPUTSIGNATURE") && exprs.isEmpty()) {
            row(hop, attr, to, "", nativeId);
            if (ctx.isEmpty()) {
                kb.error("lineage_break", "", "column_lineage", attr, "a reusable mapping's input reached without a calling mapping; target column " + tcol);
                return;
            }
            Deque<Frame> outer = new ArrayDeque<>(ctx);
            Frame f = outer.pop();
            String outerAttr = inputAttribute(f.component, OdiShared.nameOf(attr));
            if (outerAttr.isEmpty()) {
                kb.error("lineage_break", "", "column_lineage", attr, "the calling component " + f.component + " has no input attribute "
                        + OdiShared.nameOf(attr) + "; target column " + tcol);
                return;
            }
            attribute(outer, outerAttr, attr, hop + 1, outerAttr);
            return;
        }
        if (exprs.isEmpty()) {
            row(hop, attr, to, "", nativeId);
            row(hop + 1, "", attr, "", attr);
            kb.error("lineage_break", "", "column_lineage", attr, "the attribute has no expression and is not a source column; target column " + tcol);
            return;
        }
        for (String[] e : exprs) {
            String txt = c.v(c.exprsByOwner, e, "txt");
            row(hop, attr, to, txt, nativeId);
            String key = attr + "|" + c.v(c.exprsByOwner, e, "row_id") + "|" + stack(ctx);
            if (visited.add(key)) {
                expression(ctx, c.v(c.exprsByOwner, e, "row_id"), attr, hop + 1);
            }
        }
    }

    /** In a reusable mapping, the attribute of that name on its OUTPUTSIGNATURE (or INPUTSIGNATURE) component. */
    private String signatureAttribute(String mapping, String signature, String name) {
        if (mapping.isEmpty()) {
            return "";
        }
        for (String[] comp : c.componentsByMapping.get(mapping)) {
            if (!c.v(c.componentsByMapping, comp, "type_name").equals(signature)) {
                continue;
            }
            for (String[] cp : c.cpsByComponent.get(c.v(c.componentsByMapping, comp, "row_id"))) {
                for (String[] a : c.attrsByCp.get(c.v(c.cpsByComponent, cp, "row_id"))) {
                    if (c.v(c.attrsByCp, a, "name").equals(name)) {
                        return c.v(c.attrsByCp, a, "row_id");
                    }
                }
            }
        }
        return "";
    }

    /** An input attribute of the calling REUSABLEMAPPING component, by name. */
    private String inputAttribute(String component, String name) {
        for (String[] cp : c.cpsByComponent.get(component)) {
            if (!c.v(c.cpsByComponent, cp, "direction").equals("I")) {
                continue;
            }
            for (String[] a : c.attrsByCp.get(c.v(c.cpsByComponent, cp, "row_id"))) {
                if (c.v(c.attrsByCp, a, "name").equals(name)) {
                    return c.v(c.attrsByCp, a, "row_id");
                }
            }
        }
        return "";
    }

    private static String stack(Deque<Frame> ctx) {
        StringBuilder s = new StringBuilder();
        for (Frame f : ctx) {
            s.append(f.component).append('>');
        }
        return s.toString();
    }
}
