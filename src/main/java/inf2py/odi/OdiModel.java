package inf2py.odi;

import inf2py.core.Credentials;
import inf2py.core.Kb;
import inf2py.core.Kind;
import inf2py.core.Kinds;
import inf2py.core.RowId;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.core.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Turns the objects read from an ODI estate into native tables (Stories 2.1 to 2.3). ODI objects point at each
 * other through internal numbers; those are used here only to find the related object in the same estate.
 * Identifiers are built from names along each object's parent chain (AD-8). A parent that cannot be found is an
 * errors.csv row and an identifier under {@code _unresolved}; nothing is guessed.
 */
public final class OdiModel {

    private final Kb kb;
    private final List<OdiRecord> records = new ArrayList<>();
    /** Per class and field: value to the records holding it, in export order. */
    private final Map<String, Map<String, Map<String, List<OdiRecord>>>> indexes = new HashMap<>();
    private final Map<OdiRecord, RowId> ids = new IdentityHashMap<>();
    private final Map<OdiRecord, RowId> parents = new IdentityHashMap<>();
    private final Map<OdiRecord, Boolean> resolving = new IdentityHashMap<>();
    /** Per class: how many objects were the same object exported again, identical in every field, and merged. */
    public final Map<String, Integer> merged = new LinkedHashMap<>();
    /** Per class: how many rows were written. */
    public final Map<String, Integer> written = new LinkedHashMap<>();
    private final Map<String, Integer> usedTexts = new HashMap<>();

    public OdiModel(Kb kb) {
        this.kb = kb;
    }

    /** Adds one object read from a file; an identical repeat of an object already added is merged (D17). */
    public void add(OdiRecord record) {
        OdiClass spec = OdiSpecs.CLASSES.get(record.cls);
        String idField = spec != null ? spec.idField : record.cls.equals("SnpTxtHeader") || record.cls.equals("SnpMtxt") ? "ITxt" : null;
        String key = idField == null ? null : record.cls + "\u0000" + record.get(idField);
        if (key != null && !record.get(idField).isEmpty()) {
            for (OdiRecord earlier : seen.getOrDefault(key, List.of())) {
                if (earlier.values.equals(record.values)) {
                    merged.merge(record.cls, 1, Integer::sum);
                    return;
                }
            }
            seen.computeIfAbsent(key, k -> new ArrayList<>()).add(record);
        }
        records.add(record);
        indexes.clear();
        xrefs = null;
    }

    /** Objects already added, by class and internal number, to recognise an identical repeat. */
    private final Map<String, List<OdiRecord>> seen = new HashMap<>();

    private Map<String, List<OdiRecord>> index(String cls, String field) {
        Map<String, List<OdiRecord>> byField = indexes.computeIfAbsent(cls, k -> new HashMap<>()).get(field);
        if (byField == null) {
            byField = new LinkedHashMap<>();
            for (OdiRecord r : records) {
                if (r.cls.equals(cls)) {
                    byField.computeIfAbsent(r.get(field), k -> new ArrayList<>()).add(r);
                }
            }
            indexes.get(cls).put(field, byField);
        }
        return byField;
    }

    private OdiRecord lookup(String cls, String field, String value) {
        List<OdiRecord> found = index(cls, field).get(value);
        return found == null || found.isEmpty() ? null : found.get(0);
    }

    /** Per file: RefKey (such as SNP_MAPPING.38) to that file's cross-reference record (D110). */
    private Map<String, Map<String, OdiRecord>> xrefs;
    /** Ambiguous or conflicting references already reported, so each is reported once. */
    private final java.util.Set<String> reportedRefs = new java.util.HashSet<>();

