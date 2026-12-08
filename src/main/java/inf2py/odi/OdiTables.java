package inf2py.odi;

import inf2py.core.ColumnDef;
import inf2py.core.Credentials;
import inf2py.core.TableDef;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The native tables of an ODI estate (layer odi), built from {@link OdiSpecs} and {@link OdiFields}. */
public final class OdiTables {

    static final Map<String, TableDef> BY_TABLE = new LinkedHashMap<>();
    /** Per class: field name to column name. */
    static final Map<String, Map<String, String>> COLUMNS = new LinkedHashMap<>();

    private OdiTables() {
    }

    static {
        for (OdiClass spec : OdiSpecs.all()) {
            List<ColumnDef> cols = new ArrayList<>();
            Set<String> used = new HashSet<>(List.of("row_id", "parent_id", "position", "withheld"));
            cols.add(ColumnDef.key("row_id", "The Row identifier of this " + spec.cls + " object (AD-8)."));
            cols.add(ColumnDef.of("parent_id", "The Row identifier of the object it belongs to, or empty.").references("objects", "row_id")
                    .note("Look the parent up in objects (shared layer) to find its table."));
            cols.add(ColumnDef.of("position", "The object's place among the objects of the same class with the same parent, from 1, in export order."));
            Map<String, String> columns = new LinkedHashMap<>();
            boolean sensitive = false;
            List<String> textFields = new ArrayList<>();
            for (String[] field : OdiFields.FIELDS.getOrDefault(spec.cls, List.of())) {
                String column = unique(snake(field[0]), used);
                columns.put(field[0], column);
                String meaning = spec.meanings.getOrDefault(field[0], "The ODI field " + field[0] + " (" + shortType(field[1]) + "), exactly as exported.");
                cols.add(ColumnDef.of(column, meaning).note("ODI field " + spec.cls + "." + field[0] + ", type " + field[1]
                        + ". A value ODI writes as null is empty; an internal number is kept but never used in a Row identifier."));
                sensitive |= withheldField(field[0]);
                if (OdiSpecs.isTextRefField(spec.cls, field[0], field[1])) {
                    textFields.add(field[0]);
                }
            }
            cols.add(ColumnDef.of("withheld", "true when one or more values of the row are left empty because they look like a credential or cipher text (AD-7)."));
            for (String f : textFields) {
                String column = unique(textColumn(f), used);
                columns.put("text:" + f, column);
                cols.add(ColumnDef.of(column, "The text the field " + f + " points at, exactly as exported; empty when the field is empty or the text is encrypted (withheld)."));
            }
            for (OdiClass.Ref ref : spec.refs) {
                String column = unique(snake(ref.field) + "_id", used);
                columns.put("ref:" + ref.field, column);
                cols.add(ColumnDef.of(column, "The Row identifier of the " + ref.cls + " object the field " + ref.field
                        + " points at, when it is in this estate.").references("objects", "row_id"));
            }
            if (spec.cls.equals("SnpMapRef")) {
                columns.put("extra:ref_object_id", "ref_object_id");
                cols.add(ColumnDef.of("ref_object_id", "The Row identifier of the referenced object, when it is in this estate; else empty and the qualified name tells what it is.")
                        .references("objects", "row_id"));
            }
            if (spec.cls.equals("SnpTrt")) {
                columns.put("extra:km_origin", "km_origin");
                cols.add(ColumnDef.of("km_origin", "standard when the export marks the knowledge module as shipped by ODI (IsSeeded 1), custom when it marks it as not (IsSeeded 0), empty otherwise; always empty for a procedure."));
            }
            if (spec.cls.equals("SnpLpStep")) {
                columns.put("extra:scenario_id", "scenario_id");
                cols.add(ColumnDef.of("scenario_id", "For a run-scenario step: the Row identifier of the scenario of that name and version, when it is in this estate.")
                        .references("objects", "row_id"));
            }
            COLUMNS.put(spec.cls, columns);
            addTable(spec.table, spec, spec.kind, cols);
            if (spec.altTable != null) {
                addTable(spec.altTable, spec, spec.altKind, cols);
            }
        }
    }

    private static void addTable(String table, OdiClass spec, String kind, List<ColumnDef> cols) {
        String description = spec.description.isEmpty() ? "ODI objects of class " + spec.cls + "." : spec.description;
        if (spec.altTable != null) {
            description = table.equals(spec.altTable) ? "Procedures (SnpTrt with TrtType U), with their text in their tasks."
                    : "Knowledge modules (SnpTrt with a TrtType other than U), with their text in their tasks.";
        }
        BY_TABLE.put(table, new TableDef(table, TableDef.ODI, description,
                spec.rowMeaning.isEmpty() ? "One " + spec.cls + " object." : spec.rowMeaning, List.of(kind), cols));
    }

    /** DefITxt -> def_text, ITxtColDesc -> col_desc_text, ExprITxt -> expr_text, IAkTxt -> i_ak_text. */
    static String textColumn(String field) {
        String s = snake(field);
        if (s.startsWith("i_txt_")) {
            s = s.substring(6);
        }
        if (s.endsWith("_i_txt")) {
            s = s.substring(0, s.length() - 6);
        } else if (s.endsWith("_txt")) {
            s = s.substring(0, s.length() - 4);
        }
        return s + "_text";
    }

    /** True for a field whose value is never written: a credential (AD-7) or encryption key material. */
    static boolean withheldField(String field) {
        return Credentials.isCredentialName(field) || field.contains("EncKey") || field.equals("Pass") || field.endsWith("Passw");
    }

    static String snake(String name) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                char prev = name.charAt(i - 1);
                boolean nextLower = i + 1 < name.length() && Character.isLowerCase(name.charAt(i + 1));
                if (Character.isLowerCase(prev) || Character.isDigit(prev) || (Character.isUpperCase(prev) && nextLower)) {
                    out.append('_');
                }
            }
            out.append(Character.toLowerCase(c));
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }

    private static String unique(String column, Set<String> used) {
        String c = column;
        if (used.contains(c)) {
            c = column + "_field";
        }
        int n = 2;
        while (used.contains(c)) {
            c = column + "_" + n++;
        }
        used.add(c);
        return c;
    }

    private static String shortType(String type) {
        return type.substring(type.lastIndexOf('.') + 1);
    }

    public static List<TableDef> all() {
        return new ArrayList<>(BY_TABLE.values());
    }
}
