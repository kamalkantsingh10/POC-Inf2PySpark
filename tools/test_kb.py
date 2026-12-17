"""Tests of tools/kb.py on a small hand-made slice. Run: python3 tools/test_kb.py"""
import csv
import os
import shutil
import sqlite3
import subprocess
import sys
import tempfile
import unittest

KB = os.path.join(os.path.dirname(os.path.abspath(__file__)), "kb.py")
MAP = ["source_column_id", "fusion_table", "fusion_column", "decision", "correct_fusion_table", "correct_fusion_column"]


def write(path, *rows):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="") as handle:
        csv.writer(handle, quoting=csv.QUOTE_ALL, lineterminator="\n").writerows(rows)


class KbTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.group = os.path.join(temp.name, "infa", "g")
        self.slice = os.path.join(self.group, "slice", "5")
        f = lambda t: os.path.join(self.slice, t + ".csv")
        write(f("manifest"), ["entry", "name", "value"], ["slice", "group", "g"])
        write(f("schema_tables"), ["table_name", "key_column"], ["entities", "row_id"], ["ports", "row_id"],
              ["schema", ""], ["schema_tables", "table_name"], ["manifest", ""])
        write(f("schema"), ["table_name", "column_name", "meaning", "ref_table"],
              ["entities", "mapping_ids", "The mappings, separated by |.", ""], ["ports", "entity_id", "Its entity.", "entities"])
        write(f("entities"), ["row_id", "mapping_ids"], ["e::1", "m::1|m::2"])
        write(f("ports"), ["row_id", "entity_id", "expression"], ["p::A[1]", "e::1", "  IIF(X,\n\t'a|b')  "], ["p::B", "e::1", ""])

    def run_kb(self, *args):
        run = subprocess.run([sys.executable, KB] + list(args), stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        return run.returncode, run.stdout.decode("utf-8"), run.stderr.decode("utf-8")

    def sql(self, statement, *more):
        return self.run_kb("sql", self.slice, statement, *more)

    def mapping(self, *rows):
        write(os.path.join(self.group, "inputs", "hcm", "mapping.csv"), MAP, *rows)

    def test_rows_are_cited_and_text_is_exact(self):
        code, out, err = self.sql("SELECT row_id, expression FROM ports WHERE row_id = 'p::A[1]'")
        self.assertEqual(0, code, err)
        self.assertIn("row_id: [kb:p::A[1\\]]", out)
        self.assertIn("<<<\n  IIF(X,\n\t'a|b')  \n>>>", out)
        self.assertIn("rows: 1", out)

    def test_the_database_is_beside_the_slice_not_in_it(self):
        before = sorted(os.listdir(self.slice))
        self.sql("SELECT 1")
        self.assertEqual(before, sorted(os.listdir(self.slice)))
        self.assertTrue(os.path.isfile(self.slice + ".sqlite"))

    def test_a_changed_csv_is_loaded_again_even_at_the_same_size(self):
        self.sql("SELECT 1")
        self.assertNotIn("note: loaded", self.sql("SELECT 1")[1])
        path = os.path.join(self.slice, "ports.csv")
        with open(path, encoding="utf-8", newline="") as handle:
            text = handle.read()
        with open(path, "w", encoding="utf-8", newline="") as handle:
            handle.write(text.replace("p::B", "p::C"))
        self.assertIn("[kb:p::C]", self.sql("SELECT row_id FROM ports")[1])

    def test_a_list_column_has_a_table_of_its_own(self):
        self.assertIn("rows: 2", self.sql("SELECT value FROM entities__mapping_ids WHERE row_id = 'e::1'")[1])

    def test_the_hcm_mapping_is_a_table_of_the_slice(self):
        self.assertEqual(2, self.sql("SELECT * FROM hcm_mapping")[0])
        self.mapping(["s::1", "T1", "C1", "ok", "", ""], ["s::2", "T1", "C2", "change", "T2", "C9"])
        code, out, err = self.sql("SELECT final_fusion_table || '.' || final_fusion_column AS ends_on, citation "
                                  "FROM hcm_mapping ORDER BY source_column_id")
        self.assertEqual(0, code, err)
        for text in ("T1.C1", "T2.C9", "[map:s::2]"):
            self.assertIn(text, out)
        self.mapping(["s::1", "T1", "C7", "ok", "", ""])
        self.assertIn("C7", self.sql("SELECT fusion_column FROM hcm_mapping")[1])

    def test_nothing_can_be_changed(self):
        self.sql("SELECT 1")
        for statement in ("DELETE FROM ports", "DROP TABLE ports", "PRAGMA user_version = 3", "ATTACH 'x' AS y",
                          "SELECT 1; SELECT 2", ""):
            self.assertEqual(2, self.sql(statement)[0], statement)
        with sqlite3.connect(self.slice + ".sqlite") as db:
            self.assertEqual((2,), db.execute("SELECT count(*) FROM ports").fetchone())
        db.close()

    def test_a_whole_knowledge_base_is_for_step_one_only(self):
        write(os.path.join(self.slice, "manifest.csv"), ["entry", "name", "value"], ["estate", "", "infa"])
        self.assertEqual(2, self.sql("SELECT 1")[0])
        self.assertEqual(0, self.sql("SELECT 1", "--step", "1")[0])

    def test_the_database_of_a_knowledge_base_is_in_the_kb_folder(self):
        knowledge = os.path.join(os.path.dirname(os.path.dirname(self.group)), "knowledge")
        folder = os.path.join(knowledge, "csv", "infa")
        shutil.copytree(self.slice, folder)
        write(os.path.join(folder, "manifest.csv"), ["entry", "name", "value"], ["estate", "", "infa"])
        self.assertEqual(0, self.run_kb("load", folder)[0])
        self.assertTrue(os.path.isfile(os.path.join(knowledge, "kb", "infa.sqlite")))
        self.assertEqual(["infa"], os.listdir(os.path.join(knowledge, "csv")))

    def test_a_failed_load_leaves_the_old_database(self):
        self.sql("SELECT 1")
        with open(os.path.join(self.slice, "ports.csv"), "a", encoding="utf-8") as handle:
            handle.write('"one cell"\n')
        self.assertEqual(2, self.run_kb("load", self.slice)[0])
        self.assertTrue(os.path.isfile(self.slice + ".sqlite"))
        self.assertFalse(os.path.exists(self.slice + ".sqlite.loading"))


if __name__ == "__main__":
    unittest.main()
