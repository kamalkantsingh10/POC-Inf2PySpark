package inf2py.odi;

import inf2py.core.Kb;
import inf2py.core.RunTables;
import inf2py.core.Table;
import java.util.Map;
import java.util.TreeSet;

/** coverage.csv for an ODI estate (FR-26): per object class, how many the files hold and how many rows were written. */
public final class OdiCoverage {

    private OdiCoverage() {
    }

    public static void write(Kb kb, Map<String, Integer> found, OdiModel model) {
        Table coverage = kb.add(RunTables.COVERAGE);
        Map<String, Integer> usedTexts = model.usedTextCounts();
        int summaries = 0;
        for (OdiRecord r : model.records()) {
            summaries += r.cls.equals(OdiSpecs.SUMMARY_CLASS) ? 1 : 0;
        }
        for (String cls : new TreeSet<>(found.keySet())) {
            OdiClass spec = OdiSpecs.CLASSES.get(cls);
            int w;
            String table;
            if (spec != null) {
                w = model.written.getOrDefault(cls, 0);
                table = spec.altTable == null ? spec.table : "";
            } else if (OdiSpecs.TEXT_CLASSES.contains(cls)) {
                w = usedTexts.getOrDefault(cls, 0);
                table = "";
            } else if (cls.equals(OdiSpecs.SUMMARY_CLASS)) {
                w = summaries;
                table = RunTables.MANIFEST.name;
            } else if (cls.equals(OdiSpecs.XREF_CLASS)) {
                w = found.get(cls); // read and used to resolve internal numbers (D110); no table of its own
                table = "";
            } else {
                w = 0;
                table = "";
            }
            int m = model.merged.getOrDefault(cls, 0);
            int f = found.get(cls);
            coverage.row().set("object_type", cls).set("table_name", table).set("found", f).set("written", w).set("merged", m)
                    .set("difference", f - w - m).add();
        }
    }
}
