package inf2py.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The one kind registry (AD-8). Every Row identifier of every jar is built here, so a jar and an agent can
 * never name a row two ways. Each kind fixes its parent chain; the registry refuses an identifier whose parent
 * is of a kind the chain does not allow, or whose name parts do not match the kind's labels.
 */
public final class Kinds {

    public static final String INFA = "infa";
    public static final String ODI = "odi";
    public static final String SHARED = "shared";

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();

    private static void kind(String tool, String word, String parents, String... parts) {
        kindWith(tool, word, parents, ".", ".", parts);
    }

    private static void kindWith(String tool, String word, String parents, String parentSep, String partSep,
            String... parts) {
        if (KINDS.containsKey(word)) {
            throw new IllegalStateException("kind " + word + " declared twice");
        }
        KINDS.put(word, new Kind(word, tool, Arrays.asList(parents.split("\\|")), Arrays.asList(parts), parentSep,
                partSep));
    }

    static {
        // PowerCenter (Epic 1). Folders are not placed under their repository: one estate is one repository export.
        kind(INFA, "repository", Kind.ROOT, "NAME");
        kind(INFA, "folder", Kind.ROOT, "NAME");
        kind(INFA, "source", "folder", "DBDNAME", "NAME");
        kind(INFA, "source_field", "source", "NAME");
        kind(INFA, "target", "folder", "NAME");
        kind(INFA, "target_field", "target", "NAME");
        kind(INFA, "mapping", "folder", "NAME");
        kind(INFA, "mapplet", "folder", "NAME");
        kind(INFA, "transformation", "folder|mapping|mapplet", "NAME");
        kind(INFA, "transformation_attribute", "transformation", "NAME");
        kind(INFA, "port", "transformation", "NAME");
        kind(INFA, "port_attribute", "port", "NAME");
        kind(INFA, "transformation_group", "transformation", "NAME");
        kind(INFA, "port_table_attribute", "port", "NAME");
        kind(INFA, "instance", "mapping|mapplet", "NAME");
        kind(INFA, "instance_source", "instance", "NAME");
        kind(INFA, "connector", "mapping|mapplet", "FROMINSTANCE", "FROMFIELD", "TOINSTANCE", "TOFIELD");
        kind(INFA, "target_load_order", "mapping|mapplet", "TARGETINSTANCE");
        kind(INFA, "mapping_variable", "mapping|mapplet", "NAME");
        kind(INFA, "shortcut", "folder", "NAME");
        kind(INFA, "db_connection", "folder", "NAME");
        kind(INFA, "ftp_connection", "folder", "NAME");
        kind(INFA, "session_config", "folder", "NAME");
        kind(INFA, "session", "folder|workflow|worklet", "NAME");
        kind(INFA, "session_extension", "session", "SINSTANCENAME", "TYPE");
        kind(INFA, "connection_reference", "session_extension", "CNXREFNAME");
        kind(INFA, "session_instance", "session", "SINSTANCENAME");
        kind(INFA, "config_reference", "session", "TYPE", "REFOBJECTNAME");
        kind(INFA, "task", "folder|workflow|worklet", "NAME");
        kind(INFA, "value_pair", "task", "NAME");
        kind(INFA, "workflow", "folder", "NAME");
        kind(INFA, "worklet", "folder|workflow|worklet", "NAME");
        kind(INFA, "task_instance", "workflow|worklet", "NAME");
        kind(INFA, "workflow_link", "workflow|worklet", "FROMTASK", "TOTASK");
        kind(INFA, "workflow_variable", "workflow|worklet", "NAME");
        kind(INFA, "scheduler", "folder|workflow", "NAME");
        kind(INFA, "schedule", "scheduler");
        kind(INFA, "recurrence", "schedule");
        kind(INFA, "attribute", "session_config|session|session_instance|session_extension|connection_reference|task|workflow|worklet|schedule|db_connection|ftp_connection", "NAME");
        kind(INFA, "parameter", Kind.ROOT, "SECTION", "NAME");
        kind(INFA, "sql_item", "transformation_attribute|attribute", "N");
        kind(INFA, "sql_table", "transformation_attribute|attribute", "N");

        // ODI 12c (Epic 2). Names follow ODI's own parent chain; internal numbers are never used (AD-8).
        kind(ODI, "odi_project", Kind.ROOT, "PROJECTCODE");
        kind(ODI, "odi_folder", "odi_project|odi_folder", "FOLDERNAME");
        kind(ODI, "odi_mapping", "odi_folder|odi_project|" + Kind.GLOBAL, "NAME");
        kind(ODI, "odi_component", "odi_mapping|odi_component", "NAME");
        kind(ODI, "odi_connector_point", "odi_component", "NAME");
        kind(ODI, "odi_attribute", "odi_connector_point|odi_attribute", "NAME");
        kind(ODI, "odi_connection", "odi_mapping", "NAME");
        kind(ODI, "odi_expression", "odi_attribute|odi_map_property|odi_connector_point|odi_component|odi_mapping", "ORDINAL");
        kind(ODI, "odi_expression_ref", "odi_expression", "REFKEY");
        kind(ODI, "odi_map_property", "odi_map_property|odi_attribute|odi_connector_point|odi_component|odi_physical_node|odi_exec_unit|odi_deploy_spec|odi_mapping", "NAME");
        kind(ODI, "odi_map_reference", "odi_mapping", "ORDINAL");
        kind(ODI, "odi_deploy_spec", "odi_mapping", "NAME");
        kind(ODI, "odi_exec_unit_group", "odi_deploy_spec", "NAME");
        kind(ODI, "odi_exec_unit", "odi_exec_unit_group|odi_exec_unit|odi_deploy_spec", "NAME");
        kind(ODI, "odi_physical_node", "odi_exec_unit|odi_physical_node|odi_deploy_spec", "NAME");
        kind(ODI, "odi_physical_expression", "odi_physical_node", "ORDINAL");
        kind(ODI, "odi_model_folder", Kind.ROOT + "|odi_model_folder", "MODFOLDERNAME");
        kind(ODI, "odi_model", Kind.ROOT, "CODMOD");
        kind(ODI, "odi_submodel", "odi_model|odi_submodel", "CODSMOD");
        kind(ODI, "odi_datastore", "odi_model", "TABLENAME");
        kind(ODI, "odi_column", "odi_datastore", "COLNAME");
        kind(ODI, "odi_key", "odi_datastore", "KEYNAME");
        kind(ODI, "odi_key_column", "odi_key", "COLUMN_NAME");
        kind(ODI, "odi_technology", Kind.ROOT, "TECHINTNAME");
        kind(ODI, "odi_data_server", Kind.ROOT, "CONNAME");
        kind(ODI, "odi_physical_schema", "odi_data_server", "SCHEMANAME", "CATALOGNAME");
        kind(ODI, "odi_logical_schema", Kind.ROOT, "LSCHEMANAME");
        kind(ODI, "odi_context", Kind.ROOT, "CONTEXTCODE");
        kind(ODI, "odi_context_schema", "odi_context", "LOGICAL_SCHEMA_NAME");
        kind(ODI, "odi_datatype", "odi_technology", "CODEDT");
        kind(ODI, "odi_index_type", "odi_technology", "INDEXTYPECODE");
        kind(ODI, "odi_action_group", "odi_technology", "GRPCODE");
        kind(ODI, "odi_action", "odi_action_group", "ACTIONNAME");
        kind(ODI, "odi_action_line", "odi_action", "LINEACTIONNAME");
        kind(ODI, "odi_repository", Kind.ROOT, "REPNAME");
        kind(ODI, "odi_knowledge_module", "odi_folder|odi_project|" + Kind.GLOBAL, "TRTNAME");
        kind(ODI, "odi_procedure", "odi_folder|odi_project|" + Kind.GLOBAL, "TRTNAME");
        kind(ODI, "odi_task", "odi_knowledge_module|odi_procedure", "ORDTRT");
        kind(ODI, "odi_option", "odi_knowledge_module|odi_procedure", "UENAME");
        kind(ODI, "odi_option_group", "odi_knowledge_module|odi_procedure", "GROUPNAME");
        kind(ODI, "odi_task_option", "odi_task", "OPTION_NAME");
        kind(ODI, "odi_km_template", Kind.GLOBAL, "NAME");
        kind(ODI, "odi_km_template_use", "odi_knowledge_module|odi_procedure", "TEMPLATE_NAME");
        kind(ODI, "odi_template_reference", "odi_km_template", "TEMPLATE_NAME");
        kind(ODI, "odi_package", "odi_folder", "PACKNAME");
        kind(ODI, "odi_step", "odi_package", "NNO");
        kind(ODI, "odi_scenario_folder", Kind.ROOT + "|odi_scenario_folder", "SCENFOLDERNAME");
        kindWith(ODI, "odi_scenario", Kind.GLOBAL, ".", "@", "SCENNAME", "SCENVERSION");
        kind(ODI, "odi_scenario_step", "odi_scenario", "NNO");
        kind(ODI, "odi_scenario_task", "odi_scenario", "NNO", "SCENTASKNO");
        kind(ODI, "odi_scenario_sequence", "odi_scenario", "SEQNAME");
        kind(ODI, "odi_load_plan", Kind.GLOBAL, "LOADPLANNAME");
        kind(ODI, "odi_load_plan_step", "odi_load_plan|odi_load_plan_step", "LPSTEPNAME");
        kind(ODI, "odi_variable", "odi_project|" + Kind.GLOBAL, "VARNAME");
        kind(ODI, "odi_sequence", "odi_project|" + Kind.GLOBAL, "SEQNAME");
        kind(ODI, "odi_user_function", "odi_project|" + Kind.GLOBAL, "UFUNCNAME");
        kind(ODI, "odi_function_impl", "odi_user_function", "TECHNOLOGIES");
        kind(ODI, "odi_function_technology", "odi_function_impl", "TECHINTNAME");
        kind(ODI, "odi_referenced_object", Kind.ROOT, "OBJECTAKASSTRING");

        // Shared layer (AD-4): ids follow the native object they describe.
        kind(SHARED, "entity", "target|odi_datastore");
        kind(SHARED, "tcol", "target_field|odi_column");
        kind(SHARED, "scol", "source_field|odi_column");
        kindWith(SHARED, "hop", "tcol", "#", ".", "N");
    }

