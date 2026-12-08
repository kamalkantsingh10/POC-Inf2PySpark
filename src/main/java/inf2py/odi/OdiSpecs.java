package inf2py.odi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every ODI repository class read into a native table (layer odi), declared once (Stories 2.1 to 2.3). The
 * fields of each class are in {@link OdiFields}; this file says how each class is named and related.
 */
final class OdiSpecs {

    static final Map<String, OdiClass> CLASSES = new LinkedHashMap<>();

    /** Classes whose rows are not tables but are carried elsewhere: texts (into their owners) and the export summary (manifest). */
    static final List<String> TEXT_CLASSES = List.of("SnpTxtHeader", "SnpMtxt");
    static final String SUMMARY_CLASS = "DwgExportSummary";
    /**
     * The export's cross-references (D110): per file, what each internal number it uses stands for (the object's
     * global identifier and qualified name). Read to resolve internal numbers, never written as a table.
     */
    static final String XREF_CLASS = "SnpFKXRef";

    private OdiSpecs() {
    }

    private static OdiClass c(String cls, String table, String kind, String idField) {
        OdiClass spec = new OdiClass(cls, table, kind, idField, null, null);
        CLASSES.put(cls, spec);
        return spec;
    }

    static {
        // ---- Story 2.1: projects and folders, models, datastores, columns, keys, topology ----
        c("SnpProject", "odi_projects", "odi_project", "IProject").name("ProjectCode")
                .about("ODI projects.", "One project.").m("ProjectCode", "The project's code.").m("ProjectName", "The project's name.");
        c("SnpFolder", "odi_folders", "odi_folder", "IFolder").parent("ParIFolder", "SnpFolder").parent("IProject", "SnpProject")
                .name("FolderName").about("Project folders.", "One folder of a project.").m("FolderName", "The folder's name.");
        c("SnpModFolder", "odi_model_folders", "odi_model_folder", "IModFolder").parent("ParIModFolder", "SnpModFolder")
                .name("ModFolderName").about("Model folders.", "One model folder.");
        c("SnpModel", "odi_models", "odi_model", "IMod").name("CodMod").ref("IModFolder", "SnpModFolder")
                .about("Data models: the reverse-engineered descriptions of source and target databases and files.", "One model.")
                .m("CodMod", "The model's code; datastores are named <model code>.<datastore name>.")
                .m("ModName", "The model's name.").m("LschemaName", "The logical schema the model uses.")
                .m("TechIntName", "The model's technology, such as ORACLE or FILE.");
        c("SnpSubModel", "odi_submodels", "odi_submodel", "ISmod").parent("ISmodParent", "SnpSubModel", "ISmod").parent("IMod", "SnpModel")
                .name("CodSmod").about("Sub-models: groups of datastores inside a model.", "One sub-model.");
        c("SnpTable", "odi_datastores", "odi_datastore", "ITable").parent("IMod", "SnpModel").name("TableName").ref("ISubModel", "SnpSubModel", "ISmod")
                .about("Datastores: the tables and files of each model.", "One datastore.")
                .m("TableName", "The datastore's name.").m("ResName", "The resource name: the physical table or file name.")
                .m("TableType", "T for a table, V for a view, and other ODI codes.");
        c("SnpCol", "odi_columns", "odi_column", "ICol").parent("ITable", "SnpTable").name("ColName")
                .about("Columns of datastores.", "One column of one datastore.")
                .m("ColName", "The column's name.").m("SourceDt", "The column's data type code in its technology.")
                .m("Longc", "The column's length.").m("Scalec", "The column's scale.").m("Pos", "The column's position.")
                .m("ColMandatory", "1 when the column may not be empty.").m("ScdColType", "The column's role in a slowly changing dimension, when set.");
        c("SnpKey", "odi_keys", "odi_key", "IKey").parent("ITable", "SnpTable").name("KeyName")
                .about("Keys of datastores: primary, alternate and index keys.", "One key.").m("ConsType", "The key type: PK, AK, I and so on.");
        c("SnpKeyCol", "odi_key_columns", "odi_key_column", null).parent("IKey", "SnpKey").nameFrom("ICol", "SnpCol", "ColName").ref("ICol", "SnpCol")
                .about("The columns of each key.", "One column of one key.");
        c("SnpTechno", "odi_technologies", "odi_technology", "ITechno").name("TechIntName").master()
                .about("Technologies known to the repository (Oracle, File, Hive, ...).", "One technology.");
        c("SnpConnect", "odi_data_servers", "odi_data_server", "IConnect").name("ConName").ref("ITechno", "SnpTechno").master()
                .about("Data servers: the connections to databases and file systems (passwords are never written).", "One data server.")
                .m("ConName", "The data server's name.").m("UserName", "The user name it connects with.");
        c("SnpPschema", "odi_physical_schemas", "odi_physical_schema", "IPschema").parent("IConnect", "SnpConnect").name("SchemaName", "CatalogName").master()
                .about("Physical schemas of data servers.", "One physical schema.");
        c("SnpLschema", "odi_logical_schemas", "odi_logical_schema", "ILschema").name("LschemaName").ref("ITechno", "SnpTechno").master()
                .about("Logical schemas: the names mappings and models use, bound to physical schemas per context.", "One logical schema.");
        c("SnpContext", "odi_contexts", "odi_context", "IContext").name("ContextCode").master()
                .about("Contexts (such as development and production).", "One context.");
        c("SnpPschemaCont", "odi_context_schemas", "odi_context_schema", null).parent("IContext", "SnpContext")
                .nameFrom("ILschema", "SnpLschema", "LschemaName").ref("ILschema", "SnpLschema").ref("IPschema", "SnpPschema").master()
                .about("Which physical schema a logical schema means in each context.", "One logical schema in one context.");
        c("SnpDt", "odi_datatypes", "odi_datatype", "IDt").parent("ITechno", "SnpTechno").name("CodeDt").master()
                .about("Data types of each technology.", "One data type.");
        c("SnpIndexType", "odi_index_types", "odi_index_type", "IIndexType").parent("ITechno", "SnpTechno").name("IndexTypeCode").master()
                .about("Index types of each technology.", "One index type.");
        c("SnpGrpAction", "odi_action_groups", "odi_action_group", "IGrpAction").parent("ITechno", "SnpTechno").name("GrpCode").master()
                .about("Action groups: the DDL generation templates of a technology.", "One action group.");
        c("SnpAction", "odi_actions", "odi_action", "IAction").parent("IGrpAction", "SnpGrpAction").name("ActionName").master()
                .about("Actions of action groups.", "One action.");
        c("SnpLineAction", "odi_action_lines", "odi_action_line", null).parent("IAction", "SnpAction").name("LineActionName").master()
                .about("The command lines of actions.", "One command line of one action.");
        c("SnpLocRep", "odi_repositories", "odi_repository", null).name("RepName").master()
                .about("The repository the export comes from (its passwords are never written).", "One repository.");

        // ---- Story 2.2: mappings, components, attributes, expressions, physical design ----
        c("SnpMapping", "odi_mappings", "odi_mapping", "IMapping").parent("IFolder", "SnpFolder").parent("IProject", "SnpProject").global()
                .name("Name").about("Mappings and reusable mappings.", "One mapping.")
                .m("Name", "The mapping's name.").m("IsReusable", "Y for a reusable mapping.");
        c("SnpMapComp", "odi_components", "odi_component", "IMapComp").parent("IOwnerMapComp", "SnpMapComp").parent("IOwnerMapping", "SnpMapping")
                .name("Name").ref("IMapRef", "SnpMapRef")
                .about("Components of mappings: datastores, files, joins, filters, lookups, expressions, aggregates, sets, splitters, reusable mappings.",
                        "One component of one mapping.")
                .m("Name", "The component's name.").m("TypeName", "The component type: DATASTORE, FILE, JOIN, FILTER, LOOKUP, EXPRESSION, AGGREGATE, SET, SPLIT, REUSABLEMAPPING, INPUTSIGNATURE, OUTPUTSIGNATURE and so on.");
        c("SnpMapCp", "odi_connector_points", "odi_connector_point", "IMapCp").parent("IOwnerMapComp", "SnpMapComp").name("Name")
                .ref("IMapRef", "SnpMapRef").ref("IParMapCp", "SnpMapCp")
                .about("Connector points: the inputs and outputs of components.", "One input or output of one component.")
                .m("Direction", "I for an input, O for an output.");
        c("SnpMapAttr", "odi_attributes", "odi_attribute", "IMapAttr").parent("IParMapAttr", "SnpMapAttr").parent("IOwnerMapCp", "SnpMapCp")
                .name("Name").ref("IMapRef", "SnpMapRef").ref("IDataMapRef", "SnpMapRef")
                .about("Attributes of connector points: the columns flowing through each component.", "One attribute.")
                .m("Name", "The attribute's name.");
        c("SnpMapConn", "odi_connections", "odi_connection", "IMapConn").parent("IOwnerMapping", "SnpMapping").name("Name")
                .ref("IStartMapCp", "SnpMapCp").ref("IEndMapCp", "SnpMapCp")
                .about("Connections from an output connector point to an input connector point: the flow of a mapping.", "One connection.");
        c("SnpMapExpr", "odi_expressions", "odi_expression", "IMapExpr").parent("IOwnerMapAttr", "SnpMapAttr").parent("IOwnerMapProp", "SnpMapProp")
                .parent("IMapCp", "SnpMapCp").ordinal().ref("IMapCp", "SnpMapCp")
                .about("Expressions: the logic of attributes and of component properties (join, filter, lookup conditions).", "One expression.")
                .m("Txt", "The expression exactly as written (AD-7).")
                .m("ParsedTxt", "The expression with references replaced by @{Rn} placeholders; each Rn is a row of odi_expression_refs.");
        c("SnpMapExprRef", "odi_expression_refs", "odi_expression_ref", "IMapExprRef").parent("IOwnerMapExpr", "SnpMapExpr", "IMapExpr")
                .name("RefKey").ref("IRefMapAttr", "SnpMapAttr").ref("IRefMapComp", "SnpMapComp").ref("IRefMapRef", "SnpMapRef")
                .ref("IScopingMapCp", "SnpMapCp")
                .about("What each expression refers to: one row per @{Rn} placeholder.", "One reference inside one expression.")
                .m("RefText", "The referenced name as written in the expression, such as CUS.CITY.");
        c("SnpMapProp", "odi_map_properties", "odi_map_property", "IMapProp").parent("IMapPropParent", "SnpMapProp").parent("IMapAttr", "SnpMapAttr")
                .parent("IMapCp", "SnpMapCp").parent("IMapComp", "SnpMapComp").parent("IPhyNode", "SnpPhyNode").parent("IExecUnit", "SnpExecUnit")
                .parent("IDeploySpec", "SnpDeploySpec").parent("IMapping", "SnpMapping").name("Name")
                .about("Properties of mappings, components, physical nodes and deployment specifications, such as FILTER_CONDITION, JOIN_TYPE and knowledge module options.",
                        "One property.")
                .m("Name", "The property's name.").m("PropValue", "The property's value, exactly as exported (an expression property has its text in odi_expressions).");
        c("SnpMapRef", "odi_map_references", "odi_map_reference", "IMapRef").parent("IOwnerMapping", "SnpMapping").ordinal()
                .about("References a mapping holds to objects outside it: datastores, columns, knowledge modules, contexts, logical schemas, reusable mappings, user functions.",
                        "One reference.")
                .m("AdapterIntfType", "What is referred to: IDataStore, IColumn, IKnowledgeModule, IContext, ILogicalSchema, IReusableMapping, IUserFunction, IMapAttribute and so on.")
                .m("QualifiedName", "The referenced object's qualified name, such as EDW.CUSTOMER_D or IKM Oracle Insert.");
        c("SnpDeploySpec", "odi_deploy_specs", "odi_deploy_spec", "IDeploySpec").parent("IOwnerMapping", "SnpMapping").name("Name").ref("IMapRef", "SnpMapRef")
                .about("Deployment specifications: the physical designs of a mapping.", "One physical design.");
        c("SnpExecUnitGrp", "odi_exec_unit_groups", "odi_exec_unit_group", "IExecUnitGrp").parent("IOwnerDs", "SnpDeploySpec", "IDeploySpec").name("Name")
                .about("Groups of execution units in a physical design.", "One group.");
        c("SnpExecUnit", "odi_exec_units", "odi_exec_unit", "IExecUnit").parent("IParExecUnit", "SnpExecUnit").parent("IExecUnitGrp", "SnpExecUnitGrp")
                .parent("IOwnerDs", "SnpDeploySpec", "IDeploySpec").name("Name").ref("IEuKmRef", "SnpMapRef").ref("ILschemaRef", "SnpMapRef")
                .about("Execution units: the parts of a physical design that run on one logical schema.", "One execution unit.");
        c("SnpPhyNode", "odi_physical_nodes", "odi_physical_node", "IPhyNode").parent("IExecUnit", "SnpExecUnit").parent("IOwnerDs", "SnpDeploySpec", "IDeploySpec")
                .name("Name").ref("IMapComp", "SnpMapComp").ref("IMapCp", "SnpMapCp").ref("IParPhyNode", "SnpPhyNode").ref("IRefPhyNode", "SnpPhyNode")
                .ref("ISrcCompKm", "SnpMapRef").ref("ITgtCompKm", "SnpMapRef").ref("ICheckKm", "SnpMapRef")
                .about("Physical nodes: each component and access point as it runs, with the knowledge modules used.", "One physical node.")
                .m("ITgtCompKm", "The map reference of the knowledge module that loads or integrates into this node (see its _id column).")
                .m("ISrcCompKm", "The map reference of the knowledge module that extracts from this node.");
        c("SnpPhyExpr", "odi_physical_expressions", "odi_physical_expression", "IPhyExpr").parent("IOwnerPhyNode", "SnpPhyNode", "IPhyNode").ordinal()
                .ref("IMapExpr", "SnpMapExpr").ref("IFromPhyNode", "SnpPhyNode").ref("IToPhyNode", "SnpPhyNode")
                .about("Where each expression runs in the physical design.", "One expression placed on one physical node.");

        // ---- Story 2.3: knowledge modules and procedures, packages, scenarios, load plans, variables, sequences, functions ----
        CLASSES.put("SnpTrt", new OdiClass("SnpTrt", "odi_knowledge_modules", "odi_knowledge_module", "ITrt", "odi_procedures", "odi_procedure")
                .parent("IFolder", "SnpFolder").parent("IProject", "SnpProject").global().name("TrtName")
                .ref("IBaseCompKm", "SnpTrt")
                .about("Knowledge modules (TrtType other than U) and procedures (TrtType U), with their text in their tasks.", "One knowledge module or procedure.")
                .m("TrtName", "The name.").m("TrtType", "The type: U for a procedure; for a knowledge module LKM, IKM, CKM and so on as ODI codes (KL, KI, CK, ...).")
                .m("IsSeeded", "1 when ODI ships the knowledge module; see km_origin."));
        c("SnpLineTrt", "odi_tasks", "odi_task", "ILineTrt").parent("ITrt", "SnpTrt").name("OrdTrt")
                .about("Tasks (lines) of knowledge modules and procedures, with their source and target commands.", "One task.")
                .m("SqlName", "The task's name.").m("OrdTrt", "The task's order number; tasks run in this order.");
        c("SnpUserExit", "odi_options", "odi_option", "IUserExit").parent("ITrt", "SnpTrt").name("UeName").ref("IUserExitGroup", "SnpUserExitGroup")
                .about("Options of knowledge modules and procedures.", "One option.").m("UeName", "The option's name.").m("ShortValue", "Its default value.");
        c("SnpUserExitGroup", "odi_option_groups", "odi_option_group", "IUserExitGroup").parent("ITrt", "SnpTrt").name("GroupName")
                .about("Option groups.", "One option group.");
        c("SnpLineTrtUe", "odi_task_options", "odi_task_option", null).parent("ILineTrt", "SnpLineTrt").nameFrom("IUserExit", "SnpUserExit", "UeName")
                .ref("IUserExit", "SnpUserExit").about("Which options switch each task on.", "One option of one task.");
        c("SnpKmTemplate", "odi_km_templates", "odi_km_template", "IKmTemplate").global().name("Name")
                .about("Component knowledge module templates.", "One template.");
        c("SnpKmTemplateJoin", "odi_km_template_uses", "odi_km_template_use", null).parent("ISnpTrt", "SnpTrt", "ITrt")
                .nameFrom("ISnpKmTemplate", "SnpKmTemplate", "Name").ref("ISnpKmTemplate", "SnpKmTemplate", "IKmTemplate")
                .about("Templates used by component knowledge modules.", "One template used by one knowledge module.");
        c("SnpTemplateJoin", "odi_template_references", "odi_template_reference", null).parent("IKmTemplate", "SnpKmTemplate")
                .nameFrom("IKmTemplateRef", "SnpKmTemplate", "Name").ref("IKmTemplateRef", "SnpKmTemplate", "IKmTemplate")
                .about("Templates referring to other templates.", "One reference.");
        c("SnpPackage", "odi_packages", "odi_package", "IPackage").parent("IFolder", "SnpFolder").name("PackName")
                .about("Packages: workflows of steps.", "One package.");
        c("SnpStep", "odi_package_steps", "odi_step", "IStep").parent("IPackage", "SnpPackage").name("Nno")
                .ref("IMapping", "SnpMapping").ref("ITrt", "SnpTrt").ref("IVar", "SnpVar").ref("ITable", "SnpTable").ref("IMod", "SnpModel")
                .about("Steps of packages, with what each runs and where it goes next on success (ok) and failure (ko).", "One step.")
                .m("Nno", "The step's number in its package.").m("StepName", "The step's name.")
                .m("StepType", "What the step runs: F a mapping, T a procedure, V a variable, SE an ODI tool such as OdiStartScen, and other ODI codes.")
                .m("OkNextStep", "The number of the step run after success; empty when the package ends.")
                .m("KoNextStep", "The number of the step run after failure; empty when the package ends.");
        c("SnpScenFolder", "odi_scenario_folders", "odi_scenario_folder", "IScenFolder").parent("ParIScenFolder", "SnpScenFolder", "IScenFolder")
                .name("ScenFolderName").about("Scenario folders.", "One scenario folder.");
        c("SnpScen", "odi_scenarios", "odi_scenario", "ScenNo").global().name("ScenName", "ScenVersion")
                .ref("IMapping", "SnpMapping").ref("IPackage", "SnpPackage").ref("ITrt", "SnpTrt").ref("IVar", "SnpVar").ref("IScenFolder", "SnpScenFolder")
                .about("Scenarios: compiled, versioned runnable forms of mappings, packages, procedures and variables.", "One scenario version.")
                .m("ScenName", "The scenario's name.").m("ScenVersion", "Its version.");
        c("SnpScenStep", "odi_scenario_steps", "odi_scenario_step", null).parent("ScenNo", "SnpScen", "ScenNo").name("Nno")
                .about("Steps of scenarios.", "One step of one scenario.");
        c("SnpScenTask", "odi_scenario_tasks", "odi_scenario_task", null).parent("ScenNo", "SnpScen", "ScenNo").name("Nno", "ScenTaskNo")
                .about("The generated tasks of scenarios, with their commands.", "One task of one scenario step.");
        c("SnpSeqScen", "odi_scenario_sequences", "odi_scenario_sequence", null).parent("ScenNo", "SnpScen", "ScenNo").name("SeqName")
                .about("Sequences used by scenarios.", "One sequence of one scenario.");
        c("SnpLoadPlan", "odi_load_plans", "odi_load_plan", "ILoadPlan").global().name("LoadPlanName").ref("IScenFolder", "SnpScenFolder")
                .about("Load plans.", "One load plan.");
        c("SnpLpStep", "odi_load_plan_steps", "odi_load_plan_step", "ILpStep").parent("ParILpStep", "SnpLpStep").parent("ILoadPlan", "SnpLoadPlan")
                .name("LpStepName").ref("ILpStepExcept", "SnpLpStep")
                .about("Steps of load plans: serial and parallel groups, scenario runs, variables, exceptions.", "One step.")
                .m("LpStepType", "SE serial, PA parallel, RS run scenario, and other ODI codes.").m("StepOrder", "The order among its siblings.")
                .m("ScenName", "For a run-scenario step: the scenario it runs.").m("ScenVersion", "Its version (-1 for the latest).");
        c("SnpVar", "odi_variables", "odi_variable", "IVar").parent("IProject", "SnpProject").global().name("VarName")
                .about("Variables, of a project or global.", "One variable.");
        c("SnpSequence", "odi_sequences", "odi_sequence", "SeqId").parent("IProject", "SnpProject").global().name("SeqName")
                .about("Sequences, of a project or global.", "One sequence.");
        c("SnpUfunc", "odi_user_functions", "odi_user_function", "IUfunc").parent("IProject", "SnpProject").global().name("UfuncName")
                .about("User functions, of a project or global.", "One user function.");
        c("SnpUfuncImpl", "odi_function_impls", "odi_function_impl", "IUfuncImpl").parent("IUfunc", "SnpUfunc").technologies()
                .about("Implementations of user functions, per technology.", "One implementation.");
        c("SnpUfuncTechno", "odi_function_technologies", "odi_function_technology", null).parent("IUfuncImpl", "SnpUfuncImpl").name("TechIntName")
                .about("The technologies each implementation is for.", "One technology of one implementation.");
        c("SnpReferencedObject", "odi_referenced_objects", "odi_referenced_object", "IObject").name("ObjectAKasString")
                .about("Objects the export refers to but does not hold.", "One referenced object.");
    }

    static List<OdiClass> all() {
        return Collections.unmodifiableList(new ArrayList<>(CLASSES.values()));
    }

    static boolean isTextRefField(String cls, String field, String type) {
        return type.endsWith("DbInt") && field.contains("Txt") && !field.equals("ITxtOrig") && !field.endsWith("Nb")
                && !(TEXT_CLASSES.contains(cls) && field.equals("ITxt"));
    }
}
