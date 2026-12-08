package inf2py.gate;

import inf2py.core.Layout;
import inf2py.core.Cli;
import inf2py.core.Command;
import inf2py.core.UsageException;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * {@code assemble-doc <group folder/output.md>} (FR-11, AD-2, AD-19): joins {@code <output>.parts/*.md} in
 * file-name order into {@code <output>.md}, the same bytes on every operating system ({@code \n} line ends, UTF-8,
 * each part ending with a line end). The first line is the status line: {@code Status: reviewed <yyyy-mm-dd>} when
 * the last row of {@code <output>.review.csv} has kind {@code reviewed} and the record hash of the output's step,
 * otherwise {@code Status: draft, not reviewed}.
 *
 * <p>Open questions are checked for their shape; a malformed one is reported and the exit code is 3. If the existing
 * {@code <output>.md} holds an answer typed after an {@code Answer:} line that {@code <output>.answers.md} does not
 * contain, nothing is written: the question is printed so the answer can be recorded first.
 */
public final class AssembleDocCommand implements Command {

    public static final String DRAFT = "Status: draft, not reviewed";
    private final PrintStream out;

    public AssembleDocCommand() {
        this(new PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, StandardCharsets.UTF_8));
    }

    public AssembleDocCommand(PrintStream out) {
        this.out = out;
    }

    @Override
    public String usage() {
        return "assemble-doc <group folder/output.md>";
    }

    @Override
    public int run(List<String> args) throws UsageException, IOException {
        if (args.size() != 1 || args.get(0).startsWith("--")) {
            throw new UsageException("give the document to write, such as infa/<group>/handout.md");
        }
        Path doc = Paths.get(args.get(0)).toAbsolutePath().normalize();
        String fileName = doc.getFileName() == null ? "" : doc.getFileName().toString();
        if (!fileName.endsWith(".md") || !fileName.substring(0, fileName.length() - 3).matches("[a-z0-9][a-z0-9-]*")) {
            throw new UsageException("the document must be <output>.md, the output name lower-case letters, digits and hyphens");
        }
        String output = fileName.substring(0, fileName.length() - 3);
        Path folder = doc.getParent();
        GroupFolder group = GroupFolder.open(folder.toString());
        Steps.Step step = Steps.ofOutput(output);
        Checks reader = new Checks(group, step == null ? Steps.get("1") : step);
        List<String> parts = reader.parts(output);
        if (parts.isEmpty()) {
            throw new UsageException("no parts: " + Layout.parts(output) + "/ holds no .md file");
        }

        // An answer typed into the assembled document must be recorded before the document is rewritten.
        if (Files.isRegularFile(doc)) {
            Questions.Parsed old = Questions.parse(Questions.read(doc), false);
            Map<Integer, String> answers = Questions.answers(group.resolve(group.answers(output)));
            List<Questions.Question> unrecorded = new ArrayList<>();
            for (Questions.Question q : old.questions) {
                String a = answers.get(q.number);
                if (!q.inlineAnswer.isEmpty() && (a == null || !a.contains(q.inlineAnswer))) {
                    unrecorded.add(q);
                }
            }
            if (!unrecorded.isEmpty()) {
                for (Questions.Question q : unrecorded) {
                    out.println("Q" + q.number + ". " + q.text);
                    out.println("  typed answer: " + q.inlineAnswer.replace("\n", "\n                "));
                }
                out.println("assemble-doc " + output + ": " + unrecorded.size() + " answers are typed in " + fileName
                        + " but not in " + group.answers(output) + "; record them there first. Nothing was written.");
                return Cli.FINDINGS;
            }
        }

        String joined = reader.joinedParts(output);
        // The status line is assemble-doc's alone: a part that starts with one has it removed.
        while (joined.startsWith("Status: ")) {
            int end = joined.indexOf('\n');
            joined = end < 0 ? "" : joined.substring(end + 1);
        }
        String status = status(group, step, output);
        Questions.Parsed parsed = Questions.parse(joined, false);
        Files.write(doc, (status + "\n\n" + joined).getBytes(StandardCharsets.UTF_8));
        for (String p : parsed.problems) {
            out.println("  " + p);
        }
        if (output.equals("handout")) {
            int pairs = SourceToTarget.write(group);
            if (pairs >= 0) {
                out.println("  " + SourceToTarget.FILE + ": " + pairs + " source-to-target rows");
            }
        }
        out.println("assemble-doc " + output + ": " + parts.size() + " parts, " + parsed.questions.size()
                + " open questions, " + parsed.problems.size() + " problems, " + status + " -> " + doc);
        return parsed.problems.isEmpty() ? Cli.OK : Cli.FINDINGS;
    }

    /** The status line (AD-19). The reviewed row's {@code resolution} holds the review's date (decision D80). */
    static String status(GroupFolder group, Steps.Step step, String output) throws IOException {
        if (step == null) {
            return DRAFT;
        }
        List<String[]> review = Checks.body(group.resolve(Layout.review(output)));
        if (review.isEmpty()) {
            return DRAFT;
        }
        String[] last = review.get(review.size() - 1);
        String hash = Records.recordHash(group, step.token);
        if (last.length >= 6 && last[1].equals("reviewed") && !hash.isEmpty() && last[4].equals(hash)
                && Records.check(group, step).isEmpty()) {
            String date = last[5].matches("\\d{4}-\\d{2}-\\d{2}") ? last[5] : Records.gatedOn(group, step.token);
            return "Status: reviewed " + date;
        }
        return DRAFT;
    }
}
