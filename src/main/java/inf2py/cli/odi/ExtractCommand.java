package inf2py.cli.odi;

import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.Estate;
import inf2py.core.Kb;
import inf2py.core.Options;
import inf2py.core.Table;
import inf2py.core.TableDef;
import inf2py.core.Timestamps;
import inf2py.core.UsageException;
import inf2py.in.odi.OdiReader;
import inf2py.odi.OdiCoverage;
import inf2py.odi.OdiModel;
import inf2py.odi.OdiRecord;
import inf2py.odi.OdiShared;
import inf2py.out.KbWriter;
import inf2py.out.NotOurFolderException;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** {@code extract <estate folder> [--out <kb folder>] [--timestamp <value>]}: builds an ODI Knowledge Base (FR-2). */
public final class ExtractCommand implements Command {

    @Override
    public String usage() {
        return "extract <estate folder> [--out <kb folder>] [--timestamp <value>]";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        Options options = new Options(args, Set.of("out", "timestamp"));
        if (options.positional.size() != 1) {
            throw new UsageException("give exactly one estate folder");
        }
        Estate estate = Estate.open(Paths.get(options.positional.get(0)));
        Path out = Paths.get(options.get("out", inf2py.core.Layout.KB + estate.name));
        String timestamp = Timestamps.of(options);
        if (out.toAbsolutePath().normalize().startsWith(estate.folder)) {
            throw new UsageException("the output folder " + out + " is inside the estate; choose a folder outside it");
        }
        try {
            KbWriter.checkFolder(out);
        } catch (NotOurFolderException e) {
            throw new UsageException(e.getMessage());
        }
        Kb kb = new Kb(estate.name);
        OdiModel model = new OdiModel(kb);
        OdiReader reader = new OdiReader(kb, model);
        int skipped = 0;
        for (String file : estate.files()) {
            byte[] bytes = estate.bytes(file);
            if (file.toLowerCase(Locale.ROOT).endsWith(".xml")) {
                kb.manifest("source_file", file, Estate.sha256(bytes));
                reader.read(file, bytes);
            } else {
                kb.manifest("skipped_file", file, "not an ODI export");
                skipped++;
            }
        }
        for (OdiRecord r : model.records()) {
            if (r.cls.equals("DwgExportSummary")) {
                StringBuilder v = new StringBuilder();
                for (Map.Entry<String, String> e : r.values.entrySet()) {
                    v.append(v.length() == 0 ? "" : ";").append(e.getKey()).append('=').append(e.getValue());
                }
                kb.manifest("export_summary", r.file, v.toString());
            }
        }
        model.build();
        for (Map.Entry<String, Integer> e : model.unusedTexts().entrySet()) {
            String[] k = e.getKey().split("\u0000");
            kb.unparsed().row().set("file", k[1]).set("path", k[0] + " (no object points at it)").set("node_type", "class")
                    .set("count", e.getValue()).set("example", "").add();
        }
        OdiShared.build(kb);
        OdiCoverage.write(kb, reader.found, model);
        try {
            KbWriter.write(out, kb, "inf2py-odi", timestamp);
        } catch (NotOurFolderException e) {
            throw new UsageException(e.getMessage());
        }
        int rows = 0;
        for (Table table : kb.tables()) {
            if (!table.def.layer.equals(TableDef.RUN)) {
                rows += table.size();
            }
        }
        int errors = kb.errors().size();
        System.out.println("extract " + estate.name + ": read " + reader.filesRead() + " files, skipped " + skipped + ", "
                + rows + " rows, " + kb.unparsed().size() + " not-read rows, " + errors + " errors -> " + out);
        return errors == 0 ? Cli.OK : Cli.FINDINGS;
    }
}
