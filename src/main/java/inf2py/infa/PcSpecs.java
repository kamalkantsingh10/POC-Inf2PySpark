package inf2py.infa;

import inf2py.core.ColumnDef;
import inf2py.core.TableDef;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Every PowerCenter element read into a native table (layer infa), declared once. The tables, their columns
 * and the schema files all come from here. Attributes are taken as the export names them in powrmart.dtd.
 */
public final class PcSpecs {

    private static final List<ElementSpec> SPECS = new ArrayList<>();

    private PcSpecs() {
    }

    /** Builder for one spec, so each declaration reads as a short paragraph. */
    private static final class B {
        final String tag;
        final String parents;
        final String table;
        final String kind;
        String description = "";
        String rowMeaning = "";
        List<String> names = List.of("NAME");
        String pairName = "";
        String pairValue = "";
        final List<AttrCol> attrs = new ArrayList<>();
        final List<ColumnDef> extra = new ArrayList<>();

        B(String tag, String parents, String table, String kind) {
            this.tag = tag;
            this.parents = parents;
            this.table = table;
            this.kind = kind;
        }

        B about(String what, String oneRow) {
            description = what;
            rowMeaning = oneRow;
            return this;
        }

        B names(String... attributes) {
            names = Arrays.asList(attributes);
            return this;
        }

        B pair(String name, String value) {
            pairName = name;
            pairValue = value;
            return this;
        }

        B a(String attribute, String meaning) {
            attrs.add(new AttrCol(attribute, meaning));
            return this;
        }

        void add() {
            SPECS.add(new ElementSpec(tag, parents, table, kind, description, rowMeaning, names, pairName, pairValue,
                    attrs, extra));
        }
    }

    private static B spec(String tag, String parents, String table, String kind) {
        return new B(tag, parents, table, kind);
    }

