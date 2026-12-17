#!/usr/bin/env python3
"""The Knowledge Base as a SQLite database: load the CSV folders the jars write, and query them with SQL.

    python tools/kb.py load <folder>
    python tools/kb.py sql  <folder> "<one SELECT>" [--limit <n>] [--full] [--step 1]

<folder> is a Knowledge Base (knowledge/csv/infa) or a slice (infa/<group>/slice/<step>). The
database of knowledge/csv/<tool> is knowledge/kb/<tool>.sqlite. The database of a slice is the file beside
it with the same name, infa/<group>/slice/5.sqlite: never inside, because a gate fingerprints every file of
a slice.

The jars write the CSV files and the gates read them; a query reads only the database. sql loads the
database by itself when it is missing or no longer matches the CSV files.

Python 3.8 or later, standard library only. Exit codes: 0 done; 2 wrong usage, or a query that could not be run.
"""
import csv
import hashlib
import os
import sqlite3
import sys
import time
from urllib.request import pathname2url

VERSION = "1"
CUT = 300
SECONDS = 60
MAPPING = "hcm_mapping"

HELP = __doc__ + """
sql options:
  --limit <n>   rows to print (default 50); the count is always of all rows
  --full        print long values whole (default: cut at 300 characters)
  --step 1      needed to query a whole Knowledge Base: only step 1 (picking a group) may; every
                other step queries its own slice

Every column is text: CAST(x AS INTEGER) to sort or compare as numbers. Tables the loader adds:
  kb_tables                every table with its number of rows
  kb_ids                   every row identifier and the table it is a row of
  <table>__<column>        a column that holds a list separated by |, one entry to a row (row_id, position, value)
  hcm_mapping              in a slice of a group whose inputs/hcm/mapping.csv is there: the mapping the HCM
                           project returned, with final_fusion_table, final_fusion_column (the HCM team's
                           correction when it gave one) and citation ([map:...])

Start from the schema, not from memory:
  SELECT name, rows FROM kb_tables WHERE rows > 0
  SELECT column_name, meaning, ref_table, ref_column, note FROM schema WHERE table_name = '<table>'
"""


class Stop(Exception):
    """A wrong command line, or a state the command cannot work from."""


def quote(name):
    return '"' + name.replace('"', '""') + '"'


def cite(form, value):
    """The citation form of AD-13: inside it, ']' is written '\\]' and '\\' is written '\\\\'."""
    return "[%s:%s]" % (form, value.replace("\\", "\\\\").replace("]", "\\]"))


def read_csv(path):
    csv.field_size_limit(2 ** 31 - 1)
    with open(path, "r", encoding="utf-8", newline="") as handle:
        rows = list(csv.reader(handle))
    if not rows:
        raise Stop("%s is empty: it has no header row" % path)
    for number, row in enumerate(rows, start=1):
        if len(row) != len(rows[0]):
            raise Stop("%s: row %d has %d cells and the header has %d" % (path, number, len(row), len(rows[0])))
    return rows[0], rows[1:]


class Folder:
    """A Knowledge Base or slice folder, and its database."""

    def __init__(self, path):
        self.path = os.path.normpath(path)
        self.database = os.path.abspath(self.path) + ".sqlite"
        if not os.path.isfile(self.file("manifest")):
            raise Stop("%s is not a Knowledge Base or slice folder (no manifest.csv). Write it first with the "
                       "tool jar: extract for a Knowledge Base, slice for a slice" % path)
        self.manifest = read_csv(self.file("manifest"))[1]
        self.is_slice = any(row[0] == "slice" for row in self.manifest)
        parent, name = os.path.split(os.path.abspath(self.path))
        if not self.is_slice and os.path.basename(parent) == "csv":  # knowledge/csv/<tool>
            self.database = os.path.join(os.path.dirname(parent), "kb", name + ".sqlite")
        group = os.path.dirname(os.path.dirname(os.path.abspath(self.path)))
        mapping = os.path.join(group, "inputs", "hcm", "mapping.csv")
        self.mapping = mapping if self.is_slice and os.path.isfile(mapping) else None

    def file(self, table):
        return os.path.join(self.path, table + ".csv")

    def tables(self):
        """The tables of the folder, from its own schema, never from a directory listing."""
        header, rows = read_csv(self.file("schema_tables"))
        at = header.index("table_name")
        key = header.index("key_column")
        tables = {row[at]: row[key] for row in rows}
        for extra in ("units",):  # a slice's work list is written beside the tables, not in the schema
            if os.path.isfile(self.file(extra)):
                tables.setdefault(extra, "")
        return tables

    def fingerprint(self):
        """The content of every file loaded, so that no change can leave an old database in use."""
        digest = hashlib.sha256(("kb.py " + VERSION).encode("utf-8"))
        for path in [self.file(t) for t in sorted(self.tables())] + ([self.mapping] if self.mapping else []):
            if not os.path.isfile(path):
                raise Stop("%s is missing, and the schema lists it" % path)
            with open(path, "rb") as handle:
                digest.update(("\n%s " % os.path.basename(path)).encode("utf-8"))
                digest.update(hashlib.sha256(handle.read()).digest())
        return digest.hexdigest()


