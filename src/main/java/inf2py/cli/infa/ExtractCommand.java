package inf2py.cli.infa;

import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.Estate;
import inf2py.core.Kb;
import inf2py.core.Options;
import inf2py.core.Timestamps;
import inf2py.core.UsageException;
import inf2py.in.powercenter.PcReader;
import inf2py.infa.Coverage;
import inf2py.infa.PcModel;
import inf2py.out.KbWriter;
import inf2py.out.NotOurFolderException;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** {@code extract <estate folder> [--out <kb folder>] [--timestamp <value>]}: builds a Knowledge Base (FR-1). */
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
            throw new UsageException("the output folder " + out + " is inside the estate; choose a folder outside it,"
                    + " or the next run would read its own output");
        }
        try {
            KbWriter.checkFolder(out);
        } catch (NotOurFolderException e) {
            throw new UsageException(e.getMessage());
        }

        Kb kb = new Kb(estate.name);
        PcReader reader = new PcReader(kb);
        int skipped = 0;
        int parameterFiles = 0;
        for (String file : estate.files()) {
            String lower = file.toLowerCase(Locale.ROOT);
            byte[] bytes = estate.bytes(file);
            if (lower.endsWith(".xml")) {
                kb.manifest("source_file", file, Estate.sha256(bytes));
                reader.read(file, bytes);
            } else if (PcModel.isParameterFile(lower)) {
                kb.manifest("source_file", file, Estate.sha256(bytes));
                PcModel.readParameterFile(kb, file, bytes, reader.found, reader.written);
                parameterFiles++;
            } else {
                kb.manifest("skipped_file", file, "not a PowerCenter export or parameter file");
                skipped++;
            }
        }
        PcModel.finish(kb);
        Coverage.write(kb, reader.found, reader.written, reader.merged);
        try {
            KbWriter.write(out, kb, "inf2py-infa", timestamp);
        } catch (NotOurFolderException e) {
            throw new UsageException(e.getMessage());
        }
        int rows = 0;
        for (inf2py.core.Table table : kb.tables()) {
            if (!table.def.layer.equals(inf2py.core.TableDef.RUN)) {
                rows += table.size();
            }
        }
        int errors = kb.errors().size();
        System.out.println("extract " + estate.name + ": read " + (reader.filesRead() + parameterFiles) + " files, skipped " + skipped
                + ", " + rows + " rows, " + kb.unparsed().size() + " not-read rows, " + errors + " errors -> " + out);
        return errors == 0 ? Cli.OK : Cli.FINDINGS;
    }
}
