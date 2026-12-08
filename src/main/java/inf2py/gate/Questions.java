package inf2py.gate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Open questions and answers in one shape (conventions, FR-11). In a document, the last section
 * {@code ## Open questions} holds questions; a CSV output keeps them in {@code <output>.questions.md}. Each is
 * {@code ### Q<n>. <question>}, then lines starting {@code Why it matters:}, {@code How to get the answer:} and
 * {@code Answer:} (left empty by the agent). A line {@code No change: Q2, Q5} in the section lists answered questions
 * that changed nothing. Answers live in {@code <output>.answers.md} as {@code ### Q<n>} followed by the answer.
 */
public final class Questions {

    public static final String SECTION = "## Open questions";
    static final Pattern QUESTION = Pattern.compile("^### Q(\\d+)\\.(.*)$");
    static final Pattern ANSWER_HEADING = Pattern.compile("^### Q(\\d+)\\s*$");
    static final Pattern NO_CHANGE = Pattern.compile("^No change:(.*)$");
    static final List<String> LINES = List.of("Why it matters:", "How to get the answer:", "Answer:");

    /** One question as written. */
    public static final class Question {
        public final int number;
        public final String text;
        /** Text written after {@code Answer:} in the document itself (on its line and the lines up to the next heading). */
        public final String inlineAnswer;
        public final int line;

        Question(int number, String text, String inlineAnswer, int line) {
            this.number = number;
            this.text = text;
            this.inlineAnswer = inlineAnswer;
            this.line = line;
        }
    }

    /** What was found in one document or questions file. */
    public static final class Parsed {
        public final List<Question> questions = new ArrayList<>();
        public final List<Integer> noChange = new ArrayList<>();
        /** Each problem with the question shape, with its line number. */
        public final List<String> problems = new ArrayList<>();
    }

    private Questions() {
    }

    /**
     * Parses the questions of a text. With {@code wholeFileIsQuestions} (a {@code .questions.md} file) the whole text
     * is read; otherwise only the {@code ## Open questions} section, which must then be the last section.
     */
    public static Parsed parse(String text, boolean wholeFileIsQuestions) {
        Parsed out = new Parsed();
        String[] lines = text.split("\n", -1);
        int start = 0;
        if (!wholeFileIsQuestions) {
            start = -1;
            for (int i = 0; i < lines.length; i++) {
                if (strip(lines[i]).equals(SECTION)) {
                    if (start >= 0) {
                        out.problems.add("line " + (i + 1) + ": a second '" + SECTION + "' section");
                    }
                    start = i + 1;
                }
            }
            if (start < 0) {
                return out;
            }
            for (int i = start; i < lines.length; i++) {
                if (strip(lines[i]).startsWith("## ")) {
                    out.problems.add("line " + (i + 1) + ": '" + SECTION + "' must be the last section, but '"
                            + strip(lines[i]) + "' follows it");
                    break;
                }
            }
        }
        Map<Integer, Integer> seen = new LinkedHashMap<>();
        for (int i = start; i < lines.length; i++) {
            String line = strip(lines[i]);
            Matcher nc = NO_CHANGE.matcher(line);
            if (nc.matches()) {
                for (String part : nc.group(1).split(",")) {
                    String p = part.trim();
                    if (p.matches("Q\\d+")) {
                        out.noChange.add(Integer.parseInt(p.substring(1)));
                    } else if (!p.isEmpty()) {
                        out.problems.add("line " + (i + 1) + ": 'No change:' lists '" + p + "', not Q<n>");
                    }
                }
                continue;
            }
            if (line.startsWith("### ") && !QUESTION.matcher(line).matches()) {
                out.problems.add("line " + (i + 1) + ": a question heading must be '### Q<n>. <question>', found '" + line + "'");
                continue;
            }
            Matcher q = QUESTION.matcher(line);
            if (!q.matches()) {
                continue;
            }
            int number = Integer.parseInt(q.group(1));
            String questionText = q.group(2).trim();
            if (questionText.isEmpty()) {
                out.problems.add("line " + (i + 1) + ": Q" + number + " has no question text");
            }
            if (seen.containsKey(number)) {
                out.problems.add("line " + (i + 1) + ": Q" + number + " is numbered twice (first at line " + seen.get(number) + ")");
            }
            seen.put(number, i + 1);
            // The three lines follow, in order; the answer is what follows "Answer:" up to the next heading.
            int j = i + 1;
            for (String expected : LINES) {
                while (j < lines.length && strip(lines[j]).isEmpty()) {
                    j++;
                }
                if (j >= lines.length || !strip(lines[j]).startsWith(expected)) {
                    out.problems.add("line " + (i + 1) + ": Q" + number + " needs a line starting '" + expected + "'");
                    break;
                }
                if (!expected.equals("Answer:")) {
                    j++;
                }
            }
            StringBuilder inline = new StringBuilder();
            if (j < lines.length && strip(lines[j]).startsWith("Answer:")) {
                inline.append(strip(lines[j]).substring("Answer:".length()).trim());
                for (int k = j + 1; k < lines.length; k++) {
                    String next = strip(lines[k]);
                    if (next.startsWith("#") || NO_CHANGE.matcher(next).matches()) {
                        break;
                    }
                    if (!next.trim().isEmpty()) {
                        inline.append(inline.length() > 0 ? "\n" : "").append(next.trim());
                    }
                }
            }
            out.questions.add(new Question(number, questionText, inline.toString(), i + 1));
        }
        return out;
    }

    /** The answers of an {@code <output>.answers.md} file: question number to answer text (empty when blank). */
    public static Map<Integer, String> answers(Path file) throws IOException {
        Map<Integer, String> out = new LinkedHashMap<>();
        if (!Files.isRegularFile(file)) {
            return out;
        }
        String[] lines = read(file).split("\n", -1);
        Integer current = null;
        StringBuilder text = new StringBuilder();
        for (String raw : lines) {
            String line = strip(raw);
            Matcher m = ANSWER_HEADING.matcher(line);
            Matcher q = QUESTION.matcher(line);
            if (m.matches() || q.matches()) {
                if (current != null) {
                    out.put(current, text.toString().trim());
                }
                current = Integer.parseInt(m.matches() ? m.group(1) : q.group(1));
                text.setLength(0);
            } else if (current != null) {
                text.append(line).append('\n');
            }
        }
        if (current != null) {
            out.put(current, text.toString().trim());
        }
        return out;
    }

    /** A file's text as UTF-8, with {@code \r\n} read as {@code \n}. */
    public static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static String strip(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }
}
