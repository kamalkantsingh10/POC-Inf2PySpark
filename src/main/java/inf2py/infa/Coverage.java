package inf2py.infa;

import inf2py.core.Kb;
import inf2py.core.RunTables;
import inf2py.core.Table;
import java.util.Map;
import java.util.TreeSet;

/** Writes coverage.csv (AD-6, FR-26): per element type, how many the files hold and how many rows were written. */
public final class Coverage {

    private Coverage() {
    }

    public static void write(Kb kb, Map<String, Integer> found, Map<String, Integer> written,
            Map<String, Integer> merged) {
        Table coverage = kb.has(RunTables.COVERAGE.name) ? kb.table(RunTables.COVERAGE.name) : kb.add(RunTables.COVERAGE);
        TreeSet<String> tags = new TreeSet<>(found.keySet());
        tags.addAll(written.keySet());
        for (String tag : tags) {
            int f = found.getOrDefault(tag, 0);
            int w = written.getOrDefault(tag, 0);
            int m = merged.getOrDefault(tag, 0);
            String table = tag.equals("POWERMART") ? RunTables.MANIFEST.name
                    : tag.equals("prm parameter") ? ParameterFiles.PARAMETERS.name : tableOf(tag);
            coverage.row().set("object_type", tag).set("table_name", table).set("found", f).set("written", w)
                    .set("merged", m).set("difference", f - w - m).add();
        }
    }

    private static String tableOf(String key) {
        ElementSpec spec = PcSpecs.forCoverageKey(key);
        return spec == null ? "" : spec.table.name;
    }
}
