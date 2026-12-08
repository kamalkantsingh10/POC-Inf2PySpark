package inf2py.infa;

import inf2py.core.ColumnDef;
import inf2py.core.TableDef;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * How one PowerCenter element is read into one native table: under which parent elements it is expected,
 * its kind, which attributes name it, and which attributes become columns. The reader reads exactly these
 * attributes; anything else on the element is left unread and reported in unparsed.csv by observation (AD-6).
 */
public final class ElementSpec {

    public final String tag;
    public final List<String> parentTags;
    public final String kind;
    public final List<String> nameAttributes;
    public final List<AttrCol> attributes;
    /** For a name/value element (ATTRIBUTE, TABLEATTRIBUTE, ...): the attributes holding the name and the value. */
    public final String pairName;
    public final String pairValue;
    public final TableDef table;

    ElementSpec(String tag, String parentTags, String tableName, String kind, String description, String rowMeaning,
            List<String> nameAttributes, String pairName, String pairValue, List<AttrCol> attributes,
            List<ColumnDef> extraColumns) {
        this.tag = tag;
        this.parentTags = Collections.unmodifiableList(Arrays.asList(parentTags.split("\\|")));
        this.kind = kind;
        this.nameAttributes = Collections.unmodifiableList(nameAttributes);
        this.attributes = Collections.unmodifiableList(attributes);
        this.pairName = pairName;
        this.pairValue = pairValue;
        List<ColumnDef> columns = new ArrayList<>();
        columns.add(ColumnDef.key("row_id", "The Row identifier of this " + tag + " element (AD-8)."));
        columns.add(ColumnDef.of("parent_id", "The Row identifier of the element it sits in, or empty for a top-level object.")
                .references("objects", "row_id")
                .note("The parent can be in different tables; look it up in objects (shared layer) to find which."));
        columns.add(ColumnDef.of("position", "The element's place among the " + tag + " elements of its parent, from 1, in export order.")
                .note("Rows are sorted by row_id; sort by parent_id and position to get the export order (port evaluation order, paired properties)."));
        for (AttrCol attribute : attributes) {
            columns.add(ColumnDef.of(attribute.column, attribute.meaning)
                    .note("The " + tag + " element's XML attribute " + attribute.attribute + ", exactly as exported."));
        }
        if (!pairName.isEmpty()) {
            columns.add(ColumnDef.of("withheld", "true when the value cell is left empty because the name looks like a credential (AD-7)."));
        }
        columns.addAll(extraColumns);
        this.table = new TableDef(tableName, TableDef.INFA, description, rowMeaning, List.of(kind), columns);
    }
}