def load(folder):
    """Builds the database beside the old one, then puts it in its place: a failed load leaves the old one."""
    mark = folder.fingerprint()
    os.makedirs(os.path.dirname(folder.database), exist_ok=True)
    partial = folder.database + ".loading"
    if os.path.exists(partial):
        os.remove(partial)
    db = sqlite3.connect(partial)
    try:
        counts = fill(db, folder)
        db.execute("CREATE TABLE kb_tables (name TEXT, rows INTEGER)")
        db.executemany("INSERT INTO kb_tables VALUES (?, ?)", counts)
        db.execute("CREATE TABLE kb_load (fingerprint TEXT)")
        db.execute("INSERT INTO kb_load VALUES (?)", (mark,))
        db.commit()
    except BaseException:
        db.close()
        os.remove(partial)
        raise
    db.close()
    os.replace(partial, folder.database)
    return counts


def create(db, name, header, rows):
    db.execute("CREATE TABLE %s (%s)" % (quote(name), ", ".join(quote(c) + " TEXT" for c in header)))
    db.executemany("INSERT INTO %s VALUES (%s)" % (quote(name), ", ".join("?" * len(header))), rows)
    return name, len(rows)


def index(db, table, column):
    db.execute("CREATE INDEX %s ON %s (%s)" % (quote("ix_%s_%s" % (table, column)), quote(table), quote(column)))


def fill(db, folder):
    counts = []
    data = {}
    ids = []
    keys = folder.tables()
    for name, key in sorted(keys.items()):
        header, rows = data[name] = read_csv(folder.file(name))
        counts.append(create(db, name, header, rows))
        if key == "row_id":
            at = header.index(key)
            ids += [(row[at], name) for row in rows]
            index(db, name, key)
    counts.append(create(db, "kb_ids", ["id", "table_name"], ids))
    index(db, "kb_ids", "id")

    header, rows = data["schema"]
    for row in rows:
        column = dict(zip(header, row))
        table, name = column["table_name"], column["column_name"]
        if table not in data or name not in data[table][0]:
            continue
        if column["ref_table"] and name != keys[table]:
            index(db, table, name)
        # The schema's own words say which columns hold a list.
        if keys[table] == "row_id" and ("separated by |" in column["meaning"] or "joined by |" in column["meaning"]):
            at, key = data[table][0].index(name), data[table][0].index("row_id")
            entries = [(r[key], str(n), value) for r in data[table][1] if r[at]
                       for n, value in enumerate(r[at].split("|"), start=1)]
            counts.append(create(db, table + "__" + name, ["row_id", "position", "value"], entries))
            index(db, table + "__" + name, "value")
    if folder.mapping:
        counts.append(load_mapping(db, folder.mapping))
    return counts


def load_mapping(db, path):
    """The HCM project's answer, as an input of the to-be: its rows, and what each one ends on."""
    header, rows = read_csv(path)
    for column in ("source_column_id", "fusion_table", "fusion_column", "decision", "correct_fusion_table",
                   "correct_fusion_column"):
        if column not in header:
            raise Stop("%s has no column %s" % (path, column))
    out = []
    for row in rows:
        m = dict(zip(header, row))
        fixed = "correct_" if m["correct_fusion_table"].strip() else ""
        out.append(row + [m[fixed + "fusion_table"].strip(), m[fixed + "fusion_column"].strip(),
                          cite("map", m["source_column_id"])])
    made = create(db, MAPPING, header + ["final_fusion_table", "final_fusion_column", "citation"], out)
    index(db, MAPPING, "source_column_id")
    return made


def connect(folder):
    return sqlite3.connect("file:" + pathname2url(folder.database) + "?mode=ro", uri=True)


def is_current(folder):
    if not os.path.isfile(folder.database):
        return False
    try:
        db = connect(folder)
        try:
            return db.execute("SELECT fingerprint FROM kb_load").fetchone() == (folder.fingerprint(),)
        finally:
            db.close()
    except sqlite3.Error:
        return False


