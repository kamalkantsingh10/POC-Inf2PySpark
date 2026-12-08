package inf2py.in.powercenter;

import inf2py.core.Credentials;
import inf2py.core.Kb;
import inf2py.core.Kind;
import inf2py.core.Kinds;
import inf2py.core.RowId;
import inf2py.core.Table;
import inf2py.in.xml.RecordingXml;
import inf2py.in.xml.Unread;
import inf2py.in.xml.XmlException;
import inf2py.infa.AttrCol;
import inf2py.infa.ElementSpec;
import inf2py.infa.PcSpecs;
import java.util.LinkedHashMap;
import java.util.Map;
import org.w3c.dom.Element;

/**
 * Reads PowerCenter export files (powrmart.dtd) into the native tables of {@link PcSpecs}, through the
 * recording wrapper (AD-6). Each element under a declared parent becomes one row; its declared attributes
 * become columns, exactly as exported (AD-7). Whatever is not declared is left unread and reported.
 */
public final class PcReader {

    private final Kb kb;
    /** Per element tag: how many the files hold. */
    public final Map<String, Integer> found = new LinkedHashMap<>();
    /** Per element tag: how many rows were written for it. */
    public final Map<String, Integer> written = new LinkedHashMap<>();
    /** Per element tag: how many were the same object exported again, identical in every column, and merged. */
    public final Map<String, Integer> merged = new LinkedHashMap<>();
    /** Per table, the rows written for each identifier, to recognise an identical repeat. */
    private final Map<String, Map<String, java.util.List<String[]>>> rowsById = new LinkedHashMap<>();
    private int filesRead;

    public PcReader(Kb kb) {
        this.kb = kb;
        for (ElementSpec spec : PcSpecs.all()) {
            if (!kb.has(spec.table.name)) {
                kb.add(spec.table);
            }
        }
    }

    public int filesRead() {
        return filesRead;
    }

    /** Reads one file; a file that does not parse or is not a PowerCenter export becomes an errors.csv row. */
    public void read(String path, byte[] bytes) {
        RecordingXml xml;
        try {
            xml = RecordingXml.parse(bytes);
        } catch (XmlException e) {
            kb.error("bad_xml", path, e.location, "", e.getMessage());
            return;
        }
        Element root = xml.root();
        if (!RecordingXml.tag(root).equals("POWERMART")) {
            kb.error("not_powercenter", path, RecordingXml.tag(root), "",
                    "the root element is " + RecordingXml.tag(root) + ", not POWERMART; the file was not read");
            return;
        }
        filesRead++;
        xml.elementCountsByParent().forEach((pair, n) -> found.merge(coverageKey(pair[0], pair[1]), n, Integer::sum));
        written.merge("POWERMART", 1, Integer::sum);
        kb.manifest("source_version", path, xml.attr(root, "REPOSITORY_VERSION"));
        kb.manifest("source_created", path, xml.attr(root, "CREATION_DATE"));
        Map<String, Integer> rootPositions = new LinkedHashMap<>();
        for (Element child : xml.childElements(root)) {
            element(xml, path, child, root, null, rootPositions.merge(RecordingXml.tag(child), 1, Integer::sum));
        }
        for (String[] problem : xml.problems()) {
            kb.error("xml_problem", path, problem[0], "", problem[1]
                    + " (a value may differ from the file, for example an undeclared entity is left out)");
        }
        for (String place : xml.normalisedAttributes()) {
            kb.error("normalised_whitespace", path, place, "", "a line break or tab inside this attribute value was"
                    + " turned into a space by the XML rules; the value in the Knowledge Base differs from the raw file");
        }
        for (Unread u : xml.unread()) {
            kb.unparsed().row().set("file", path).set("path", u.path).set("node_type", u.nodeType)
                    .set("count", u.count).set("example", u.example).add();
        }
    }

    /** The repository the element being read sits in, so two repositories are never merged (D11, D17). */
    private String repository = "";

    /** The coverage key of an element: its tag, or "TAG under PARENT" when the tag is read into several tables. */
    public static String coverageKey(String tag, String parentTag) {
        return PcSpecs.tablesForTag(tag) > 1 ? tag + " under " + parentTag : tag;
    }

    private void element(RecordingXml xml, String path, Element element, Element parent, RowId parentId,
            int position) {
        ElementSpec spec = PcSpecs.find(RecordingXml.tag(element), RecordingXml.tag(parent));
        if (RecordingXml.tag(element).equals("REPOSITORY")) {
            repository = element.getAttribute("NAME");
        }
        if (spec == null) {
            return; // not declared: the element and everything in it stay unread and are reported
        }
        xml.markRead(element);
        String[] names = new String[spec.nameAttributes.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = xml.attr(element, spec.nameAttributes.get(i));
            if (!xml.hasAttr(element, spec.nameAttributes.get(i))) {
                kb.error("missing_name", path, RecordingXml.tag(element), "", "the " + RecordingXml.tag(element)
                        + " element has no " + spec.nameAttributes.get(i) + " attribute; its identifier uses an empty name");
            }
        }
        RowId id;
        Kind kind = Kinds.get(spec.kind);
        if (parentId == null || kind.isRoot()) {
            id = Kinds.root(kb.estate, spec.kind, names);
        } else {
            id = parentId.child(spec.kind, names);
        }
        Table table = kb.table(spec.table.name);
        Table.Row row = table.row().set("row_id", id.toString()).set("parent_id",
                parentId == null || kind.isRoot() ? "" : parentId.toString()).set("position", position);
        for (AttrCol col : spec.attributes) {
            row.set(col.column, xml.attr(element, col.attribute));
        }
        if (!spec.pairName.isEmpty()) {
            String pairValue = xml.attr(element, spec.pairValue);
            boolean withheld = Credentials.isCredentialName(xml.attr(element, spec.pairName)) || Credentials.looksLikeCipher(pairValue);
            if (withheld) {
                row.set(spec.pairValue.toLowerCase(java.util.Locale.ROOT), "");
            }
            row.set("withheld", withheld);
        }
        String[] values = row.values();
        String[] keyed = java.util.Arrays.copyOf(values, values.length + 1);
        keyed[values.length] = repository; // the same values in two repositories are two objects
        java.util.List<String[]> earlier = rowsById.computeIfAbsent(spec.table.name, k -> new LinkedHashMap<>())
                .computeIfAbsent(id.toString(), k -> new java.util.ArrayList<>());
        boolean repeat = false;
        for (String[] e : earlier) {
            repeat |= java.util.Arrays.equals(e, keyed);
        }
        String key = coverageKey(spec.tag, RecordingXml.tag(parent));
        if (repeat) {
            merged.merge(key, 1, Integer::sum); // the same object exported again, identical in every column
        } else {
            row.add();
            earlier.add(keyed);
            written.merge(key, 1, Integer::sum);
        }
        Map<String, Integer> positions = new LinkedHashMap<>();
        for (Element child : xml.childElements(element)) {
            element(xml, path, child, element, id, positions.merge(RecordingXml.tag(child), 1, Integer::sum));
        }
    }
}
