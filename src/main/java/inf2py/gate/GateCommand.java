package inf2py.gate;

import inf2py.core.Layout;
import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.UsageException;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * {@code gate <step> <group folder>} and {@code gate --check <step> <group folder>} (FR-24, AD-14, AD-15).
 *
 * <p>{@code gate} runs every check of the step and always writes {@code gate-<step>.csv}
 * ({@code finding_id, check, file, row_id, message}). With no findings it writes the step's record and record info;
 * with findings it removes any earlier record, so a step never passes on a record its files no longer match.
 * {@code gate --check} recomputes the fingerprints and exits 0 only when the record exists and nothing in scope
 * changed; otherwise it names what changed or is missing and exits 3. Neither ever changes an output.
 */
public final class GateCommand implements Command {

    static final List<String> FINDING_COLUMNS = List.of("finding_id", "check", "file", "row_id", "message");
    private final PrintStream out;

    public GateCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public GateCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "gate [--check] <step> <group folder> [--date yyyy-mm-dd]";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        boolean check = false;
        String date = "";
        List<String> positional = new ArrayList<>();
        for (int i = 0; i < args.size(); i++) {
            String a = args.get(i);
            if (a.equals("--check")) {
                check = true;
            } else if (a.equals("--date")) {
                if (i + 1 >= args.size() || !args.get(i + 1).matches("\\d{4}-\\d{2}-\\d{2}")) {
                    throw new UsageException("--date needs a date yyyy-mm-dd");
                }
                date = args.get(++i);
            } else if (a.startsWith("--")) {
                throw new UsageException("unknown option " + a);
            } else {
                positional.add(a);
            }
        }
        if (positional.size() != 2) {
            throw new UsageException("give a step and a group folder");
        }
        Steps.Step step = Steps.get(positional.get(0));
        if (!Steps.built(step.token)) {
            throw new UsageException("this version cannot gate step " + step.token + " yet: its checks come with the epic"
                    + " that builds the step");
        }
        GroupFolder group = GroupFolder.open(positional.get(1));
        group.mustHold(step);
        if (check) {
            List<String> changed = Records.check(group, step);
            if (changed.isEmpty()) {
                out.println("gate --check " + step.token + " " + group.group + ": record valid ("
                        + Records.recordHash(group, step.token) + ")");
                return Cli.OK;
            }
            for (String c : changed) {
                out.println("  " + c);
            }
            out.println("gate --check " + step.token + " " + group.group + ": " + changed.size()
                    + " differences; gate step " + step.token + " again before going on");
            return Cli.FINDINGS;
        }
        Checks checks = new Checks(group, step);
        checks.run(true);
        writeFindings(group, step, checks.findings);
        if (!checks.findings.isEmpty()) {
            Records.remove(group, step);
            for (Checks.Finding f : checks.findings) {
                out.println("  " + f.check + "  " + f.file + (f.rowId.isEmpty() ? "" : "  " + f.rowId) + "  " + f.message);
            }
            out.println("gate " + step.token + " " + group.group + ": " + checks.findings.size() + " findings -> "
                    + group.resolve(Layout.gateFindings(step.token)) + "; no record written");
            return Cli.FINDINGS;
        }
        Map<String, String> fingerprints = group.fingerprints(group.scope(step, checks.citedSupplied));
        String hash = Records.write(group, step, fingerprints,
                date.isEmpty() ? LocalDate.now(ZoneOffset.UTC).toString() : date);
        out.println("gate " + step.token + " " + group.group + ": passed, " + fingerprints.size() + " files recorded, record "
                + hash);
        return Cli.OK;
    }

    static void writeFindings(GroupFolder group, Steps.Step step, List<Checks.Finding> findings) throws IOException {
        List<String[]> rows = new ArrayList<>();
        int n = 1;
        for (Checks.Finding f : findings) {
            rows.add(new String[] {String.format("F%04d", n++), f.check, f.file, f.rowId, f.message});
        }
        CsvWriter.write(group.resolve(Layout.gateFindings(step.token)), FINDING_COLUMNS, rows);
    }
}