def authorize(action, arg1, arg2, database, source):
    allowed = (sqlite3.SQLITE_SELECT, sqlite3.SQLITE_READ, sqlite3.SQLITE_FUNCTION, 33)  # 33: SQLITE_RECURSIVE
    if action not in allowed or (action == sqlite3.SQLITE_FUNCTION and arg2 == "load_extension"):
        return sqlite3.SQLITE_DENY
    return sqlite3.SQLITE_OK


def query(db, statement):
    """(column names, all rows) of one read-only statement."""
    ends = time.time() + SECONDS
    db.set_authorizer(authorize)
    db.set_progress_handler(lambda: 1 if time.time() > ends else 0, 100000)
    try:
        cursor = db.execute(statement)
        if cursor.description is None:
            raise Stop("give one SELECT (or WITH ... SELECT)")
        return [d[0] for d in cursor.description], cursor.fetchall()
    except (sqlite3.Error, sqlite3.Warning) as error:
        message = str(error)
        if "not authorized" in message or "prohibited" in message:
            raise Stop("refused: sql runs one SELECT and changes nothing")
        if "interrupted" in message:
            raise Stop("the query ran for more than %d seconds and was stopped: narrow it" % SECONDS)
        if "no such table" in message:
            message += "\nthe tables:  SELECT name, rows FROM kb_tables"
        elif "no such column" in message:
            message += "\na table's columns:  SELECT column_name, meaning FROM schema WHERE table_name = '<table>'"
        raise Stop(message)
    finally:
        db.set_authorizer(None)
        db.set_progress_handler(None, 0)


def show(value, ids, full):
    if value is None:
        return "(null)"
    text = str(value)
    if text in ids:
        return cite("kb", text)
    if text == "":
        return "(empty)"
    if not full and len(text) > CUT:
        return text[:CUT] + " ... (%d characters in all; --full shows them)" % len(text)
    return text


def known_ids(db, rows):
    values = sorted({v for row in rows for v in row if isinstance(v, str) and v})
    found = set()
    for start in range(0, len(values), 400):
        part = values[start:start + 400]
        found.update(r[0] for r in db.execute(
            "SELECT id FROM kb_ids WHERE id IN (%s)" % ", ".join("?" * len(part)), part))
    return found


def option(argv, name):
    if name not in argv:
        return None
    at = argv.index(name)
    if at + 1 >= len(argv):
        raise Stop("%s needs a value" % name)
    value = argv[at + 1]
    del argv[at:at + 2]
    return value


def command_load(argv):
    if len(argv) != 1:
        raise Stop("usage: python tools/kb.py load <folder>")
    folder = Folder(argv[0])
    counts = load(folder)
    print("loaded %s: %d tables, %d rows" % (folder.database, len(counts), sum(n for _, n in counts)))


def command_sql(argv):
    limit = option(argv, "--limit") or "50"
    step = option(argv, "--step")
    full = "--full" in argv
    if full:
        argv.remove("--full")
    if len(argv) != 2 or not limit.isdigit():
        raise Stop("usage: python tools/kb.py sql <folder> \"<one SELECT>\" [--limit <n>] [--full] [--step 1]")
    folder = Folder(argv[0])
    if not folder.is_slice and step != "1":
        raise Stop("%s is a whole Knowledge Base: only step 1 queries it (--step 1); every other step queries its "
                   "slice, <tool>/<group>/slice/<step>" % argv[0])
    if not is_current(folder):
        load(folder)
        print("note: loaded %s from its CSV files" % folder.database)
    db = connect(folder)
    try:
        names, rows = query(db, argv[1])
        shown = rows[:int(limit)]
        ids = known_ids(db, shown)
    finally:
        db.close()
    for number, row in enumerate(shown, start=1):
        print("%d." % number)
        for name, value in zip(names, row):
            text = show(value, ids, full)
            # A value of several lines is printed between marks, exactly, as in a packet.
            print("   %s: %s" % (name, "<<<\n%s\n>>>" % text if "\n" in text or "\r" in text else text))
    print("rows: %d%s" % (len(rows), "" if len(shown) == len(rows) else " (showing %d; --limit shows more)" % len(shown)))
    if not rows:
        print("note: no row matched. That is not proof that the thing does not exist: check the spelling, the letter "
              "case, and the tables errors and unparsed.")
        if "[kb:" in argv[1]:
            print("note: in a query a row identifier is written without [kb: and ], and without the added backslashes.")


def main(argv):
    for stream in (sys.stdout, sys.stderr):
        stream.reconfigure(encoding="utf-8", errors="backslashreplace", newline="\n")
    commands = {"load": command_load, "sql": command_sql}
    if not argv or argv[0] not in commands or "--help" in argv:
        print(HELP)
        return 0 if "--help" in argv else 2
    try:
        commands[argv[0]](argv[1:])
    except Stop as stop:
        print("kb.py: %s" % stop, file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
