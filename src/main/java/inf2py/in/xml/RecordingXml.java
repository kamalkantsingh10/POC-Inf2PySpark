package inf2py.in.xml;

import inf2py.core.Credentials;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

/**
 * The one recording wrapper (AD-6). Adapters read XML only through it. Every element, attribute and text node
 * an adapter reads is marked; afterwards {@link #unread()} reports, by observation, every node present and not
 * read. Nothing is fetched from the network: an external DTD (such as {@code powrmart.dtd}) is never loaded.
 *
 * <p>Attribute values are returned as the XML parser gives them. XML normalises a literal line break or tab
 * inside an attribute value to a space; {@link #normalisedAttributes()} lists every attribute where that
 * happened, found by scanning the raw text, so no character is lost silently (AD-7).
 */
public final class RecordingXml {

    private final Document document;
    private final Set<Node> read = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<String> normalised;
    private final List<String[]> problems;

    private RecordingXml(Document document, List<String> normalised, List<String[]> problems) {
        this.document = document;
        this.normalised = normalised;
        this.problems = problems;
    }

    /** Non-fatal parser errors and warnings, such as an undeclared entity: {location, message}. Each becomes an errors.csv row. */
    public List<String[]> problems() {
        return problems;
    }

    /** Parses one file's bytes. The encoding comes from the XML declaration, as the parser decides. */
    public static RecordingXml parse(byte[] bytes) throws XmlException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setValidating(false);
            factory.setIgnoringComments(false);
            factory.setCoalescing(false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false); // an undeclared entity stays visible as a node (review finding 5)
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setEntityResolver((publicId, systemId) -> new InputSource(new StringReader("")));
            List<String[]> problems = new ArrayList<>();
            builder.setErrorHandler(new org.xml.sax.ErrorHandler() {
                @Override
                public void warning(SAXParseException e) {
                    problems.add(new String[] {"line " + e.getLineNumber() + ", column " + e.getColumnNumber(), e.getMessage()});
                }

                @Override
                public void error(SAXParseException e) {
                    problems.add(new String[] {"line " + e.getLineNumber() + ", column " + e.getColumnNumber(), e.getMessage()});
                }

                @Override
                public void fatalError(SAXParseException e) throws SAXParseException {
                    throw e;
                }
            });
            Document document = builder.parse(new ByteArrayInputStream(bytes));
            findUndeclaredEntities(document.getDocumentElement(), problems);
            String encoding = document.getInputEncoding() == null ? "UTF-8" : document.getInputEncoding();
            scanEntities(bytes, encoding, problems);
            return new RecordingXml(document, scanNormalised(bytes, encoding), problems);
        } catch (SAXParseException e) {
            throw new XmlException(e.getMessage(), "line " + e.getLineNumber() + ", column " + e.getColumnNumber());
        } catch (SAXException e) {
            throw new XmlException(e.getMessage(), "");
        } catch (ParserConfigurationException | IOException e) {
            throw new XmlException(e.toString(), "");
        }
    }

    /**
     * An entity reference with no content is an entity the file uses but does not declare (the external DTD is
     * never loaded). XML would leave it out of the value; it is reported instead.
     */
    private static void findUndeclaredEntities(Node node, List<String[]> problems) {
        if (node.getNodeType() == Node.ENTITY_REFERENCE_NODE && !node.hasChildNodes()) {
            Node owner = node.getParentNode();
            String where = owner == null ? "" : owner.getNodeType() == Node.ATTRIBUTE_NODE
                    ? ((Attr) owner).getOwnerElement().getTagName() + "@" + owner.getNodeName() : owner.getNodeName();
            problems.add(new String[] {where, "the entity &" + node.getNodeName() + "; is not declared, so XML leaves it out of the value"});
        }
        if (node.getNodeType() == Node.ELEMENT_NODE) {
            NamedNodeMap attrs = node.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                findUndeclaredEntities(attrs.item(i), problems);
            }
        }
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            findUndeclaredEntities(children.item(i), problems);
        }
    }

    /** The root element, marked as read. */
    public Element root() {
        Element root = document.getDocumentElement();
        read.add(root);
        return root;
    }

    /** The element's child elements, in document order, each with its tag. Nothing is marked. */
    public List<Element> childElements(Element parent) {
        List<Element> out = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getNodeType() == Node.ELEMENT_NODE) {
                out.add((Element) nodes.item(i));
            }
        }
        return out;
    }

    public static String tag(Element element) {
        return element.getTagName();
    }

    /** Marks an element as read (its attributes and children are marked separately). */
    public void markRead(Element element) {
        read.add(element);
    }

    public boolean hasAttr(Element element, String name) {
        return element.hasAttribute(name);
    }

    /** An attribute's value exactly as the parser gives it, or empty when absent; marked as read. */
    public String attr(Element element, String name) {
        Attr attr = element.getAttributeNode(name);
        if (attr == null) {
            return "";
        }
        read.add(attr);
        return attr.getValue();
    }

    /** The element's own text (its text and CDATA children joined), marked as read. */
    public String text(Element element) {
        StringBuilder out = new StringBuilder();
        NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node.getNodeType() == Node.TEXT_NODE || node.getNodeType() == Node.CDATA_SECTION_NODE) {
                read.add(node);
                out.append(node.getNodeValue());
            } else if (node.getNodeType() == Node.ENTITY_REFERENCE_NODE) {
                read.add(node);
                out.append(node.getTextContent()); // a declared entity's text; an undeclared one is reported at parse time
            }
        }
        return out.toString();
    }

    /** True when the element's text comes from at least one CDATA section (ODI writes a missing value as plain null). */
    public boolean hasCData(Element element) {
        NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getNodeType() == Node.CDATA_SECTION_NODE) {
                return true;
            }
        }
        return false;
    }

    /** Marks an attribute as read without returning it (for attributes whose value goes nowhere, by decision). */
    public void markAttr(Element element, String name) {
        Attr attr = element.getAttributeNode(name);
        if (attr != null) {
            read.add(attr);
        }
    }

    /** How many elements of each tag the file holds, counted by observation, for coverage.csv. */
    public Map<String, Integer> elementCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        count(document.getDocumentElement(), counts);
        return counts;
    }

    /** How many elements of each tag under each parent tag the file holds: keys are {tag, parent tag}. */
    public Map<String[], Integer> elementCountsByParent() {
        Map<String, Integer> flat = new java.util.TreeMap<>();
        countByParent(document.getDocumentElement(), "", flat);
        Map<String[], Integer> out = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : flat.entrySet()) {
            out.put(e.getKey().split("\u0000", -1), e.getValue());
        }
        return out;
    }

    private static void countByParent(Element element, String parentTag, Map<String, Integer> counts) {
        counts.merge(element.getTagName() + "\u0000" + parentTag, 1, Integer::sum);
        NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getNodeType() == Node.ELEMENT_NODE) {
                countByParent((Element) nodes.item(i), element.getTagName(), counts);
            }
        }
    }

    private static void count(Element element, Map<String, Integer> counts) {
        counts.merge(element.getTagName(), 1, Integer::sum);
        NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getNodeType() == Node.ELEMENT_NODE) {
                count((Element) nodes.item(i), counts);
            }
        }
    }

    /** Every node present and not read, grouped by path and node type, in document order of first sight. */
    public List<Unread> unread() {
        Map<String, Object[]> groups = new LinkedHashMap<>();
        NodeList top = document.getChildNodes();
        for (int i = 0; i < top.getLength(); i++) {
            Node node = top.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                walk((Element) node, "", groups, false);
            } else if (node.getNodeType() == Node.COMMENT_NODE) {
                note(groups, "#comment", "comment", node.getNodeValue());
            } else if (node.getNodeType() == Node.PROCESSING_INSTRUCTION_NODE) {
                note(groups, "#pi", "processing_instruction", node.getNodeValue());
            }
        }
        List<Unread> out = new ArrayList<>();
        for (Map.Entry<String, Object[]> e : groups.entrySet()) {
            Object[] g = e.getValue();
            out.add(new Unread((String) g[0], (String) g[1], (Integer) g[2], (String) g[3]));
        }
        return out;
    }

    /**
     * An element is sensitive when its tag, or the value of its NAME or name attribute, looks like a credential,
     * or when it sits inside a sensitive element. No value of a sensitive element is ever shown (AD-7).
     */
    private static boolean sensitive(Element element, boolean inherited) {
        return inherited || Credentials.isCredentialName(element.getTagName())
                || Credentials.isCredentialName(element.getAttribute("NAME"))
                || Credentials.isCredentialName(element.getAttribute("name"));
    }

    private static String shown(String name, String value, boolean sensitive) {
        return sensitive || Credentials.isCredentialName(name) || Credentials.looksLikeCipher(value) ? "(withheld)" : value;
    }

    private void walk(Element element, String parentPath, Map<String, Object[]> groups, boolean inherited) {
        String path = parentPath.isEmpty() ? element.getTagName() : parentPath + "/" + element.getTagName();
        boolean sensitive = sensitive(element, inherited);
        if (!read.contains(element)) {
            note(groups, path, "element", "");
        }
        NamedNodeMap attrs = element.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr attr = (Attr) attrs.item(i);
            if (!read.contains(attr)) {
                note(groups, path + "@" + attr.getName(), "attribute", shown(attr.getName(), attr.getValue(), sensitive));
            }
        }
        NodeList nodes = element.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            switch (node.getNodeType()) {
                case Node.ELEMENT_NODE:
                    walk((Element) node, path, groups, sensitive);
                    break;
                case Node.TEXT_NODE:
                case Node.CDATA_SECTION_NODE:
                    if (!read.contains(node) && !node.getNodeValue().trim().isEmpty()) {
                        note(groups, path + "#text", "text", shown("", node.getNodeValue(), sensitive));
                    }
                    break;
                case Node.COMMENT_NODE:
                    note(groups, path + "#comment", "comment", node.getNodeValue());
                    break;
                case Node.PROCESSING_INSTRUCTION_NODE:
                    note(groups, path + "#pi", "processing_instruction", node.getNodeValue());
                    break;
                default:
                    break;
            }
        }
    }

    private static void note(Map<String, Object[]> groups, String path, String type, String value) {
        String key = type + "\u0000" + path;
        Object[] g = groups.get(key);
        if (g == null) {
            String example = value.length() > 200 ? value.substring(0, 200) : value;
            groups.put(key, new Object[] {path, type, 1, example});
        } else {
            g[2] = (Integer) g[2] + 1;
        }
    }

    private static final Pattern ENTITY = Pattern.compile("&([A-Za-z_:][A-Za-z0-9_.:\\-]*);");
    private static final Pattern DECLARED = Pattern.compile("<!ENTITY\\s+(%\\s+)?([A-Za-z_:][A-Za-z0-9_.:\\-]*)");

    /**
     * Named entities in the raw text, outside comments and CDATA, that are neither one of XML's five nor declared
     * in the file: the parser leaves them out of attribute values without a word (review finding 5).
     */
    private static void scanEntities(byte[] bytes, String encoding, List<String[]> problems) {
        String text = new String(bytes, charset(encoding)).replaceAll("(?s)<!--.*?-->", "").replaceAll("(?s)<!\\[CDATA\\[.*?]]>", "");
        java.util.Set<String> declared = new java.util.HashSet<>(List.of("amp", "lt", "gt", "quot", "apos"));
        Matcher d = DECLARED.matcher(text);
        while (d.find()) {
            declared.add(d.group(2));
        }
        java.util.Set<String> reported = new java.util.HashSet<>();
        Matcher m = ENTITY.matcher(text);
        while (m.find()) {
            if (!declared.contains(m.group(1)) && reported.add(m.group(1))) {
                problems.add(new String[] {"&" + m.group(1) + ";", "the entity &" + m.group(1)
                        + "; is not declared in the file (its DTD is never loaded), so XML leaves it out of the value"});
            }
        }
    }

    private static java.nio.charset.Charset charset(String encoding) {
        try {
            return java.nio.charset.Charset.forName(encoding);
        } catch (IllegalArgumentException e) {
            return java.nio.charset.StandardCharsets.UTF_8;
        }
    }

    /** Attributes whose raw value held a line break or tab, which XML turns into a space: "line N: NAME". */
    public List<String> normalisedAttributes() {
        return normalised;
    }

    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w:.\\-]+)\\s*=\\s*(\"[^\"]*\"|'[^']*')");

    private static List<String> scanNormalised(byte[] bytes, String encoding) {
        java.nio.charset.Charset charset;
        try {
            charset = java.nio.charset.Charset.forName(encoding);
        } catch (IllegalArgumentException e) {
            charset = java.nio.charset.StandardCharsets.UTF_8;
        }
        String text = new String(bytes, charset);
        List<String> found = new ArrayList<>();
        int i = 0;
        while (true) {
            int open = text.indexOf('<', i);
            if (open < 0) {
                break;
            }
            if (text.startsWith("<!--", open)) {
                i = skip(text, open, "-->");
                continue;
            }
            if (text.startsWith("<![CDATA[", open)) {
                i = skip(text, open, "]]>");
                continue;
            }
            if (text.startsWith("<?", open) || text.startsWith("<!", open)) {
                i = skip(text, open, ">");
                continue;
            }
            int close = tagEnd(text, open);
            Matcher m = ATTRIBUTE.matcher(text.substring(open, close));
            while (m.find()) {
                String raw = m.group(2);
                if (raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0 || raw.indexOf('\t') >= 0) {
                    int line = 1;
                    for (int k = 0; k < open + m.start(); k++) {
                        if (text.charAt(k) == '\n') {
                            line++;
                        }
                    }
                    found.add("line " + line + ": " + m.group(1));
                }
            }
            i = close;
        }
        return found;
    }

    private static int skip(String text, int from, String end) {
        int at = text.indexOf(end, from);
        return at < 0 ? text.length() : at + end.length();
    }

    /** The end of a tag, skipping '>' inside quoted attribute values. */
    private static int tagEnd(String text, int open) {
        char quote = 0;
        for (int k = open + 1; k < text.length(); k++) {
            char c = text.charAt(k);
            if (quote != 0) {
                if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                return k + 1;
            }
        }
        return text.length();
    }
}
