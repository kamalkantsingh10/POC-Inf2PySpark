package inf2py.core;

import java.util.List;

/** The tables every Knowledge Base and slice holds about itself and its run (AD-6, AD-9, AD-10). */
public final class RunTables {

    private RunTables() {
    }

    public static final TableDef MANIFEST = new TableDef("manifest", TableDef.RUN,
            "What this folder holds and how it was made: the jar, its version, the time, the estate, the source files and every table.",
            "One fact about the folder: an entry kind, a name and a value.", List.of(), List.of(
                    ColumnDef.of("entry", "What the row records: jar, version, timestamp, estate, arguments, source_file, source_version, source_created or table."),
                    ColumnDef.of("name", "For source_file, source_version and source_created the file's path inside the estate; for table the table's name; otherwise empty."),
                    ColumnDef.of("value", "The value: the jar's name, its version, the timestamp, the estate name, a file's SHA-256, a version string, or a table's row count.")
                            .note("The only table that holds a timestamp (AD-9).")));

    public static final TableDef SCHEMA_TABLES = new TableDef("schema_tables", TableDef.RUN,
            "One row per table in this folder: what it holds, what one row means, its key and its layer. Read this first.",
            "One table of this folder.", List.of(), List.of(
                    ColumnDef.key("table_name", "The table's name; its file is <table_name>.csv."),
                    ColumnDef.of("layer", "infa or odi for a tool's native tables, shared for the shared layer of AD-4, run for tables about the folder itself."),
                    ColumnDef.of("description", "What the table holds."),
                    ColumnDef.of("row_meaning", "What one row stands for."),
                    ColumnDef.of("key_column", "The column holding the Row identifier, or empty when no single column identifies a row."),
                    ColumnDef.of("kinds", "The kinds (AD-8) of the Row identifiers in the key column, separated by |.")));

    public static final TableDef SCHEMA = new TableDef("schema", TableDef.RUN,
            "One row per column of every table in this folder: what it means, whether it is the key, what it refers to.",
            "One column of one table.", List.of(), List.of(
                    ColumnDef.of("table_name", "The table the column belongs to.").references("schema_tables", "table_name"),
                    ColumnDef.of("column_name", "The column's name, as in the CSV header."),
                    ColumnDef.of("position", "The column's place in the header, from 1."),
                    ColumnDef.of("meaning", "What the column holds."),
                    ColumnDef.of("is_key", "true when the column holds the table's Row identifier."),
                    ColumnDef.of("ref_table", "The table whose column holds every non-empty value of this one, or empty."),
                    ColumnDef.of("ref_column", "The column in ref_table, or empty."),
                    ColumnDef.of("note", "What to know before joining or parsing this column, or empty.")));

    public static final TableDef ERRORS = new TableDef("errors", TableDef.RUN,
            "Everything that should have been captured and was not: a file that does not parse, an unresolved reference, a duplicate identifier (AD-6).",
            "One problem found during the run.", List.of(), List.of(
                    ColumnDef.of("kind", "The kind of problem, such as bad_xml, unresolved_reference, duplicate_identifier or normalised_whitespace."),
                    ColumnDef.of("file", "The source file's path inside the estate, or empty."),
                    ColumnDef.of("location", "Where in the file: an element path, or a line number."),
                    ColumnDef.of("object_id", "The Row identifier of the object concerned, or empty."),
                    ColumnDef.of("message", "What went wrong, in plain words.")));

    public static final TableDef UNPARSED = new TableDef("unparsed", TableDef.RUN,
            "Content present in the source files and not read, found by observation of every node (AD-6). Never merged with errors.",
            "One kind of unread node at one place in one file, with how often it occurs.", List.of(), List.of(
                    ColumnDef.of("file", "The source file's path inside the estate."),
                    ColumnDef.of("path", "The element path, such as POWERMART/REPOSITORY/FOLDER/SOURCE; for an attribute ending @NAME; for ODI a class and field."),
                    ColumnDef.of("node_type", "element, attribute, text, comment, processing_instruction, class or field."),
                    ColumnDef.of("count", "How many such nodes were not read at this path in this file."),
                    ColumnDef.of("example", "The first value found, cut to 200 characters, or empty for an element.")
                            .note("A credential-like value is never shown here; see the withheld rule (AD-7).")));

    public static final TableDef COVERAGE = new TableDef("coverage", TableDef.RUN,
            "Per object type, how many were found in the source files and how many rows were written (FR-26).",
            "One object type of the source format.", List.of(), List.of(
                    ColumnDef.of("object_type", "The object type as the source names it: an XML element name, or an ODI class."),
                    ColumnDef.of("table_name", "The table its rows are written to, or empty when it is not read into a table.").references("schema_tables", "table_name"),
                    ColumnDef.of("found", "How many the source files hold."),
                    ColumnDef.of("written", "How many rows were written for them."),
                    ColumnDef.of("merged", "How many were the same object exported again in another file, identical in every column, and written once."),
                    ColumnDef.of("difference", "found minus written minus merged; every non-zero difference is explained by unparsed or errors rows.")));
}
