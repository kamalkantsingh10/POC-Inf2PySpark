package inf2py.hcm;

import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.Layout;
import inf2py.core.UsageException;
import inf2py.gate.GroupFolder;
import inf2py.gate.Records;
import inf2py.gate.Steps;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code hcm-request <group folder>} (D129): run by a tool's team once gate 2 has passed and slice 4 is cut; when the
 * owner has not confirmed the handout yet (gate 3), it says so, because the list may still change. It writes
 * {@code handover/r12-columns.csv} in the group folder: every R12 column the group reads, with its table, column,
 * type and the mappings that read it, from the R12 list and {@code slice/4}. A person gives the file to the HCM team,
 * who copy it to {@code hcm/<group>/inputs/r12-columns.csv}; no HCM command reads a tool's folders.
 */
public final class RequestCommand implements Command {

    static final String FILE = Layout.HANDOVER + "r12-columns.csv";

    private final PrintStream out;

    public RequestCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public RequestCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "hcm-request <group folder of a tool, such as infa/group>";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        if (args.size() != 1 || args.get(0).startsWith("--")) {
            throw new UsageException("give one group folder");
        }
        GroupFolder group = GroupFolder.open(args.get(0));
        if (group.hcm) {
            throw new UsageException("hcm-request is run in a tool's group folder (infa/<group> or odi/<group>), not in hcm/"
                    + group.group);
        }
        List<String> problems = new ArrayList<>();
        for (String c : Records.check(group, Steps.get("2"))) {
            problems.add("step 2: " + c);
        }
        boolean confirmed = Records.check(group, Steps.get("3")).isEmpty();
        List<Inputs.R12Column> columns = problems.isEmpty() ? Inputs.group(group.folder, problems) : List.of();
        if (!problems.isEmpty()) {
            for (String p : problems) {
                out.println("  " + p);
            }
            out.println("hcm-request " + group.group + ": " + problems.size() + " problems; nothing written. The R12 columns go"
                    + " to the HCM team once gate 2 has passed and slice 4 is cut");
            return Cli.FINDINGS;
        }
        List<String[]> rows = new ArrayList<>();
        for (Inputs.R12Column c : columns) {
            rows.add(new String[] {c.id, c.sourceId, c.table, c.column, c.kbType, String.join("|", c.mappings)});
        }
        Path file = group.folder.resolve(FILE);
        CsvWriter.write(file, Inputs.REQUEST, rows);
        out.println("hcm-request " + group.group + ": " + rows.size() + " R12 columns -> " + file);
        if (!confirmed) {
            out.println("  gate 3 has not passed: the owner has not confirmed the handout, so this list may still change."
                    + " Run hcm-request again if it does; gate 5 checks the HCM mapping against the list as it is then");
        }
        out.println("  give this file to the HCM team, to be copied to " + Layout.HCM + "<group>/" + Layout.R12_REQUEST);
        return Cli.OK;
    }
}
