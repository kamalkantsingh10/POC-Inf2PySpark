package inf2py.gate;

import inf2py.core.Layout;
import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.UsageException;
import inf2py.out.CsvWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code audit <group folder>} (FR-25, AD-14): for every step, recomputes its record without rewriting it, runs
 * the step's checks without writing gate files, and writes only {@code audit.csv}
 * ({@code step, state, record_hash, findings, message}), with each step's state: {@code passed}, {@code changed since},
 * {@code failed} or {@code not reached}. Exit code 3 when a step is changed since or failed.
 */
public final class AuditCommand implements Command {

    static final List<String> COLUMNS = List.of("step", "state", "record_hash", "findings", "message");
    private final PrintStream out;

    public AuditCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public AuditCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "audit <group folder>";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        if (args.size() != 1 || args.get(0).startsWith("--")) {
            throw new UsageException("give one group folder");
        }
        GroupFolder group = GroupFolder.open(args.get(0));
        List<String[]> rows = new ArrayList<>();
        boolean bad = false;
        for (String token : Steps.ORDER) {
            if (!Steps.built(token)) {
                continue;
            }
            Steps.Step step = Steps.get(token);
            if (step.hcm != group.hcm) {
                continue; // the other team gates it, in its own folder
            }
            String hash = Records.recordHash(group, token);
            if (Records.recorded(group, step) == null) {
                rows.add(new String[] {token, "not reached", "", "0", "no record: the step has not passed its gate"});
                continue;
            }
            List<String> changed = Records.check(group, step);
            Checks checks = new Checks(group, step);
            checks.run(true);
            if (!changed.isEmpty()) {
                bad = true;
                rows.add(new String[] {token, "changed since", hash, Integer.toString(checks.findings.size()), String.join("; ", changed)});
            } else if (!checks.findings.isEmpty()) {
                bad = true;
                List<String> msgs = new ArrayList<>();
                for (Checks.Finding f : checks.findings) {
                    msgs.add(f.check + ": " + f.message);
                }
                rows.add(new String[] {token, "failed", hash, Integer.toString(checks.findings.size()), String.join("; ", msgs)});
            } else {
                rows.add(new String[] {token, "passed", hash, "0", "record valid, every check passes"});
            }
        }
        CsvWriter.write(group.resolve(Layout.audit()), COLUMNS, rows);
        for (String[] r : rows) {
            out.println("  step " + r[0] + ": " + r[1] + (r[4].isEmpty() ? "" : " (" + r[4] + ")"));
        }
        out.println("audit " + group.group + " -> " + group.resolve(Layout.audit()));
        return bad ? Cli.FINDINGS : Cli.OK;
    }
}
