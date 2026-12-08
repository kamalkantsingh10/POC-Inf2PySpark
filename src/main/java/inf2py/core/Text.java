package inf2py.core;

import java.util.Comparator;

/** Text helpers shared by every jar. */
public final class Text {

    private Text() {
    }

    /** Compares two strings by Unicode code point, so the order does not depend on the platform or locale. */
    public static int compare(String a, String b) {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            int ca = a.codePointAt(i);
            int cb = b.codePointAt(j);
            if (ca != cb) {
                return Integer.compare(ca, cb);
            }
            i += Character.charCount(ca);
            j += Character.charCount(cb);
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }

    /** Orders rows cell by cell, left to right. */
    public static final Comparator<String[]> ROW_ORDER = (x, y) -> {
        for (int k = 0; k < Math.min(x.length, y.length); k++) {
            int c = compare(x[k], y[k]);
            if (c != 0) {
                return c;
            }
        }
        return Integer.compare(x.length, y.length);
    };

    /** Orders rows by one column first, then cell by cell. */
    public static Comparator<String[]> byColumn(int index) {
        return (x, y) -> {
            int c = compare(x[index], y[index]);
            return c != 0 ? c : ROW_ORDER.compare(x, y);
        };
    }
}
