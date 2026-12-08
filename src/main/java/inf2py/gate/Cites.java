package inf2py.gate;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The citations in a text (AD-13): {@code [kb:<id>]}, {@code [map:<id>]}, {@code [supplied:<path>]},
 * {@code [answer:<output>#Q<n>]}, {@code [ref:<fact id>]}, {@code [finding:F<n>]} (a finding of the handout, D125). Inside a citation {@code ]} is written {@code \]} and
 * {@code \} is written {@code \\}.
 */
public final class Cites {

    public static final List<String> FORMS = List.of("kb", "map", "supplied", "answer", "finding", "evidence");
    private static final Pattern CITATION = Pattern.compile("\\[(kb|map|supplied|answer|finding|evidence):((?:\\\\.|[^\\]\\\\])*)\\]");
    static final Pattern ANSWER = Pattern.compile("([a-z0-9][a-z0-9-]*)#Q(\\d+)");

    /** One citation: its form, its value with escapes undone, and its line. */
    public static final class Cite {
        public final String form;
        public final String value;
        public final int line;
        public final String raw;

        Cite(String form, String value, int line, String raw) {
            this.form = form;
            this.value = value;
            this.line = line;
            this.raw = raw;
        }
    }

    private Cites() {
    }

    public static List<Cite> in(String text) {
        List<Cite> out = new ArrayList<>();
        Matcher m = CITATION.matcher(text);
        int line = 1;
        int last = 0;
        while (m.find()) {
            for (int i = last; i < m.start(); i++) {
                if (text.charAt(i) == '\n') {
                    line++;
                }
            }
            last = m.start();
            out.add(new Cite(m.group(1), unescape(m.group(2)), line, m.group()));
        }
        return out;
    }

    static String unescape(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                out.append(value.charAt(++i));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
