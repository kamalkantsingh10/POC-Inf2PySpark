# Workflow to execute

How to turn the raw Informatica and ODI files into two Knowledge Bases, and then get the list of every source table. Step 1 is Informatica and step 2 is ODI. They don't depend on each other, so you can run either one first. Both have the same steps, a to f. Steps a to e can be run today; you run them as commands. Step f is designed and not built yet: it will be one menu item on an agent, with no commands to run.

## The folders

```
knowledge/
  raw-inputs/
    infa/            the Informatica files you copy in      (1a)
    odi/             the ODI files you copy in              (2a)
  csv/
    infa/            CSV files made from them               (1b)
    odi/                                                    (2b)
  kb/
    infa.sqlite      the Informatica Knowledge Base         (1c)
    odi.sqlite       the ODI Knowledge Base                 (2c)
```

You only put files in `raw-inputs`. The commands write `csv` and `kb`, which are not kept in git and can be made again at any time.

| | Informatica | ODI | Result |
|---|---|---|---|
| a. Copy the raw files in | 1a | 2a | `knowledge/raw-inputs/<tool>/` |
| b. Create the CSV files | 1b | 2b | `knowledge/csv/<tool>/` |
| c. Create the Knowledge Base | 1c | 2c | `knowledge/kb/<tool>.sqlite` |
| d. Read the issues | 1d | 2d | Every issue explained |
| e. Check the Knowledge Base | 1e | 2e | The mappings and counts are right |
| f. Get the source table list (not built yet) | 1f | 2f | `source-tables.csv`, `source-columns.csv` |

## Before you start (once per machine)

You need Java 11 or later (a JDK, as the jars are built here) and Python 3.8 or later. Run everything from the project's top folder.

```bash
java -version
python3 -c "import sqlite3; print('sqlite3 is there')"
./build.sh jars
```

On Windows, use `build.cmd jars` instead of `./build.sh jars`, and `python` instead of `python3`. Copy files with Explorer, and read the exit code with `echo %ERRORLEVEL%`.

**Before the first real export:** `raw-inputs/infa` and `raw-inputs/odi` currently hold public sample files. Everything in a folder goes into the same Knowledge Base, so move the samples out first or they will be mixed with the real mappings. The project's own tests (`./build.sh` without `jars`) and the test groups need the samples, so do this in a separate copy of the project.

## Step 1: Informatica

### 1a. Copy the raw files in

Put these in `knowledge/raw-inputs/infa/`, in any sub-folders:

- The full PowerCenter repository export as XML, with its dependencies: mappings, sessions and workflows
- The parameter files (`.prm`) the sessions use

```bash
mkdir -p knowledge/raw-inputs/infa/parameters
cp /path/to/export/*.xml knowledge/raw-inputs/infa/
cp /path/to/parameters/*.prm knowledge/raw-inputs/infa/parameters/
```

**Done when:** the files are listed by `ls -R knowledge/raw-inputs/infa`. Don't edit them after copying.

### 1b. Create the CSV files

```bash
java -jar build/inf2py-infa.jar extract knowledge/raw-inputs/infa
```

This reads every file in the folder and writes one CSV per table to `knowledge/csv/infa/`.

**Done when:** it prints a line starting `extract infa: read ...` and the exit code (`echo $?`) is `0` or `3`.

| Exit code | Meaning | What to do |
|---|---|---|
| `0` | Done, no issues | Go to 1c |
| `3` | Done, with issues listed | Go to 1c, then read them in 1d |
| `2` | Wrong command or folder; nothing written | Fix it and run 1b again |

### 1c. Create the Knowledge Base

```bash
python3 tools/kb.py load knowledge/csv/infa
```

This loads the CSV files into one database, `knowledge/kb/infa.sqlite`.

**Done when:** it prints `loaded ... infa.sqlite` with the number of tables and rows.

### 1d. Read the issues