    /**
     * The object an internal number of {@code from} points at (D110). Internal numbers are unique only inside one
     * repository, so an estate holding exports of more than one can hold two objects with one number. In order:
     * <ol>
     * <li>the file's own cross-reference for that number names the object by global identifier: that object, or
     * none when the estate does not hold it (never another object that happens to share the number);</li>
     * <li>an object with that number in the same file;</li>
     * <li>the object with that number elsewhere in the estate, when every object with it is the same object (one
     * global identifier); otherwise none, reported.</li>
     * </ol>
     */
    private OdiRecord resolve(OdiRecord from, String cls, String field, String value) {
        List<OdiRecord> found = index(cls, field).getOrDefault(value, List.of());
        OdiClass spec = OdiSpecs.CLASSES.get(cls);
        String idField = spec != null ? spec.idField : OdiSpecs.TEXT_CLASSES.contains(cls) ? "ITxt" : null;
        if (field.equals(idField)) {
            OdiRecord x = xref(from.file, "SNP_" + cls.substring(3).toUpperCase(java.util.Locale.ROOT) + "." + value);
            String gid = x == null ? "" : x.get("RefObjGlobalId");
            if (!gid.isEmpty()) {
                List<OdiRecord> same = index(cls, "GlobalId").getOrDefault(gid, List.of());
                if (!same.isEmpty()) {
                    return sameFileFirst(same, from.file);
                }
                if (!found.isEmpty()) {
                    report(from, cls, value, "the file's cross-reference says " + cls + " " + value + " is '"
                            + x.get("RefObjFQName") + "' (global id " + gid + "), which is not in this estate; the "
                            + found.size() + " object(s) with that number here are other objects, so none is linked");
                }
                return null;
            }
        }
        if (found.isEmpty()) {
            return null;
        }
        for (OdiRecord r : found) {
            if (r.file.equals(from.file)) {
                return r;
            }
        }
        if (found.size() == 1) {
            return found.get(0);
        }
        String gid = found.get(0).get("GlobalId");
        for (OdiRecord r : found) {
            if (gid.isEmpty() || !r.get("GlobalId").equals(gid)) {
                report(from, cls, value, found.size() + " different " + cls + " objects have the number " + value
                        + " in this estate (exports of more than one repository?) and this file has no cross-reference"
                        + " saying which one it means; none is linked");
                return null;
            }
        }
        return found.get(0);
    }

    private static OdiRecord sameFileFirst(List<OdiRecord> rs, String file) {
        for (OdiRecord r : rs) {
            if (r.file.equals(file)) {
                return r;
            }
        }
        return rs.get(0);
    }

    private OdiRecord xref(String file, String key) {
        if (xrefs == null) {
            xrefs = new HashMap<>();
            for (OdiRecord r : records) {
                if (r.cls.equals(OdiSpecs.XREF_CLASS)) {
                    xrefs.computeIfAbsent(r.file, k -> new HashMap<>()).putIfAbsent(r.get("RefKey"), r);
                }
            }
        }
        return xrefs.getOrDefault(file, Map.of()).get(key);
    }

    private void report(OdiRecord from, String cls, String value, String message) {
        if (reportedRefs.add(from.file + "\u0000" + from.cls + "\u0000" + from.position + "\u0000" + cls + "\u0000" + value)) {
            kb.error("unresolved_reference", from.file, from.cls + " #" + from.position, "", message);
        }
    }

    private String targetField(String cls, String given) {
        if (given != null) {
            return given;
        }
        OdiClass spec = OdiSpecs.CLASSES.get(cls);
        return spec == null ? null : spec.idField;
    }

    private String kindOf(OdiClass spec, OdiRecord r) {
        return spec.altKind != null && r.get("TrtType").equals("U") ? spec.altKind : spec.kind;
    }

    private String tableOf(OdiClass spec, OdiRecord r) {
        return spec.altTable != null && r.get("TrtType").equals("U") ? spec.altTable : spec.table;
    }

    /** The parent's identifier, or null when the object has none (root or _global); an unresolved parent is reported. */
    private RowId parent(OdiRecord r) {
        if (parents.containsKey(r)) {
            return parents.get(r);
        }
        OdiClass spec = OdiSpecs.CLASSES.get(r.cls);
        RowId found = null;
        for (OdiClass.Parent p : spec.parents) {
            String value = r.get(p.field);
            if (value.isEmpty()) {
                continue;
            }
            OdiRecord target = resolve(r, p.cls, targetField(p.cls, p.target), value);
            if (target != null && target != r) {
                found = id(target);
            }
            break;
        }
        parents.put(r, found);
        return found;
    }

    /** The first parent field holding a value whose object is not in the estate, or null. */
    private String missingParent(OdiRecord r) {
        OdiClass spec = OdiSpecs.CLASSES.get(r.cls);
        for (OdiClass.Parent p : spec.parents) {
            String value = r.get(p.field);
            if (!value.isEmpty()) {
                return resolve(r, p.cls, targetField(p.cls, p.target), value) == null ? p.field + "=" + value + " (" + p.cls + ")" : null;
            }
        }
        return null;
    }

