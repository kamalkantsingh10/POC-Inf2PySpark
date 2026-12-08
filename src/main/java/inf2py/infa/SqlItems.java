package inf2py.infa;

import inf2py.core.ColumnDef;
import inf2py.core.Index;
import inf2py.core.Kb;
import inf2py.core.Table;
import inf2py.core.TableDef;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The select list of every SQL override (decision D118). PowerCenter binds the items of a source qualifier's
 * {@code Sql Query}, and of a SQL transformation's query, to the transformation's output ports by position, not by name, so the connectors alone do not say what fills
 * a port. For each override, in the mapping ({@code transformation_attributes}) or set on a session
 * ({@code attributes} of a session instance, which wins at run time), this writes one row per item: its text exactly,
 * the port at its position, and whether it is a plain column of that port's name. Anything else (an expression, a
 * constant, another column, a count that differs from the ports, SQL whose select list cannot be split) is an
 * errors.csv row of kind {@code sql_override}, quoting the item. Nothing is interpreted: the items are recorded, and
 * the handout must say what each flagged one does (gate 2).
 */
final class SqlItems {

    static final TableDef SQL_SELECT_ITEMS = new TableDef("sql_select_items", TableDef.INFA,
            "The items of the select list of each SQL override, in order, with the source qualifier port each one fills.",
            "One item of the select list of one SQL override.", List.of("sql_item"), List.of(
                    ColumnDef.key("row_id", "The override's attribute identifier, then the item's position."),
                    ColumnDef.of("parent_id", "The Sql Query attribute: of the source qualifier, or of a session instance.").references("objects", "row_id"),
                    ColumnDef.of("position", "The item's place in the select list, from 1."),
                    ColumnDef.of("item_text", "The item exactly as written between the commas of the select list, trimmed."),
                    ColumnDef.of("port_id", "The source qualifier port at the same position: the port this item fills; empty when there is none.")
                            .references("objects", "row_id"),
                    ColumnDef.of("port_name", "That port's name."),
                    ColumnDef.of("plain", "true when the item is a column, qualified or not, aliased or not, whose name is the port's name; otherwise false."),
                    ColumnDef.of("note", "Why the item is not plain: expression, constant, another column, or no port at this position.")));

    static final TableDef SQL_TABLES = new TableDef("sql_tables", TableDef.INFA,
            "The tables each SQL override reads, from its FROM and JOIN lists, as written (decision D124).",
            "One table of the FROM or JOIN list of one SQL override.", List.of("sql_table"), List.of(
                    ColumnDef.key("row_id", "The override's attribute identifier, then the table's place in the FROM list."),
                    ColumnDef.of("parent_id", "The SQL attribute: a Sql Query or Lookup Sql Override.").references("objects", "row_id"),
                    ColumnDef.of("position", "The table's place in the FROM and JOIN lists, from 1."),
                    ColumnDef.of("table_name", "The table as written, with its schema when one is given (CRM.CUSTOMERS)."),
                    ColumnDef.of("bare_name", "The table without its schema (CUSTOMERS)."),
                    ColumnDef.of("alias", "The alias the query gives it, when one is given.")));

    private static final Pattern COLUMN = Pattern.compile("(?:[A-Za-z_][\\w$#]*\\.)*\"?([A-Za-z_][\\w$#]*)\"?");
    private static final Pattern ALIAS = Pattern.compile("(?is)(.*?)\\s+(?:AS\\s+)?\"?([A-Za-z_][\\w$#]*)\"?");

    private SqlItems() {
    }

