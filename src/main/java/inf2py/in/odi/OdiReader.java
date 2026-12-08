package inf2py.in.odi;

import inf2py.core.Credentials;
import inf2py.core.Kb;
import inf2py.in.xml.RecordingXml;
import inf2py.in.xml.Unread;
import inf2py.in.xml.XmlException;
import inf2py.odi.OdiModel;
import inf2py.odi.OdiRecord;
import inf2py.odi.OdiSchema;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.w3c.dom.Element;

/**
 * Reads ODI 12c Smart Export files ({@code SunopsisExport}) through the recording wrapper (AD-6). ODI has no
 * public schema, so every object class and field not declared is reported in unparsed.csv with its count: that
 * list is the proof of coverage (Story 2.1).
 */
public final class OdiReader {

    private final Kb kb;
    private final OdiModel model;
    /** Per object class: how many objects the files hold. */
    public final Map<String, Integer> found = new LinkedHashMap<>();
    private int filesRead;

    public OdiReader(Kb kb, OdiModel model) {
        this.kb = kb;
        this.model = model;
    }

    public int filesRead() {
        return filesRead;
    }

    public void read(String path, byte[] bytes) {
        RecordingXml xml;
        try {
            xml = RecordingXml.parse(bytes);
        } catch (XmlException e) {
            kb.error("bad_xml", path, e.location, "", e.getMessage());
            return;
        }
        Element root = xml.root();
        if (!RecordingXml.tag(root).equals("SunopsisExport")) {
            kb.error("not_odi", path, RecordingXml.tag(root), "", "the root element is " + RecordingXml.tag(root)
                    + ", not SunopsisExport; the file was not read");
            return;
        }
        filesRead++;
        for (String[] problem : xml.problems()) {
            kb.error("xml_problem", path, problem[0], "", problem[1]);
        }
        Map<String, Object[]> unread = new LinkedHashMap<>();
        int position = 0;
        for (Element child : xml.childElements(root)) {
            String tag = RecordingXml.tag(child);
            if (tag.equals("Admin")) {
                xml.markRead(child);
                kb.manifest("source_version", path, xml.attr(child, "RepositoryVersion"));
                kb.manifest("odi_version", path, xml.attr(child, "OdiVersion"));
                kb.manifest("export_option", path, "IsLegacyIdCompatible=" + xml.attr(child, "IsLegacyIdCompatible")
                        + ";IsExportWithParents=" + xml.attr(child, "IsExportWithParents"));
            } else if (tag.equals("Encryption")) {
                xml.markRead(child);
                kb.manifest("cipher_text", path, xml.attr(child, "containsCipherText"));
                kb.manifest("encryption", path, xml.attr(child, "algorithm") + " " + xml.attr(child, "keyLength"));
                for (String keyMaterial : List.of("exportKeyHash", "keyVect", "exportKeySalt")) {
                    xml.markAttr(child, keyMaterial); // key material: read, never written (D51)
                }
            } else if (tag.equals("SmartExportList")) {
                xml.markRead(child);
                xml.markAttr(child, "materializeShortcut");
                kb.manifest("export_option", path, "materializeShortcut=" + child.getAttribute("materializeShortcut"));
                for (Element include : xml.childElements(child)) {
                    if (RecordingXml.tag(include).equals("Include")) {
                        xml.markRead(include);
                        kb.manifest("smart_export_include", path, xml.text(include));
                    }
                }
            } else if (tag.equals("Object")) {
                position++;
                object(xml, path, child, position, unread);
            }
        }
        for (Object[] u : unread.values()) {
            kb.unparsed().row().set("file", path).set("path", (String) u[0]).set("node_type", (String) u[1])
                    .set("count", (Integer) u[2]).set("example", (String) u[3]).add();
        }
        for (Unread u : xml.unread()) {
            kb.unparsed().row().set("file", path).set("path", u.path).set("node_type", u.nodeType).set("count", u.count)
                    .set("example", u.example).add();
        }
    }

    private void object(RecordingXml xml, String path, Element object, int position, Map<String, Object[]> unread) {
        String fullClass = object.getAttribute("class");
        String cls = fullClass.substring(fullClass.lastIndexOf('.') + 1);
        found.merge(cls, 1, Integer::sum);
        List<String> declared = OdiSchema.declaredFields(cls);
        if (declared == null) {
            note(unread, cls, "class", "");
            markAll(xml, object); // counted once as a class, not field by field
            return;
        }
        xml.markRead(object);
        xml.markAttr(object, "class");
        Map<String, String> values = new LinkedHashMap<>();
        for (Element field : xml.childElements(object)) {
            if (!RecordingXml.tag(field).equals("Field")) {
                continue; // left unread: reported by the wrapper with its element path
            }
            String name = field.getAttribute("name");
            boolean cdata = xml.hasCData(field);
            if (declared.contains(name)) {
                xml.markRead(field);
                xml.attr(field, "name");
                String type = xml.attr(field, "type");
                String text = xml.text(field);
                values.put(name, isNull(text, cdata, type) ? "" : text);
            } else {
                String text = field.getTextContent();
                boolean secret = Credentials.isCredentialName(name) || Credentials.looksLikeCipher(text);
                note(unread, cls + "." + name, "field", secret ? "(withheld)" : isNull(text, cdata, field.getAttribute("type")) ? "" : text);
                markAll(xml, field);
            }
        }
        model.add(new OdiRecord(cls, path, position, values));
    }

    /**
     * ODI writes "no value" as null: plain for any type, and in a CDATA section for numbers, dates and other
     * non-text types. Only a java.lang.String field can hold the word null as its value, and only in CDATA (D49).
     */
    static boolean isNull(String text, boolean cdata, String type) {
        return text.equals("null") && (!cdata || !type.equals("java.lang.String"));
    }

    private static void markAll(RecordingXml xml, Element element) {
        xml.markRead(element);
        for (String attribute : List.of("class", "name", "type")) {
            xml.markAttr(element, attribute);
        }
        xml.text(element);
        for (Element child : xml.childElements(element)) {
            markAll(xml, child);
        }
    }

    private static void note(Map<String, Object[]> unread, String path, String type, String value) {
        Object[] g = unread.get(type + "\u0000" + path);
        if (g == null) {
            unread.put(type + "\u0000" + path, new Object[] {path, type, 1, value.length() > 200 ? value.substring(0, 200) : value});
        } else {
            g[2] = (Integer) g[2] + 1;
            if (((String) g[3]).isEmpty() && !value.isEmpty()) {
                g[3] = value.length() > 200 ? value.substring(0, 200) : value;
            }
        }
    }
}