    RowId id(OdiRecord r) {
        RowId known = ids.get(r);
        if (known != null) {
            return known;
        }
        if (resolving.containsKey(r)) {
            throw new IllegalStateException("a parent cycle at " + r.cls + " in " + r.file);
        }
        resolving.put(r, true);
        OdiClass spec = OdiSpecs.CLASSES.get(r.cls);
        String kind = kindOf(spec, r);
        Kind k = Kinds.get(kind);
        String[] names = names(spec, r);
        RowId parent = parent(r);
        RowId id;
        if (parent != null && k.parents.contains(parent.kind.word)) {
            id = parent.child(kind, names);
        } else if (parent == null && missingParent(r) == null && spec.globalFallback) {
            id = Kinds.global(kb.estate, kind, names);
        } else if (parent == null && missingParent(r) == null && k.isRoot()) {
            id = Kinds.root(kb.estate, kind, names);
        } else {
            id = Kinds.unresolved(kb.estate, kind, names);
            String why = parent != null ? "its parent " + parent + " is of a kind " + kind + " does not allow"
                    : missingParent(r) != null ? "its parent " + missingParent(r) + " is not in this estate" : "it names no parent";
            kb.error("unresolved_reference", r.file, r.cls + " #" + r.position, id.toString(), "the parent of this " + r.cls
                    + " object could not be found: " + why);
        }
        resolving.remove(r);
        ids.put(r, id);
        return id;
    }

    private String[] names(OdiClass spec, OdiRecord r) {
        List<String> out = new ArrayList<>();
        for (OdiClass.Name n : spec.names) {
            if (n.ordinal) {
                out.add(Integer.toString(ordinal(r)));
            } else if (n.technologies) {
                TreeSet<String> techs = new TreeSet<>(Text::compare);
                for (OdiRecord t : index("SnpUfuncTechno", "IUfuncImpl").getOrDefault(r.get("IUfuncImpl"), List.of())) {
                    techs.add(t.get("TechIntName"));
                }
                out.add(String.join("+", techs));
            } else if (n.refCls != null) {
                OdiRecord target = resolve(r, n.refCls, targetField(n.refCls, n.refTarget), r.get(n.field));
                out.add(target == null ? r.get(n.field) : target.get(n.refName));
            } else {
                out.add(r.get(n.field));
            }
        }
        return out.toArray(new String[0]);
    }

    private final Map<String, List<OdiRecord>> siblings = new HashMap<>();

    /** The object's place among objects of its class with the same parent, from 1, in export order. */
    int ordinal(OdiRecord r) {
        RowId parent = parent(r);
        String key = r.cls + "\u0000" + (parent == null ? "" : parent.toString());
        List<OdiRecord> group = siblings.get(key);
        if (group == null) {
            group = new ArrayList<>();
            for (OdiRecord o : records) {
                if (o.cls.equals(r.cls)) {
                    RowId p = parent(o);
                    if ((p == null ? "" : p.toString()).equals(key.substring(key.indexOf('\u0000') + 1))) {
                        group.add(o);
                    }
                }
            }
            siblings.put(key, group);
        }
        return group.indexOf(r) + 1;
    }