```bash
python3 tools/kb.py sql knowledge/csv/infa "SELECT kind, count(*) AS how_many FROM errors GROUP BY kind" --step 1
python3 tools/kb.py sql knowledge/csv/infa "SELECT kind, object_id, message FROM errors" --step 1 --limit 500
python3 tools/kb.py sql knowledge/csv/infa "SELECT * FROM unparsed" --step 1 --limit 500
```

`errors` is what should have been read and was not, or needs attention. `unparsed` is what is in the files and was not read.

The kinds seen so far on the samples:

| Kind | Meaning | What to do |
|---|---|---|
| `lineage_stops` | The logic is somewhere the export does not show, such as a stored procedure | Get the procedure's code; it is needed when the mapping is converted |
| `no_instances` | The export is incomplete for that mapping | Export the mapping again with its dependencies |
| `duplicate_identifier` | The same name appears more than once; every row is kept | Check that the same mapping was not exported twice |
| `sql_override` | A query was written by hand inside the mapping | Nothing to fix; it is explained later in the handout |
| `sql_pre_post` | SQL runs before or after the load | Nothing to fix; it is described later in the as-is |
| `unresolved_reference` | Something points to an object that is not in the export, such as a mapping a session runs | Export the object it names |

**Done when:** every issue is explained, or the missing file is added and 1b to 1d are run again.

### 1e. Check the Knowledge Base

```bash
python3 tools/kb.py sql knowledge/csv/infa "SELECT name, rows FROM kb_tables WHERE name IN ('entities', 'source_columns', 'target_columns', 'column_lineage')" --step 1
python3 tools/kb.py sql knowledge/csv/infa "SELECT name FROM objects WHERE kind = 'mapping' ORDER BY name" --step 1 --limit 500
```

**Done when:** the mappings you expect are listed, and none of the four counts is zero.

### 1f. Get the source table list (not built yet)

**You run no commands.** Open the source table agent (a copy of Mary, with her own menu), choose **Source table list** and say which tool: Informatica or ODI. The agent runs the scripts itself and does all of this:

1. **A script lists the tables and the SQL.** The tables come from the dependency records, which step 1b makes from the mapping XML, and from the table names of lookups. It also puts every piece of SQL on a worklist: SQL overrides (in the mapping and in the session), lookup queries, filters, joins, pre and post SQL, and stored procedure calls. The same SQL used in several places is listed once.
2. **The agent reads every piece of SQL**, not only the ones that look complex. For each, it records the tables and columns it reads, with a quote from the SQL that shows it. It works in small batches, so it can stop and continue later.
3. **A script checks the result** and writes the list. It checks that every piece was read, that every quote and table name really is in the SQL, and that no table was left out. The agent corrects what it finds.

The agent never guesses. It asks you when the SQL does not settle it: a table name filled in by a parameter (`$$TAB`), or a stored procedure whose code is not in the export.

The result:

- `source-tables.csv`: every table, which mappings read it, where it was found (mapping, lookup or SQL), and whether our own mappings also load it
- `source-columns.csv`: the columns of each table, with data types where the export gives them

**Done when:** the check finds nothing wrong and every open question is answered.

## Step 2: ODI

### 2a. Copy the raw files in

Put these in `knowledge/raw-inputs/odi/`, in any sub-folders:

- The full ODI 12c work repository export as XML: projects, models, mappings, packages, scenarios, load plans, knowledge modules, variables, sequences and user functions
- The master repository export (topology)

Take them from one repository where you can, not a mix of development and production.

```bash
mkdir -p knowledge/raw-inputs/odi
cp -R /path/to/export/. knowledge/raw-inputs/odi/
```

**Done when:** the files are listed by `ls -R knowledge/raw-inputs/odi`. Don't edit them after copying.

### 2b. Create the CSV files

```bash
java -jar build/inf2py-odi.jar extract knowledge/raw-inputs/odi
```

This reads every file in the folder and writes one CSV per table to `knowledge/csv/odi/`.

**Done when:** it prints a line starting `extract odi: read ...` and the exit code (`echo $?`) is `0` or `3`.