    static {
        // ---- Story 1.4: repository, folders, sources, targets, shortcuts ----
        spec("REPOSITORY", "POWERMART", "repositories", "repository")
                .about("The PowerCenter repositories the export files come from.", "One repository named in an export file.")
                .a("NAME", "The repository's name.")
                .a("VERSION", "The repository's version number.")
                .a("CODEPAGE", "The repository's code page.")
                .a("DATABASETYPE", "The database the repository is kept in.").add();
        spec("FOLDER", "REPOSITORY", "folders", "folder")
                .about("The repository folders exported.", "One folder.")
                .a("NAME", "The folder's name.")
                .a("GROUP", "The folder's group.")
                .a("OWNER", "The folder's owner.")
                .a("SHARED", "SHARED when other folders may hold shortcuts to its objects, else NOTSHARED.")
                .a("DESCRIPTION", "The folder's description.")
                .a("PERMISSIONS", "The folder's permissions string.")
                .a("UUID", "The folder's unique identifier in the repository (never used in Row identifiers).").add();
        spec("SOURCE", "FOLDER", "sources", "source")
                .about("Source definitions: the tables and files mappings read.", "One source definition in one folder.")
                .names("DBDNAME", "NAME")
                .a("NAME", "The source's name.")
                .a("DBDNAME", "The source database definition (DBD) it belongs to.")
                .a("DATABASETYPE", "The source's database or file type.")
                .a("OWNERNAME", "The schema or owner of the source table.")
                .a("BUSINESSNAME", "The source's business name.")
                .a("DESCRIPTION", "The source's description.")
                .a("OBJECTVERSION", "The object's version.")
                .a("VERSIONNUMBER", "The object's version number in the repository.").add();
        spec("SOURCEFIELD", "SOURCE", "source_fields", "source_field")
                .about("The columns of each source definition.", "One column of one source.")
                .a("NAME", "The column's name.")
                .a("FIELDNUMBER", "The column's position in the source, from 1.")
                .a("DATATYPE", "The column's data type as the source defines it.")
                .a("PRECISION", "The column's precision or length.")
                .a("SCALE", "The column's scale.")
                .a("LENGTH", "The column's length.")
                .a("PHYSICALLENGTH", "The column's physical length.")
                .a("OFFSET", "The column's offset in a fixed-width record.")
                .a("PHYSICALOFFSET", "The column's physical offset.")
                .a("NULLABLE", "NULL when the column may be empty, NOTNULL when it may not.")
                .a("KEYTYPE", "PRIMARY KEY, FOREIGN KEY, PRIMARY/FOREIGN KEY or NOT A KEY.")
                .a("BUSINESSNAME", "The column's business name.")
                .a("DESCRIPTION", "The column's description.")
                .a("FIELDPROPERTY", "A field property flag.")
                .a("FIELDTYPE", "The field type, such as ELEMITEM.")
                .a("HIDDEN", "YES when the column is hidden.")
                .a("LEVEL", "The level for a COBOL-style hierarchy.")
                .a("OCCURS", "The OCCURS count for a COBOL-style array.")
                .a("PICTURETEXT", "The COBOL picture clause.")
                .a("USAGE_FLAGS", "Usage flags.").add();
        spec("TARGET", "FOLDER", "targets", "target")
                .about("Target definitions: the tables and files mappings write.", "One target definition in one folder.")
                .a("NAME", "The target's name.")
                .a("DATABASETYPE", "The target's database or file type.")
                .a("BUSINESSNAME", "The target's business name.")
                .a("DESCRIPTION", "The target's description.")
                .a("CONSTRAINT", "Constraints on the target table.")
                .a("TABLEOPTIONS", "Table options for creating the target.")
                .a("TABLESPACE", "The tablespace of the target table.")
                .a("OBJECTVERSION", "The object's version.")
                .a("VERSIONNUMBER", "The object's version number in the repository.").add();
        spec("TARGETFIELD", "TARGET", "target_fields", "target_field")
                .about("The columns of each target definition.", "One column of one target.")
                .a("NAME", "The column's name.")
                .a("FIELDNUMBER", "The column's position in the target, from 1.")
                .a("DATATYPE", "The column's data type.")
                .a("PRECISION", "The column's precision or length.")
                .a("SCALE", "The column's scale.")
                .a("NULLABLE", "NULL when the column may be empty, NOTNULL when it may not.")
                .a("KEYTYPE", "PRIMARY KEY, FOREIGN KEY, PRIMARY/FOREIGN KEY or NOT A KEY.")
                .a("BUSINESSNAME", "The column's business name.")
                .a("DESCRIPTION", "The column's description.")
                .a("PICTURETEXT", "The COBOL picture clause.").add();
        B shortcut = spec("SHORTCUT", "FOLDER", "shortcuts", "shortcut")
                .about("Shortcuts: objects in this folder that stand for an object in another folder or repository.",
                        "One shortcut.")
                .a("NAME", "The shortcut's own name.")
                .a("OBJECTTYPE", "The type of object it points at, such as SOURCE, TARGET, MAPPLET or TRANSFORMATION.")
                .a("OBJECTSUBTYPE", "The subtype of that object.")
                .a("FOLDERNAME", "The folder holding the object it points at.")
                .a("REFOBJECTNAME", "The name of the object it points at.")
                .a("DBDNAME", "For a source, the database definition of the object it points at.")
                .a("REFERENCEDDBD", "The referenced database definition, as exported.")
                .a("REFERENCETYPE", "LOCAL for an object in the same repository, GLOBAL for one in another repository.")
                .a("REPOSITORYNAME", "The repository holding the object it points at.")
                .a("COMMENTS", "Comments.")
                .a("VERSIONNUMBER", "The shortcut's version number.");
        shortcut.extra.add(ColumnDef.of("ref_object_id",
                "The Row identifier of the object the shortcut points at, when it is in this estate; else empty and an errors.csv row explains why."));
        shortcut.add();

        // ---- Story 1.5: mappings, mapplets, instances, transformations, ports, connectors ----
        spec("MAPPING", "FOLDER", "mappings", "mapping")
                .about("Mappings: the data flows from sources through transformations to targets.", "One mapping.")
                .a("NAME", "The mapping's name.")
                .a("DESCRIPTION", "The mapping's description.")
                .a("ISVALID", "YES when PowerCenter last saw the mapping as valid.")
                .a("OBJECTVERSION", "The object's version.")
                .a("VERSIONNUMBER", "The object's version number in the repository.").add();
        spec("MAPPLET", "FOLDER", "mapplets", "mapplet")
                .about("Mapplets: reusable pieces of mapping logic used inside mappings.", "One mapplet.")
                .a("NAME", "The mapplet's name.")
                .a("DESCRIPTION", "The mapplet's description.")
                .a("ISVALID", "YES when PowerCenter last saw the mapplet as valid.")
                .a("OBJECTVERSION", "The object's version.")
                .a("VERSIONNUMBER", "The object's version number in the repository.").add();
        spec("TRANSFORMATION", "FOLDER|MAPPING|MAPPLET", "transformations", "transformation")
                .about("Transformations: in a mapping or mapplet, or reusable at folder level.",
                        "One transformation (Source Qualifier, Expression, Filter, Joiner, Lookup Procedure, Router, Aggregator, ...).")
                .a("NAME", "The transformation's name.")
                .a("TYPE", "The transformation type, such as Expression, Filter, Joiner, Lookup Procedure, Router, Source Qualifier, Java.")
                .a("DESCRIPTION", "The transformation's description.")
                .a("REUSABLE", "YES for a reusable transformation.")
                .a("OBJECTVERSION", "The object's version.")
                .a("VERSIONNUMBER", "The object's version number in the repository.").add();
        spec("TABLEATTRIBUTE", "TRANSFORMATION", "transformation_attributes", "transformation_attribute")
                .about("Properties of transformations: SQL overrides, filter and join conditions, lookup tables and conditions, tracing levels.",
                        "One named property of one transformation, with its value exactly as exported.")
                .pair("NAME", "VALUE")
                .a("NAME", "The property's name, such as Sql Query, Source Filter, User Defined Join, Filter Condition, Join Condition, Lookup condition, Lookup table name, Lookup Sql Override, Update Strategy Expression.")
                .a("VALUE", "The property's value, exactly as exported (AD-7).").add();
        spec("TRANSFORMFIELD", "TRANSFORMATION", "ports", "port")
                .about("Ports of transformations: their type, data type and expression.", "One port of one transformation.")
                .a("NAME", "The port's name.")
                .a("PORTTYPE", "INPUT, OUTPUT, INPUT/OUTPUT, VARIABLE, LOOKUP/OUTPUT, RETURN/LOOKUP/OUTPUT and similar.")
                .a("DATATYPE", "The port's data type.")
                .a("PRECISION", "The port's precision or length.")
                .a("SCALE", "The port's scale.")
                .a("EXPRESSION", "The port's expression, exactly as exported (AD-7); for a pass-through port usually the port's own name.")
                .a("EXPRESSIONTYPE", "The expression's type, such as GENERAL or GROUPBY.")
                .a("DEFAULTVALUE", "The default value used when the input is null or the expression fails.")
                .a("GROUP", "For Router, Union and similar: the group the port belongs to.")
                .a("REF_FIELD", "For a Router or Union output port: the input port it comes from.")
                .a("DESCRIPTION", "The port's description.")
                .a("OCCURS", "The OCCURS count.")
                .a("PICTURETEXT", "The picture clause.").add();
        spec("TABLEATTRIBUTE", "TRANSFORMFIELD", "port_table_attributes", "port_table_attribute")
                .about("Properties attached to single ports through TABLEATTRIBUTE elements.", "One named property of one port.")
                .pair("NAME", "VALUE")
                .a("NAME", "The property's name.")
                .a("VALUE", "The property's value, exactly as exported (AD-7).").add();
        spec("TRANSFORMFIELDATTR", "TRANSFORMFIELD", "port_attributes", "port_attribute")
                .about("Port attributes: settings on single ports, such as sort keys or lookup flags.", "One named attribute of one port.")
                .pair("NAME", "VALUE")
                .a("NAME", "The attribute's name.")
                .a("VALUE", "The attribute's value, exactly as exported.").add();
        spec("GROUP", "TRANSFORMATION", "transformation_groups", "transformation_group")
                .about("Groups of Router, Union, Joiner and similar transformations, with a Router group's filter condition.",
                        "One group of one transformation.")
                .a("NAME", "The group's name.")
                .a("TYPE", "INPUT, OUTPUT or OUTPUT/DEFAULT.")
                .a("ORDER", "The group's order.")
                .a("EXPRESSION", "For a Router output group: the condition a row must meet, exactly as exported.")
                .a("DESCRIPTION", "The group's description.").add();
        B instance = spec("INSTANCE", "MAPPING|MAPPLET", "instances", "instance")
                .about("Instances placed in mappings and mapplets: each names the source, target, transformation or mapplet it uses.",
                        "One instance in one mapping or mapplet.")
                .a("NAME", "The instance's name, as connectors refer to it.")
                .a("TYPE", "SOURCE, TARGET, TRANSFORMATION or MAPPLET.")
                .a("TRANSFORMATION_NAME", "The name of the source, target, transformation or mapplet it uses.")
                .a("TRANSFORMATION_TYPE", "That object's type, such as Source Definition, Target Definition, Expression, Mapplet.")
                .a("REUSABLE", "YES when it uses a reusable transformation defined at folder level.")
                .a("DBDNAME", "For a source instance: the source's database definition.")
                .a("DESCRIPTION", "The instance's description.");
        instance.extra.add(ColumnDef.of("ref_object_id",
                "The Row identifier of the object the instance uses, when it is in this estate; else empty and an errors.csv row explains why."));
        instance.add();
        spec("ASSOCIATED_SOURCE_INSTANCE", "INSTANCE", "instance_sources", "instance_source")
                .about("For a Source Qualifier instance: the source instances it reads.", "One source instance read by one Source Qualifier instance.")
                .a("NAME", "The name of the source instance.").add();
        spec("CONNECTOR", "MAPPING|MAPPLET", "connectors", "connector")
                .about("Port-to-port links inside a mapping or mapplet: the data flow.", "One link from one port of one instance to one port of another.")
                .names("FROMINSTANCE", "FROMFIELD", "TOINSTANCE", "TOFIELD")
                .a("FROMINSTANCE", "The instance the data comes from.")
                .a("FROMFIELD", "The port or column it comes from.")
                .a("FROMINSTANCETYPE", "The type of that instance.")
                .a("TOINSTANCE", "The instance the data goes to.")
                .a("TOFIELD", "The port or column it goes to.")
                .a("TOINSTANCETYPE", "The type of that instance.").add();
        spec("TARGETLOADORDER", "MAPPING|MAPPLET", "target_load_orders", "target_load_order")
                .about("The order in which a mapping loads its targets.", "One target instance and its place in the load order.")
                .names("TARGETINSTANCE")
                .a("TARGETINSTANCE", "The target instance.")
                .a("ORDER", "Its place in the load order.").add();
        spec("MAPPINGVARIABLE", "MAPPING|MAPPLET", "mapping_variables", "mapping_variable")
                .about("Mapping parameters and variables ($$NAME) with their defaults.", "One parameter or variable of one mapping or mapplet.")
                .pair("NAME", "DEFAULTVALUE")
                .a("NAME", "The parameter's or variable's name, such as $$LAST_RUN_DATE.")
                .a("ISPARAM", "YES for a parameter (fixed for a run), NO for a variable (may change during a run).")
                .a("DATATYPE", "Its data type.")
                .a("PRECISION", "Its precision.")
                .a("SCALE", "Its scale.")
                .a("DEFAULTVALUE", "Its default value, used when no parameter file sets it; empty when withheld.")
                .a("AGGFUNCTION", "For a variable: how its final value is kept (MAX, MIN, COUNT).")
                .a("ISEXPRESSIONVARIABLE", "YES when it holds an expression.")
                .a("USERDEFINED", "YES when a person defined it.")
                .a("DESCRIPTION", "Its description.").add();

        // ---- Story 1.6: sessions, workflows, worklets, tasks, links, connections ----
        B session = spec("SESSION", "FOLDER|WORKFLOW|WORKLET", "sessions", "session")
                .about("Sessions: each runs one mapping, with its connections and overrides.", "One session, reusable (in a folder) or not (in a workflow or worklet).")
                .a("NAME", "The session's name.")
                .a("MAPPINGNAME", "The mapping the session runs.")
                .a("DESCRIPTION", "The session's description.")
                .a("ISVALID", "YES when PowerCenter last saw the session as valid.")
                .a("REUSABLE", "YES for a reusable session.")
                .a("SORTORDER", "The sort order used.")
                .a("VERSIONNUMBER", "The session's version number.");
        session.extra.add(ColumnDef.of("mapping_id", "The Row identifier of the mapping it runs, when it is in this estate; else empty and an errors.csv row explains why."));
        session.add();
        spec("SESSIONEXTENSION", "SESSION", "session_extensions", "session_extension")
                .about("Readers and writers a session uses for its source and target instances.", "One reader or writer of one instance in one session.")
                .names("SINSTANCENAME", "TYPE")
                .a("SINSTANCENAME", "The instance of the mapping the reader or writer serves.")
                .a("TYPE", "READER or WRITER.")
                .a("NAME", "The reader's or writer's name, such as Relational Reader.")
                .a("SUBTYPE", "Its subtype.")
                .a("TRANSFORMATIONTYPE", "The type of the instance.")
                .a("DSQINSTNAME", "The Source Qualifier instance it reads through.")
                .a("DSQINSTTYPE", "The type of that Source Qualifier.").add();
        spec("CONNECTIONREFERENCE", "SESSIONEXTENSION", "connection_references", "connection_reference")
                .about("The connections sessions use for their readers and writers.", "One connection used by one reader or writer.")
                .names("CNXREFNAME")
                .a("CNXREFNAME", "The connection reference's name, such as DB Connection.")
                .a("CONNECTIONNAME", "The connection object's name, or a variable such as $DBConnection_SRC.")
                .a("CONNECTIONTYPE", "The connection type, such as Relational.")
                .a("CONNECTIONSUBTYPE", "The connection subtype.")
                .a("CONNECTIONNUMBER", "The connection's number.")
                .a("VARIABLE", "The connection variable, when one is used.").add();
        spec("SESSTRANSFORMATIONINST", "SESSION", "session_instances", "session_instance")
                .about("Per-instance settings inside a session: overrides of SQL, filters and properties (in their ATTRIBUTE rows).",
                        "One mapping instance as configured in one session.")
                .names("SINSTANCENAME")
                .a("SINSTANCENAME", "The mapping instance.")
                .a("TRANSFORMATIONNAME", "The transformation it uses.")
                .a("TRANSFORMATIONTYPE", "That transformation's type.")
                .a("PIPELINE", "The pipeline number.")
                .a("STAGE", "The stage number.")
                .a("PARTITIONTYPE", "The partition type.")
                .a("ISREPARTITIONPOINT", "YES when the instance is a repartition point.").add();
        spec("CONFIGREFERENCE", "SESSION", "config_references", "config_reference")
                .about("The session configuration objects sessions use.", "One configuration used by one session.")
                .names("TYPE", "REFOBJECTNAME")
                .a("TYPE", "The configuration type, such as Session config.")
                .a("REFOBJECTNAME", "The configuration object's name.").add();
        spec("CONFIG", "FOLDER", "session_configs", "session_config")
                .about("Session configuration objects: shared run settings such as commit interval and error handling.", "One configuration object.")
                .a("NAME", "The configuration's name.")
                .a("DESCRIPTION", "Its description.")
                .a("OBJECTVERSION", "The object's version.")
                .a("VERSIONNUMBER", "Its version number.").add();
        spec("ATTRIBUTE", "CONFIG|SESSION|SESSTRANSFORMATIONINST|SESSIONEXTENSION|CONNECTIONREFERENCE|TASK|WORKFLOW|WORKLET|SCHEDULEINFO|DBCONNECTION|FTPCONNECTION",
                "attributes", "attribute")
                .about("Named settings of sessions, session instances (overrides such as Sql Query and Source Filter), configurations, tasks, workflows and connections.",
                        "One named setting of one object, with its value exactly as exported.")
                .pair("NAME", "VALUE")
                .a("NAME", "The setting's name, such as Parameter Filename, Sql Query, Source Filter, Treat source rows as, Commit Interval.")
                .a("VALUE", "The setting's value, exactly as exported (AD-7); empty when withheld.").add();
        spec("TASK", "FOLDER|WORKFLOW|WORKLET", "tasks", "task")
                .about("Tasks other than sessions: Command, Email, Decision, Assignment, Timer, Event Wait, Control.", "One task.")
                .a("NAME", "The task's name.")
                .a("TYPE", "The task type, such as Command, Email, Decision, Assignment.")
                .a("DESCRIPTION", "The task's description.")
                .a("REUSABLE", "YES for a reusable task.")
                .a("VERSIONNUMBER", "Its version number.").add();
        spec("VALUEPAIR", "TASK", "task_values", "value_pair")
                .about("Values of tasks: the commands of a Command task, the assignments of an Assignment task.", "One named value of one task.")
                .pair("NAME", "VALUE")
                .a("NAME", "The value's name, such as the command's name.")
                .a("VALUE", "The value, such as the command line, exactly as exported (AD-7); empty when withheld.")
                .a("EXECORDER", "The order in which the values run.")
                .a("REVERSEASSIGNMENT", "For an Assignment task: YES when the assignment is reversed.").add();
        spec("WORKFLOW", "FOLDER", "workflows", "workflow")
                .about("Workflows: what runs, in which order, on which server and schedule.", "One workflow.")
                .a("NAME", "The workflow's name.")
                .a("DESCRIPTION", "Its description.")
                .a("ISENABLED", "YES when enabled.")
                .a("ISVALID", "YES when PowerCenter last saw it as valid.")
                .a("ISRUNNABLE", "YES when it can be run.")
                .a("ISSERVICE", "YES when it is a web service workflow.")
                .a("ISRUNNABLESERVICE", "YES when it is a runnable service.")
                .a("SUSPEND_ON_ERROR", "YES when the workflow suspends instead of failing on an error.")
                .a("REUSABLE_SCHEDULER", "YES when it uses a reusable scheduler.")
                .a("SCHEDULERNAME", "The scheduler's name.")
                .a("SCHEDULERDBNAME", "The scheduler's database name.")
                .a("SERVERNAME", "The Integration Service it runs on.")
                .a("SERVER_DOMAINNAME", "The domain of that service.")
                .a("TASKS_MUST_RUN_ON_SERVER", "YES when every task must run on that service.")
                .a("VERSIONNUMBER", "Its version number.").add();
        spec("WORKLET", "FOLDER|WORKFLOW|WORKLET", "worklets", "worklet")
                .about("Worklets: groups of tasks used inside workflows.", "One worklet, reusable (in a folder) or not (in a workflow).")
                .a("NAME", "The worklet's name.")
                .a("DESCRIPTION", "Its description.")
                .a("REUSABLE", "YES for a reusable worklet.")
                .a("VERSIONNUMBER", "Its version number.").add();
        B taskInstance = spec("TASKINSTANCE", "WORKFLOW|WORKLET", "task_instances", "task_instance")
                .about("Tasks placed in workflows and worklets: sessions, worklets and other tasks, with how a failure affects the parent.",
                        "One task instance in one workflow or worklet.")
                .a("NAME", "The task instance's name, as links refer to it.")
                .a("TASKNAME", "The session, worklet or task it runs.")
                .a("TASKTYPE", "Session, Worklet, Command, Start, Decision and so on.")
                .a("REUSABLE", "YES when it runs a reusable task.")
                .a("ISENABLED", "YES when enabled.")
                .a("FAIL_PARENT_IF_INSTANCE_FAILS", "YES when a failure of this task fails the workflow.")
                .a("FAIL_PARENT_IF_INSTANCE_DID_NOT_RUN", "YES when the workflow fails if this task did not run.")
                .a("TREAT_INPUTLINK_AS_AND", "YES when every input link must be true (AND), NO when one is enough (OR).")
                .a("DESCRIPTION", "Its description.");
        taskInstance.extra.add(ColumnDef.of("ref_object_id", "The Row identifier of the session, worklet or task it runs, when it is in this estate; else empty and an errors.csv row explains why (a Start task has none)."));
        taskInstance.add();
        spec("WORKFLOWLINK", "WORKFLOW|WORKLET", "workflow_links", "workflow_link")
                .about("Links between task instances: the run order and its conditions.", "One link from one task instance to another.")
                .names("FROMTASK", "TOTASK")
                .a("FROMTASK", "The task instance the link starts from.")
                .a("TOTASK", "The task instance it leads to.")
                .a("CONDITION", "The condition that must be true to follow the link, exactly as exported, such as $s_load.Status = SUCCEEDED.").add();
        spec("WORKFLOWVARIABLE", "WORKFLOW|WORKLET", "workflow_variables", "workflow_variable")
                .about("Workflow and worklet variables.", "One variable.")
                .pair("NAME", "DEFAULTVALUE")
                .a("NAME", "The variable's name.")
                .a("DATATYPE", "Its data type.")
                .a("DEFAULTVALUE", "Its default value; empty when withheld.")
                .a("ISPERSISTENT", "YES when its value is kept between runs.")
                .a("ISNULL", "YES when its default is null.")
                .a("USERDEFINED", "YES when a person defined it.")
                .a("DESCRIPTION", "Its description.").add();
        spec("SCHEDULER", "FOLDER|WORKFLOW", "schedulers", "scheduler")
                .about("Schedulers of workflows.", "One scheduler.")
                .a("NAME", "The scheduler's name.")
                .a("DESCRIPTION", "Its description.")
                .a("REUSABLE", "YES for a reusable scheduler.")
                .a("VERSIONNUMBER", "Its version number.").add();
        spec("SCHEDULEINFO", "SCHEDULER", "schedules", "schedule")
                .about("When a scheduler runs its workflow.", "The schedule of one scheduler.")
                .names()
                .a("SCHEDULETYPE", "ONDEMAND, CONTINUOUS, ONCE or CUSTOMIZED.").add();
        spec("RECURRING", "SCHEDULEINFO", "recurrences", "recurrence")
                .about("How a customised schedule repeats.", "The repeat rule of one schedule.")
                .names()
                .a("FREQUENCY", "How often it repeats.")
                .a("MONTHDAY", "The day of the month, for a monthly schedule.").add();
        spec("DBCONNECTION", "FOLDER", "db_connections", "db_connection")
                .about("Relational connection objects named in the export (passwords are never exported, and none is ever written).", "One connection object.")
                .a("NAME", "The connection's name.")
                .a("DBTYPE", "The database type.")
                .a("CONNECTSTRING", "The connect string.")
                .a("USERNAME", "The user name.")
                .a("CODEPAGE", "The code page.").add();
        spec("FTPCONNECTION", "FOLDER", "ftp_connections", "ftp_connection")
                .about("FTP connection objects named in the export.", "One FTP connection.")
                .a("NAME", "The connection's name.")
                .a("HOSTNAME", "The host.")
                .a("REMOTEDIRECTORY", "The remote directory.").add();
    }