    static void build(Kb kb) {
        Table out = kb.add(SQL_SELECT_ITEMS);
        Table tables = kb.add(SQL_TABLES);
        Table ports = kb.table("ports");
        Index portsByParent = new Index(ports, "parent_id");
        Table attrs = kb.table("transformation_attributes");
        for (String[] a : attrs.rows()) {
            String name = attrs.get(a, "name").toLowerCase(Locale.ROOT);
            String value = attrs.get(a, "value");
            if (value.trim().isEmpty()) {
                continue;
            }
            if (isQuery(name)) {
                record(kb, out, ports, portsByParent, attrs.get(a, "row_id"), attrs.get(a, "parent_id"), value);
                tables(kb, tables, attrs.get(a, "row_id"), value);
            } else if (name.equals("lookup sql override")) {
                recordLookup(kb, out, ports, portsByParent, attrs.get(a, "row_id"), attrs.get(a, "parent_id"), value);
                tables(kb, tables, attrs.get(a, "row_id"), value);
            } else if (isPrePost(name)) {
                prePost(kb, attrs.get(a, "row_id"), attrs.get(a, "name"), value);
            }
        }
        // Overrides set on a session instance: the source qualifier is the session's mapping's transformation of that name.
        Table sessionAttrs = kb.table("attributes");
        Index instances = new Index(kb.table("session_instances"), "row_id");
        Index sessions = new Index(kb.table("sessions"), "row_id");
        for (String[] a : sessionAttrs.rows()) {
            String owner = sessionAttrs.get(a, "parent_id");
            if (isPrePost(sessionAttrs.get(a, "name").toLowerCase(Locale.ROOT)) && !sessionAttrs.get(a, "value").trim().isEmpty()) {
                prePost(kb, sessionAttrs.get(a, "row_id"), sessionAttrs.get(a, "name"), sessionAttrs.get(a, "value"));
                continue;
            }
            String[] inst = instances.first(owner);
            if (inst == null || !isQuery(sessionAttrs.get(a, "name")) || sessionAttrs.get(a, "value").trim().isEmpty()) {
                continue;
            }
            String[] session = sessions.first(instances.value(inst, "parent_id"));
            String mapping = session == null ? "" : sessions.value(session, "mapping_id");
            String sq = mapping.isEmpty() ? "" : mapping.replace("::mapping::", "::transformation::") + "."
                    + instances.value(inst, "transformationname");
            record(kb, out, ports, portsByParent, sessionAttrs.get(a, "row_id"), sq, sessionAttrs.get(a, "value"));
            tables(kb, tables, sessionAttrs.get(a, "row_id"), sessionAttrs.get(a, "value"));
        }
    }

    private static boolean isPrePost(String name) {
        return name.endsWith("pre sql") || name.endsWith("post sql");
    }

    /** Pre- and post-session SQL runs before or after the load (D124): the as-is must describe it (gate 5). */
    private static void prePost(Kb kb, String attrId, String name, String value) {
        kb.error("sql_pre_post", "", "attributes", attrId, name + " runs around the load: `" + value.trim().replace('\n', ' ')
                + "`; the as-is must describe it");
    }

    /**
     * A Lookup Sql Override (D124): PowerCenter matches its select items to the lookup's ports by name (the item's
     * alias, or its column name), not by position. Each item is recorded against the port of that name.
     */
    private static void recordLookup(Kb kb, Table out, Table ports, Index portsByParent, String attrId, String lkpId, String sql) {
        List<String[]> lkpPorts = new ArrayList<>();
        for (String[] p : portsByParent.get(lkpId)) {
            String type = ports.get(p, "porttype").toUpperCase(Locale.ROOT);
            if (type.contains("OUTPUT") || type.contains("LOOKUP")) {
                lkpPorts.add(p);
            }
        }
        List<String> items = selectList(sql);
        if (items == null) {
            kb.error("sql_override", "", "sql_select_items", attrId, "the select list of this lookup SQL override cannot be split"
                    + " (it does not start with SELECT ... FROM, or selects *): which item fills which lookup port is not known;"
                    + " the handout must say what each port returns");
            return;
        }
        java.util.Set<String> supplied = new java.util.HashSet<>();
        for (int i = 0; i < items.size(); i++) {
            String item = items.get(i);
            String name = outputName(item);
            String[] port = null;
            for (String[] p : lkpPorts) {
                if (ports.get(p, "name").equalsIgnoreCase(name)) {
                    port = p;
                }
            }
            String portName = port == null ? "" : ports.get(port, "name");
            String note = port == null ? "no lookup port named " + name : plainNote(item, portName);
            if (port != null) {
                supplied.add(portName.toUpperCase(Locale.ROOT));
            }
            String id = attrId.replace("::transformation_attribute::", "::sql_item::") + "." + (i + 1);
            out.row().set("row_id", id).set("parent_id", attrId).set("position", i + 1).set("item_text", item)
                    .set("port_id", port == null ? "" : ports.get(port, "row_id")).set("port_name", portName)
                    .set("plain", note.isEmpty() ? "true" : "false").set("note", note).add();
            if (!note.isEmpty()) {
                kb.error("sql_override", "", "sql_select_items", id, "item " + (i + 1) + " of the lookup SQL override, `" + item
                        + "`, " + (port == null ? "matches no port of the lookup by name" : "returns port " + portName + ": " + note)
                        + "; the handout must quote it and say what it does");
            }
        }
        for (String[] p : lkpPorts) {
            if (!supplied.contains(ports.get(p, "name").toUpperCase(Locale.ROOT))) {
                kb.error("sql_override", "", "sql_select_items", ports.get(p, "row_id"), "lookup port " + ports.get(p, "name")
                        + " has no item of that name in the lookup SQL override; the handout must say what it returns");
            }
        }
    }