| Exit code | Meaning | What to do |
|---|---|---|
| `0` | Done, no issues | Go to 2c |
| `3` | Done, with issues listed | Go to 2c, then read them in 2d |
| `2` | Wrong command or folder; nothing written | Fix it and run 2b again |

### 2c. Create the Knowledge Base

```bash
python3 tools/kb.py load knowledge/csv/odi
```

This loads the CSV files into one database, `knowledge/kb/odi.sqlite`.

**Done when:** it prints `loaded ... odi.sqlite` with the number of tables and rows.

### 2d. Read the issues

```bash
python3 tools/kb.py sql knowledge/csv/odi "SELECT kind, count(*) AS how_many FROM errors GROUP BY kind" --step 1
python3 tools/kb.py sql knowledge/csv/odi "SELECT kind, object_id, message FROM errors" --step 1 --limit 500
python3 tools/kb.py sql knowledge/csv/odi "SELECT * FROM unparsed" --step 1 --limit 500
```

`errors` is what should have been read and was not, or needs attention. `unparsed` is what is in the files and was not read.

The kinds seen so far on the samples:

| Kind | Meaning | What to do |
|---|---|---|
| `lineage_break` | A mapping uses a function or sequence that is not in the export, such as `GET_BATCH_ID` | Export the global user functions and sequences too |
| `unresolved_reference` | Something points to an object that is not in the export, such as a scenario a load plan runs | Export the object it names |
| `map_reference_mismatch` | Inside the export, an object's number and its name point to different things, so the link is left open | Check that the files come from one repository and one export; if it stays, look the mapping up in ODI Studio |

**Done when:** every issue is explained, or the missing file is added and 2b to 2d are run again.

### 2e. Check the Knowledge Base

```bash
python3 tools/kb.py sql knowledge/csv/odi "SELECT name, rows FROM kb_tables WHERE name IN ('entities', 'source_columns', 'target_columns', 'column_lineage')" --step 1
python3 tools/kb.py sql knowledge/csv/odi "SELECT name FROM objects WHERE kind = 'odi_mapping' ORDER BY name" --step 1 --limit 500
```

**Done when:** the mappings you expect are listed, and none of the four counts is zero.

### 2f. Get the source table list (not built yet)

**You run no commands.** Open the source table agent (a copy of Mary, with her own menu), choose **Source table list** and say which tool: Informatica or ODI. The agent runs the scripts itself and does all of this:

1. **A script lists the tables and the SQL.** The tables come from the dependency records, which step 2b makes from the mapping XML. ODI also defines the warehouse tables, so only tables that something reads are listed as sources. It also puts every piece of SQL on a worklist: procedure commands, and any expression, filter, join or variable that holds a query. The same SQL used in several places is listed once.
2. **The agent reads every piece of SQL**, not only the ones that look complex. For each, it records the tables and columns it reads, with a quote from the SQL that shows it. It works in small batches, so it can stop and continue later.
3. **A script checks the result** and writes the list. It checks that every piece was read, that every quote and table name really is in the SQL, and that no table was left out. The agent corrects what it finds.

The agent never guesses. It asks you when the SQL does not settle it: a table name filled in by a variable (`#VAR`) or by ODI code (`<%=odiRef...%>`), or a procedure whose code is not in the export.

The result:

- `source-tables.csv`: every table, which mappings read it, where it was found (mapping or SQL), and whether our own mappings also load it
- `source-columns.csv`: the columns of each table, with data types where the export gives them

**Done when:** the check finds nothing wrong and every open question is answered.

## Running it again

New or corrected files: copy them in, then run b to e again for that tool. The same files always give the same rows.

For a very large export, give Java more memory, for example `java -Xmx4g -jar build/inf2py-infa.jar extract knowledge/raw-inputs/infa`.

## What comes next

The design of step f is in the PRD (FR-32) and the architecture (AD-25).

Step 3 creates the new source tables from the old-to-new mapping, which is filled in from the source list, step 4 writes the to-be, and step 5 writes the PySpark. They will be added here as they are built.
