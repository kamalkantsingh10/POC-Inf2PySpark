package inf2py.infa;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The names a PowerCenter expression refers to, for lineage (Story 1.7). String literals and comments are
 * left out; what remains is every identifier, with a prefix kept for :LKP. and :SP. calls. Which of these
 * are ports is decided by the caller against the transformation's own ports, never guessed here.
 */
public final class Expressions {

    private static final Pattern TOKEN = Pattern.compile("(:LKP\\.|:SP\\.|:MCR\\.)?([A-Za-z_$][A-Za-z0-9_$#@]*)",
            Pattern.CASE_INSENSITIVE);

    private Expressions() {
    }

    /** Identifiers in order of first appearance, each once; calls as ":LKP.name" or ":SP.name". */
    public static List<String> references(String expression) {
        String code = stripLiteralsAndComments(expression);
        List<String> out = new ArrayList<>();
        Matcher m = TOKEN.matcher(code);
        while (m.find()) {
            if (m.start() > 0 && Character.isLetterOrDigit(code.charAt(m.start() - 1)) && m.group(1) == null) {
                continue;
            }
            String token = (m.group(1) == null ? "" : m.group(1).toUpperCase(java.util.Locale.ROOT)) + m.group(2);
            if (!out.contains(token)) {
                out.add(token);
            }
        }
        return out;
    }

    static String stripLiteralsAndComments(String text) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\'') {
                int j = i + 1;
                while (j < text.length()) {
                    if (text.charAt(j) == '\'') {
                        if (j + 1 < text.length() && text.charAt(j + 1) == '\'') {
                            j += 2;
                            continue;
                        }
                        break;
                    }
                    j++;
                }
                out.append(' ');
                i = j + 1;
            } else if ((c == '-' && text.startsWith("--", i)) || (c == '/' && text.startsWith("//", i))) {
                int end = text.indexOf('\n', i);
                i = end < 0 ? text.length() : end;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