    /** The name an item gives its column: its alias, or the column's own name; empty for an expression without one. */
    static String outputName(String item) {
        String expr = item.trim();
        Matcher column = COLUMN.matcher(expr);
        if (column.matches()) {
            return column.group(1);
        }
        Matcher alias = ALIAS.matcher(expr);
        return alias.matches() ? alias.group(2) : "";
    }

    /** The FROM and JOIN tables of an override (D124); a list that cannot be read is reported, never guessed. */
    private static void tables(Kb kb, Table out, String attrId, String sql) {
        List<String[]> found = fromTables(sql);
        if (found == null) {
            kb.error("sql_override", "", "sql_tables", attrId, "the tables this SQL override reads cannot be listed (a subquery"
                    + " or an unusual FROM clause): the handout must name every table it reads");
            return;
        }
        for (int i = 0; i < found.size(); i++) {
            String[] t = found.get(i);
            String id = attrId.replace("::transformation_attribute::", "::sql_table::").replace("::attribute::", "::sql_table::")
                    + "." + (i + 1);
            out.row().set("row_id", id).set("parent_id", attrId).set("position", i + 1).set("table_name", t[0])
                    .set("bare_name", t[0].substring(t[0].lastIndexOf('.') + 1)).set("alias", t[1]).add();
        }
    }

    private static final Pattern TABLE_REF = Pattern.compile("(?is)\\s*([A-Za-z_][\\w$#]*(?:\\.[A-Za-z_][\\w$#]*)?)"
            + "(?:\\s+(?:AS\\s+)?([A-Za-z_][\\w$#]*))?\\s*(?:\\bON\\b.*)?");
    private static final List<String> NOT_ALIASES = List.of("WHERE", "GROUP", "ORDER", "HAVING", "UNION", "CONNECT", "START",
            "INNER", "LEFT", "RIGHT", "FULL", "CROSS", "JOIN", "ON", "MINUS", "INTERSECT");