    /** Writes every table. Call once, after every file has been read. */
    public void build() {
        for (TableDef def : OdiTables.all()) {
            kb.add(def);
        }
        Map<String, Integer> positions = new HashMap<>();
        for (OdiRecord r : records) {
            OdiClass spec = OdiSpecs.CLASSES.get(r.cls);
            if (spec == null) {
                continue;
            }
            RowId id = id(r);
            RowId parent = parent(r);
            Map<String, String> columns = OdiTables.COLUMNS.get(r.cls);
            Table table = kb.table(tableOf(spec, r));
            Table.Row row = table.row().set("row_id", id.toString()).set("parent_id", parent == null ? "" : parent.toString());
            String positionKey = r.cls + "\u0000" + (parent == null ? "" : parent.toString());
            row.set("position", positions.merge(positionKey, 1, Integer::sum));
            boolean withheld = false;
            for (Map.Entry<String, String> c : columns.entrySet()) {
                String field = c.getKey();
                if (field.startsWith("text:") || field.startsWith("ref:") || field.startsWith("extra:")) {
                    continue;
                }
                String value = r.get(field);
                if (!value.isEmpty() && (OdiTables.withheldField(field) || Credentials.looksLikeCipher(value) && !isPlainKey(field))) {
                    withheld = true;
                    value = "";
                }
                row.set(c.getValue(), value);
            }
            for (Map.Entry<String, String> c : columns.entrySet()) {
                if (c.getKey().startsWith("text:")) {
                    String field = c.getKey().substring(5);
                    String[] text = text(spec, r, field);
                    if (text != null && text[1].equals("withheld")) {
                        withheld = true;
                    } else if (text != null) {
                        row.set(c.getValue(), text[0]);
                    }
                } else if (c.getKey().startsWith("ref:")) {
                    String field = c.getKey().substring(4);
                    OdiClass.Ref ref = spec.refs.stream().filter(x -> x.field.equals(field)).findFirst().orElse(null);
                    String value = r.get(field);
                    if (ref != null && !value.isEmpty()) {
                        OdiRecord target = resolve(r, ref.cls, targetField(ref.cls, ref.target), value);
                        if (target != null) {
                            row.set(c.getValue(), id(target).toString());
                        }
                    }
                }
            }
            if (r.cls.equals("SnpMapRef")) {
                row.set("ref_object_id", mapRefTarget(r));
            }
            if (r.cls.equals("SnpTrt")) {
                row.set("km_origin", r.get("TrtType").equals("U") ? "" : r.get("IsSeeded").equals("1") ? "standard"
                        : r.get("IsSeeded").equals("0") ? "custom" : "");
            }
            if (r.cls.equals("SnpLpStep") && !r.get("ScenName").isEmpty()) {
                // Version -1 (or none) is "the latest": settled only when the estate holds one version of the scenario.
                String version = r.get("ScenVersion");
                boolean latest = version.isEmpty() || version.equals("-1");
                List<OdiRecord> versions = index("SnpScen", "ScenName").getOrDefault(r.get("ScenName"), List.of());
                OdiRecord scen = null;
                for (OdiRecord s : versions) {
                    if (s.get("ScenVersion").equals(version) || (latest && versions.size() == 1)) {
                        scen = s;
                    }
                }
                row.set("scenario_id", scen == null ? "" : id(scen).toString());
                if (scen == null) {
                    kb.error("unresolved_reference", r.file, "SnpLpStep.ScenName", id(r).toString(), "the scenario '"
                            + r.get("ScenName") + "' version '" + version + "' this load plan step runs is "
                            + (latest && versions.size() > 1 ? "in this estate in " + versions.size()
                                    + " versions, and the export does not say which is the latest"
                                    : "not in this estate")
                            + "; export the scenario, or the project holding the mapping or package it was generated from");
                }
            }
            row.set("withheld", withheld);
            row.add();
            written.merge(r.cls, 1, Integer::sum);
        }
    }

    /** Internal numbers and hashes never hold secrets; a cipher-like value there is kept. */
    private static boolean isPlainKey(String field) {
        return field.startsWith("I") && Character.isUpperCase(field.length() > 1 ? field.charAt(1) : 'x') || field.endsWith("Hash")
                || field.equals("GlobalId") || field.endsWith("Guid");
    }

    /** {text, "ok" | "withheld"} for a text field, or null when empty or not found (then an error is written). */
    private String[] text(OdiClass spec, OdiRecord r, String field) {
        String value = r.get(field);
        if (value.isEmpty()) {
            return null;
        }
        List<String> order = spec.master ? List.of("SnpMtxt", "SnpTxtHeader") : List.of("SnpTxtHeader", "SnpMtxt");
        for (String cls : order) {
            OdiRecord t = resolve(r, cls, "ITxt", value);
            if (t != null) {
                usedTexts.merge(cls + "\u0000" + value, 1, Integer::sum);
                String enc = t.get("Enc");
                if (!enc.isEmpty() && !enc.equals("0")) {
                    return new String[] {"", "withheld"};
                }
                String text = cls.equals("SnpMtxt") && !t.get("FullTxt").isEmpty() ? t.get("FullTxt") : t.get("Txt");
                return new String[] {text, "ok"};
            }
        }
        kb.error("unresolved_reference", r.file, r.cls + "." + field, id(r).toString(), "the text " + field + "=" + value
                + " is not in this estate");
        return null;
    }

