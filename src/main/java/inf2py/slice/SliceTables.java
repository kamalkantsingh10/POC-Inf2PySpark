package inf2py.slice;

import inf2py.core.ColumnDef;
import inf2py.core.TableDef;
import java.util.List;

/** The tables only a slice has (AD-11): why each object is in it, and the units of work its step takes. */
final class SliceTables {

    private SliceTables() {
    }

    static final TableDef GROUP_MEMBERS = new TableDef("group_members", TableDef.RUN,
            "Every object in this slice and why it is here: chosen by the selection, or pulled in by a dependency, by"
                    + " what runs it, as part of a member, as the parent of a member, or as a parameter section.",
            "One object of the slice.", List.of(), List.of(
                    ColumnDef.key("row_id", "The object's Row identifier; one row per object."),
                    ColumnDef.of("object_id", "The object's Row identifier, the same as row_id.").references("objects", "row_id"),
                    ColumnDef.of("reason", "Why the object is in the slice: chosen; dependency <kind> of <id>; runs <id>"
                            + " (<kind>); holds <id>; part of <id>; parent of <id>; lineage of <id>; parameter section <section>.")
                            .note("The first reason found is kept; an object pulled in several ways has one row.")));

    static final TableDef UNITS = new TableDef("units", TableDef.RUN,
            "The units of work of this slice's step, in the order to take them, each with its packet (AD-11).",
            "One unit: one packet to read and one part to write.", List.of(), List.of(
                    ColumnDef.key("unit_id", "The unit's number, four digits from 0001; also the packet's file name."),
                    ColumnDef.of("position", "The order in which to take the unit, from 1."),
                    ColumnDef.of("title", "What the unit covers, such as 'mapping m_DIM_CUSTOMER' or 'mapping m_X (part 2 of 3)'."),
                    ColumnDef.of("object_id", "The Row identifier of the object the unit is about, or empty for a batch of handout lines."),
                    ColumnDef.of("packet", "The packet's path inside the slice, packets/<unit_id>.txt."),
                    ColumnDef.of("characters", "The packet's length in characters; never more than the packet limit unless"
                            + " errors.csv has an oversize_unit_part row for it.")));
}