    /** {table, alias} of the top-level FROM list and its JOINs; null when it cannot be read (a subquery). */
    static List<String[]> fromTables(String sql) {
        String s = sql.trim();
        int from = -1;
        int depth = 0;
        for (int i = 0; i < s.length() && from < 0; i++) {
            char c = s.charAt(i);
            depth += c == '(' ? 1 : c == ')' ? -1 : 0;
            if (depth == 0 && isWordAt(s, i, "FROM")) {
                from = i + 4;
            }
        }
        if (from < 0) {
            return null;
        }
        int end = s.length();
        depth = 0;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            depth += c == '(' ? 1 : c == ')' ? -1 : 0;
            if (depth == 0 && (isWordAt(s, i, "WHERE") || isWordAt(s, i, "GROUP") || isWordAt(s, i, "ORDER") || isWordAt(s, i, "HAVING")
                    || isWordAt(s, i, "UNION") || isWordAt(s, i, "CONNECT") || isWordAt(s, i, "MINUS") || isWordAt(s, i, "INTERSECT")
                    || s.startsWith("--", i))) {
                end = i;
                break;
            }
        }
        String list = s.substring(from, end);
        if (list.contains("(")) {
            return null;
        }
        List<String[]> out = new ArrayList<>();
        for (String part : list.split("(?i),|\\b(?:INNER\\s+|LEFT\\s+(?:OUTER\\s+)?|RIGHT\\s+(?:OUTER\\s+)?|FULL\\s+(?:OUTER\\s+)?|CROSS\\s+)?JOIN\\b")) {
            String p = part.trim();
            if (p.isEmpty()) {
                continue;
            }
            p = p.replaceAll("(?is)\\s+ON\\s+.*$", "");
            Matcher m = TABLE_REF.matcher(p);
            if (!m.matches()) {
                return null;
            }
            String alias = m.group(2) == null || NOT_ALIASES.contains(m.group(2).toUpperCase(Locale.ROOT)) ? "" : m.group(2);
            out.add(new String[] {m.group(1), alias});
        }
        return out.isEmpty() ? null : out;
    }

    private static boolean isQuery(String name) {
        return name.toLowerCase(Locale.ROOT).equals("sql query");
    }

    private static void record(Kb kb, Table out, Table ports, Index portsByParent, String attrId, String sqId, String sql) {
        // Only output ports receive the select list: a SQL transformation's input ports are its query's parameters.
        List<String[]> sqPorts = new ArrayList<>();
        for (String[] p : portsByParent.get(sqId)) {
            if (ports.get(p, "porttype").toUpperCase(Locale.ROOT).contains("OUTPUT")) {
                sqPorts.add(p);
            }
        }
        sqPorts.sort(Comparator.comparingInt(p -> number(ports.get(p, "position"))));
        List<String> items = selectList(sql);
        if (items == null) {
            kb.error("sql_override", "", "sql_select_items", attrId, "the select list of this SQL override cannot be split"
                    + " (it does not start with SELECT ... FROM, or selects *): which item fills which port of the source"
                    + " qualifier is not known; the handout must say what each port receives");
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            String item = items.get(i);
            String[] port = i < sqPorts.size() ? sqPorts.get(i) : null;
            String portName = port == null ? "" : ports.get(port, "name");
            String note = port == null ? "no port at this position" : plainNote(item, portName);
            String id = attrId.replace("::transformation_attribute::", "::sql_item::").replace("::attribute::", "::sql_item::")
                    + "." + (i + 1);
            out.row().set("row_id", id).set("parent_id", attrId).set("position", i + 1).set("item_text", item)
                    .set("port_id", port == null ? "" : ports.get(port, "row_id")).set("port_name", portName)
                    .set("plain", note.isEmpty() ? "true" : "false").set("note", note).add();
            if (!note.isEmpty()) {
                kb.error("sql_override", "", "sql_select_items", id, "item " + (i + 1) + " of the SQL override, `" + item
                        + "`, fills port " + (portName.isEmpty() ? "(none)" : portName) + " of the source qualifier: " + note
                        + "; the handout must quote it and say what it does");
            }
        }
        for (int i = items.size(); i < sqPorts.size(); i++) {
            kb.error("sql_override", "", "sql_select_items", ports.get(sqPorts.get(i), "row_id"), "port "
                    + ports.get(sqPorts.get(i), "name") + " of the source qualifier has no item in the select list of its SQL"
                    + " override (" + items.size() + " items, " + sqPorts.size() + " ports)");
        }
    }

    /** Empty when the item is a column of the port's name; otherwise why not. */
    static String plainNote(String item, String portName) {
        String expr = item.trim();
        Matcher alias = ALIAS.matcher(expr);
        if (!COLUMN.matcher(expr).matches() && alias.matches() && COLUMN.matcher(alias.group(1).trim()).matches()) {
            expr = alias.group(1).trim();
        }
        Matcher column = COLUMN.matcher(expr);
        if (column.matches()) {
            return column.group(1).equalsIgnoreCase(portName) ? "" : "another column (" + column.group(1) + ")";
        }
        if (expr.startsWith("'") || expr.matches("-?\\d+(\\.\\d+)?") || expr.equalsIgnoreCase("NULL")) {
            return "a constant";
        }
        return "an expression";
    }

    /** The items of the top-level select list, or null when it cannot be split. */
    static List<String> selectList(String sql) {
        String s = sql.trim();
        Matcher head = Pattern.compile("(?is)^SELECT\\s+(?:DISTINCT\\s+|ALL\\s+)?").matcher(s);
        if (!head.find()) {
            return null;
        }
        List<String> items = new ArrayList<>();
        int depth = 0;
        boolean quote = false;
        boolean dquote = false;
        int start = head.end();
        for (int i = head.end(); i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote) {
                quote = c != '\'';
                continue;
            }
            if (dquote) {
                dquote = c != '"';
                continue;
            }
            if (c == '\'') {
                quote = true;
            } else if (c == '"') {
                dquote = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (depth == 0 && c == ',') {
                items.add(s.substring(start, i).trim());
                start = i + 1;
            } else if (depth == 0 && isWordAt(s, i, "FROM")) {
                items.add(s.substring(start, i).trim());
                for (String item : items) {
                    if (item.isEmpty() || item.equals("*") || item.endsWith(".*")) {
                        return null;
                    }
                }
                return items;
            }
        }
        return null;
    }

    private static boolean isWordAt(String s, int i, String word) {
        if (i + word.length() > s.length() || !s.regionMatches(true, i, word, 0, word.length())) {
            return false;
        }
        boolean before = i == 0 || !Character.isLetterOrDigit(s.charAt(i - 1)) && s.charAt(i - 1) != '_';
        int end = i + word.length();
        boolean after = end == s.length() || !Character.isLetterOrDigit(s.charAt(end)) && s.charAt(end) != '_';
        return before && after;
    }

    private static int number(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