    /** What an SnpMapRef refers to: by its internal number within the estate, else by its qualified name; else empty. */
    /**
     * Whether an expression reference's qualified name, such as
     * {@code component:OUTPUTSIGNATURE.connectorpoint:INPUT1.ACCOUNT_STATUS.EXPRESSION0}, names the expression found:
     * its component, connector point and attribute appear in the found Row identifier, in that order. A name of
     * another shape is not checked.
     */
    static boolean namesAgree(String qualifiedName, String foundId) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^component:([^.]+)\\.connectorpoint:([^.]+)\\.(.+)\\.EXPRESSION\\d+$")
                .matcher(qualifiedName);
        if (!m.matches()) {
            return true;
        }
        return foundId.contains("." + m.group(1) + "." + m.group(2) + "." + m.group(3) + ".");
    }

    private String mapRefTarget(OdiRecord r) {
        Map<String, String[]> byType = new HashMap<>();
        byType.put("IDataStore", new String[] {"SnpTable", "ITable"});
        byType.put("IColumn", new String[] {"SnpCol", "ICol"});
        byType.put("IKnowledgeModule", new String[] {"SnpTrt", "ITrt"});
        byType.put("IProcedure", new String[] {"SnpTrt", "ITrt"});
        byType.put("IReusableMapping", new String[] {"SnpMapping", "IMapping"});
        byType.put("IMapping", new String[] {"SnpMapping", "IMapping"});
        byType.put("IMapAttribute", new String[] {"SnpMapAttr", "IMapAttr"});
        byType.put("IMapComponent", new String[] {"SnpMapComp", "IMapComp"});
        byType.put("IMapExpression", new String[] {"SnpMapExpr", "IMapExpr"});
        byType.put("IMapConnectorPoint", new String[] {"SnpMapCp", "IMapCp"});
        byType.put("IContext", new String[] {"SnpContext", "IContext"});
        byType.put("ILogicalSchema", new String[] {"SnpLschema", "ILschema"});
        byType.put("IUserFunction", new String[] {"SnpUfunc", "IUfunc"});
        byType.put("IDataType", new String[] {"SnpDt", "IDt"});
        byType.put("IVariable", new String[] {"SnpVar", "IVar"});
        byType.put("ISequence", new String[] {"SnpSequence", "SeqId"});
        String type = r.get("AdapterIntfType");
        String[] target = byType.get(type);
        if (target == null) {
            return "";
        }
        if (!r.get("IRefId").isEmpty()) {
            OdiRecord t = resolve(r, target[0], target[1], r.get("IRefId"));
            if (t != null && OdiSpecs.CLASSES.containsKey(t.cls)) {
                String found = id(t).toString();
                if (type.equals("IMapExpression") && !namesAgree(r.get("QualifiedName"), found)) {
                    // O31: the export's own number and GUID lead to an expression the reference's name does not name.
                    kb.error("map_reference_mismatch", r.file, "SnpMapRef.IRefId", id(r).toString(), "the map reference named '"
                            + r.get("QualifiedName") + "' leads, by its number, to " + found
                            + ", which its name does not name; left unresolved");
                    return "";
                }
                return found;
            }
        }
        String qn = r.get("QualifiedName");
        if (type.equals("IDataStore") && qn.indexOf('.') > 0) {
            OdiRecord model = lookup("SnpModel", "CodMod", qn.substring(0, qn.indexOf('.')));
            if (model != null) {
                for (OdiRecord t : index("SnpTable", "TableName").getOrDefault(qn.substring(qn.indexOf('.') + 1), List.of())) {
                    if (t.get("IMod").equals(model.get("IMod"))) {
                        return id(t).toString();
                    }
                }
            }
        }
        if (type.equals("IKnowledgeModule") || type.equals("IProcedure")) {
            List<OdiRecord> kms = index("SnpTrt", "TrtName").getOrDefault(qn, List.of());
            if (kms.size() == 1) {
                return id(kms.get(0)).toString(); // only an unambiguous name
            }
        }
        if (type.equals("IContext")) {
            OdiRecord t = lookup("SnpContext", "ContextCode", qn);
            return t == null ? "" : id(t).toString();
        }
        if (type.equals("ILogicalSchema")) {
            OdiRecord t = lookup("SnpLschema", "LschemaName", qn);
            return t == null ? "" : id(t).toString();
        }
        return "";
    }

    /** Text objects (per class) that no owner points at: they are reported as not read. */
    public Map<String, Integer> unusedTexts() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (OdiRecord r : records) {
            if (OdiSpecs.TEXT_CLASSES.contains(r.cls) && !usedTexts.containsKey(r.cls + "\u0000" + r.get("ITxt"))) {
                out.merge(r.cls + "\u0000" + r.file, 1, Integer::sum);
            }
        }
        return out;
    }

    /** Texts that at least one owner points at, per class. */
    public Map<String, Integer> usedTextCounts() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (OdiRecord r : records) {
            if (OdiSpecs.TEXT_CLASSES.contains(r.cls) && usedTexts.containsKey(r.cls + "\u0000" + r.get("ITxt"))) {
                out.merge(r.cls, 1, Integer::sum);
            }
        }
        return out;
    }

    public List<OdiRecord> records() {
        return records;
    }
}
