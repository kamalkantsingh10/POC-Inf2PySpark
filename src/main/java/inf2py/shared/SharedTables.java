package inf2py.shared;

import inf2py.core.ColumnDef;
import inf2py.core.TableDef;
import java.util.List;

/** The shared layer (AD-4): the same tables and columns for an Informatica and an ODI estate. */
public final class SharedTables {

    private SharedTables() {
    }

    public static final TableDef OBJECTS = new TableDef("objects", TableDef.SHARED,
            "One row for every native row of the Knowledge Base, so any [kb:] citation resolves and objects can be counted by kind.",
            "One object of the estate: any row of any native table.", List.of(), List.of(
                    ColumnDef.key("row_id", "The native row's Row identifier."),
                    ColumnDef.of("kind", "The object's kind, the word in the middle of its identifier (AD-8)."),
                    ColumnDef.of("native_table", "The native table holding the object's full row."),
                    ColumnDef.of("name", "The object's name (for an object named by several parts, such as a connector, those parts joined by '.')."),
                    ColumnDef.of("parent_id", "The object it sits in, or empty.").references("objects", "row_id")));

    public static final TableDef DEPENDENCIES = new TableDef("dependencies", TableDef.SHARED,
            "Which object needs which: a mapping reads a source or uses a mapplet, a session runs a mapping, a workflow runs a session.",
            "One object needing another.", List.of(), List.of(
                    ColumnDef.key("row_id", "<from_id>-><to_id>."),
                    ColumnDef.of("from_id", "The object that needs the other.").references("objects", "row_id"),
                    ColumnDef.of("to_id", "The object it needs.").references("objects", "row_id"),
                    ColumnDef.of("dependency", "How: reads_source, writes_target, uses_mapplet, uses_transformation, shortcut_to, runs_mapping, uses_config, uses_connection, runs_task; several joined by |.")));

    public static final TableDef ENTITIES = new TableDef("entities", TableDef.SHARED,
            "Each target the estate loads, with the mappings and workflows behind it and complexity counts (FR-12).",
            "One target table and what loads it.", List.of("entity"), List.of(
                    ColumnDef.key("row_id", "<estate>::entity::<target>."),
                    ColumnDef.of("target_id", "The target.").references("objects", "row_id"),
                    ColumnDef.of("mapping_ids", "The mappings that write the target, separated by |.")
                            .note("For an ODI estate: the mappings that load the datastore."),
                    ColumnDef.of("workflow_ids", "The workflows that run those mappings, separated by |.")
                            .note("For an ODI estate: the packages and load plans."),
                    ColumnDef.of("transformation_count", "Transformation instances in those mappings and the mapplets they use."),
                    ColumnDef.of("lookup_count", "Lookup instances among them."),
                    ColumnDef.of("expression_count", "Ports with an expression other than their own name."),
                    ColumnDef.of("sql_override_count", "Non-empty SQL overrides, source filters and user-defined joins, in the mappings and in the sessions that run them."),
                    ColumnDef.of("custom_km_count", "Custom knowledge modules used (ODI); 0 for Informatica."),
                    ColumnDef.of("parameter_count", "Mapping parameters and variables of those mappings.")));

    public static final TableDef TARGET_COLUMNS = new TableDef("target_columns", TableDef.SHARED,
            "Every column of every target, in one shape for both tools.", "One target column.", List.of("tcol"), List.of(
                    ColumnDef.key("row_id", "<estate>::tcol::<target>.<column>."),
                    ColumnDef.of("object_id", "The native row of the column.").references("objects", "row_id"),
                    ColumnDef.of("target_id", "The target it belongs to.").references("objects", "row_id"),
                    ColumnDef.of("column_name", "The column's name."),
                    ColumnDef.of("data_type", "Its data type, as the tool gives it.")));

    public static final TableDef SOURCE_COLUMNS = new TableDef("source_columns", TableDef.SHARED,
            "Every column of every source, in one shape for both tools.", "One source column.", List.of("scol"), List.of(
                    ColumnDef.key("row_id", "<estate>::scol::<source>.<column>."),
                    ColumnDef.of("object_id", "The native row of the column.").references("objects", "row_id"),
                    ColumnDef.of("source_id", "The source it belongs to.").references("objects", "row_id"),
                    ColumnDef.of("column_name", "The column's name."),
                    ColumnDef.of("data_type", "Its data type, as the tool gives it.")));

    public static final TableDef COLUMN_LINEAGE = new TableDef("column_lineage", TableDef.SHARED,
            "Where each target column's value comes from, hop by hop from the target back to the source columns, with the expression at each hop (FR-4).",
            "One step of the value's path: from one object to the next one towards the target.", List.of("hop"), List.of(
                    ColumnDef.key("row_id", "<estate>::hop::<target column>#<n>; n numbers the steps of one target column."),
                    ColumnDef.of("target_column_id", "The target column this path ends at.").references("target_columns", "row_id"),
                    ColumnDef.of("hop", "How far from the target: 1 for the step into the target column, growing towards the source."),
                    ColumnDef.of("from_object_id", "Where the value comes from at this step; empty when the value starts at to_object_id.")
                            .references("objects", "row_id")
                            .note("Empty from_object_id marks where a value starts without an upstream column: a constant, a sequence, a lookup's return, an input port nothing is connected to; the kind of to_object_id and the expression show which. Where the path cannot be followed further, errors.csv has a lineage_stops or lineage_break row."),
                    ColumnDef.of("to_object_id", "Where the value goes at this step.").references("objects", "row_id"),
                    ColumnDef.of("expression", "The expression that produces the value at from_object_id (for an empty from_object_id, at to_object_id), exactly as exported; empty for a plain pass-through."),
                    ColumnDef.of("native_id", "The native row this step comes from: a connector, a port or a mapping variable.").references("objects", "row_id")));

    public static List<TableDef> all() {
        return List.of(OBJECTS, DEPENDENCIES, ENTITIES, TARGET_COLUMNS, SOURCE_COLUMNS, COLUMN_LINEAGE);
    }
}
