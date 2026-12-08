package inf2py.core;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Whether a file holds a quote word for word (D134). A quote is copied by a reader from what a document shows, while
 * the file holds markup, entities and typographic characters, so both sides are brought to the same plain form first:
 * tags become spaces, entities their characters, every kind of space one space, curly quotes straight, every dash a
 * hyphen. Nothing else is forgiven: the words and their order must be the file's.
 */
public final class Quotes {

    private static final Map<String, String> NAMED = Map.ofEntries(
            Map.entry("nbsp", " "), Map.entry("amp", "&"), Map.entry("lt", "<"), Map.entry("gt", ">"), Map.entry("quot", "\""),
            Map.entry("apos", "'"), Map.entry("ndash", "-"), Map.entry("mdash", "-"), Map.entry("minus", "-"),
            Map.entry("lsquo", "'"), Map.entry("rsquo", "'"), Map.entry("ldquo", "\""), Map.entry("rdquo", "\""),
            Map.entry("hellip", "..."), Map.entry("shy", ""), Map.entry("reg", "®"), Map.entry("copy", "©"),
            Map.entry("trade", "™"), Map.entry("bull", "•"), Map.entry("middot", "·"), Map.entry("times", "×"));
    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z]+);");

    private Quotes() {
    }

    /** Whether the file is read as HTML: by its name. */
    public static boolean isHtml(String fileName) {
        return fileName.toLowerCase(Locale.ROOT).matches(".*\\.x?html?$");
    }

    /** True when the quote is not empty and the text holds it, both in plain form. */
    public static boolean holds(String text, boolean html, String quote) {
        String q = plain(quote, false);
        return !q.isEmpty() && plain(text, html).contains(q);
    }

    /** The plain form of a text. */
    public static String plain(String text, boolean html) {
        String s = text;
        if (html) {
            s = s.replaceAll("(?is)<(script|style)\\b.*?</\\1>", " ").replaceAll("(?s)<!--.*?-->", " ").replaceAll("(?s)<[^>]*>", " ");
            Matcher m = ENTITY.matcher(s);
            StringBuilder b = new StringBuilder();
            while (m.find()) {
                String e = m.group(1);
                String to;
                if (e.startsWith("#")) {
                    boolean hex = e.charAt(1) == 'x' || e.charAt(1) == 'X';
                    int code = Integer.parseInt(e.substring(hex ? 2 : 1), hex ? 16 : 10);
                    to = Character.isValidCodePoint(code) ? new String(Character.toChars(code)) : m.group();
                } else {
                    to = NAMED.getOrDefault(e, m.group());
                }
                m.appendReplacement(b, Matcher.quoteReplacement(to));
            }
            m.appendTail(b);
            s = b.toString();
        }
        s = s.replace("­", "").replace("​", "").replace("﻿", "")
                .replaceAll("[\\u2018\\u2019\\u201a\\u2032]", "'").replaceAll("[\\u201c\\u201d\\u201e\\u2033]", "\"")
                .replaceAll("[\\u2010-\\u2015\\u2212]", "-").replace("…", "...")
                .replaceAll("[\\s\\u00a0\\u2000-\\u200a\\u202f\\u3000]+", " ");
        // A reader does not see the space markup leaves before punctuation or inside brackets.
        s = s.replaceAll(" ([,.;:!?)\\]])", "$1").replaceAll("([(\\[]) ", "$1");
        return s.trim();
    }
}