    private Kinds() {
    }

    public static Kind get(String word) {
        Kind kind = KINDS.get(word);
        if (kind == null) {
            throw new IllegalArgumentException("unknown kind " + word);
        }
        return kind;
    }

    public static boolean has(String word) {
        return KINDS.containsKey(word);
    }

    public static Collection<Kind> all() {
        return Collections.unmodifiableCollection(KINDS.values());
    }

    /** An identifier for an object whose kind has no parent. */
    public static RowId root(String estate, String kind, String... names) {
        Kind k = get(kind);
        if (!k.isRoot()) {
            throw new IllegalArgumentException(kind + " must have a parent of kind " + k.parents);
        }
        return new RowId(estate, k, join(k, names));
    }

    /** An identifier for an object with no natural parent: its qualified name starts with {@code _global}. */
    public static RowId global(String estate, String kind, String... names) {
        Kind k = get(kind);
        if (!k.parents.contains(Kind.GLOBAL)) {
            throw new IllegalArgumentException(kind + " may not have parent _global");
        }
        return new RowId(estate, k, Kind.GLOBAL + k.parentSeparator + join(k, names));
    }

    /**
     * An identifier for an object whose parent could not be found in the estate: its qualified name starts with
     * {@code _unresolved}, and the reader writes an errors.csv row saying why (never a guessed parent).
     */
    public static RowId unresolved(String estate, String kind, String... names) {
        Kind k = get(kind);
        return new RowId(estate, k, "_unresolved" + k.parentSeparator + join(k, names));
    }

    static RowId child(RowId parent, String kind, String... names) {
        Kind k = get(kind);
        if (!k.parents.contains(parent.kind.word)) {
            throw new IllegalArgumentException(kind + " may not have a parent of kind " + parent.kind.word
                    + "; allowed: " + k.parents);
        }
        if (k.parts.isEmpty()) {
            check(k, names);
            return new RowId(parent.estate, k, parent.qualified);
        }
        return new RowId(parent.estate, k, parent.qualified + k.parentSeparator + join(k, names));
    }

    private static void check(Kind k, String[] names) {
        if (names.length != k.parts.size()) {
            throw new IllegalArgumentException(k.word + " takes " + k.parts.size() + " name parts " + k.parts
                    + ", got " + names.length);
        }
        for (String name : names) {
            if (name == null) {
                throw new IllegalArgumentException(k.word + ": null name part");
            }
        }
    }

    private static String join(Kind k, String[] names) {
        check(k, names);
        List<String> escaped = new ArrayList<>();
        for (String name : names) {
            escaped.add(RowId.escape(name));
        }
        return String.join(k.partSeparator, escaped);
    }
}