    public static List<ElementSpec> all() {
        return Collections.unmodifiableList(SPECS);
    }

    /** The spec for an element under a parent element, or null when that element is not read into a table. */
    public static ElementSpec find(String tag, String parentTag) {
        for (ElementSpec spec : SPECS) {
            if (spec.tag.equals(tag) && spec.parentTags.contains(parentTag)) {
                return spec;
            }
        }
        return null;
    }

    /** How many tables the tag is read into (TABLEATTRIBUTE: two, by parent). */
    public static int tablesForTag(String tag) {
        java.util.Set<String> tables = new java.util.HashSet<>();
        for (ElementSpec spec : SPECS) {
            if (spec.tag.equals(tag)) {
                tables.add(spec.table.name);
            }
        }
        return tables.size();
    }

    /** The spec for a coverage key ("TAG" or "TAG under PARENT"), or null. */
    public static ElementSpec forCoverageKey(String key) {
        int under = key.indexOf(" under ");
        if (under < 0) {
            for (ElementSpec spec : SPECS) {
                if (spec.tag.equals(key)) {
                    return spec;
                }
            }
            return null;
        }
        return find(key.substring(0, under), key.substring(under + 7));
    }

    public static ElementSpec byTable(String table) {
        for (ElementSpec spec : SPECS) {
            if (spec.table.name.equals(table)) {
                return spec;
            }
        }
        throw new IllegalArgumentException("no spec for table " + table);
    }

    /** The native tables in declaration order, one per distinct table name. */
    public static List<TableDef> tables() {
        List<TableDef> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (ElementSpec spec : SPECS) {
            if (!seen.contains(spec.table.name)) {
                seen.add(spec.table.name);
                out.add(spec.table);
            }
        }
        return out;
    }
}
