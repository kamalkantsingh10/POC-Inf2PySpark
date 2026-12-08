package inf2py;

import inf2py.in.kb.CsvReader;
import inf2py.out.CsvWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Story 1.2: the one CSV contract (AD-9). */
public final class CsvTest {

    private static final List<String> HEADER = List.of("row_id", "value");

    public void testQuotingAndLineEnds() {
        String text = CsvWriter.render(HEADER, List.<String[]>of(new String[] {"a", "say \"hi\""},
                new String[] {"b", "line1\nline2"}, new String[] {"c", ""}));
        Check.equal("\"row_id\",\"value\"\n\"a\",\"say \"\"hi\"\"\"\n\"b\",\"line1\nline2\"\n\"c\",\"\"\n", text,
                "every field quoted, quotes doubled, \\n after every row, line breaks inside a value kept");
    }

    public void testNoByteOrderMarkAndUtf8() throws Exception {
        Path file = Paths2.temp("csv").resolve("t.csv");
        CsvWriter.write(file, HEADER, List.<String[]>of(new String[] {"x", "é ü 漢"}));
        byte[] bytes = Files.readAllBytes(file);
        Check.that(bytes[0] == '"', "first byte is a quote, so no byte-order mark");
        Check.contains(new String(bytes, StandardCharsets.UTF_8), "é ü 漢", "UTF-8 kept");
    }

    public void testRefusesBadRows() {
        Check.raises(IllegalArgumentException.class,
                () -> CsvWriter.render(HEADER, List.<String[]>of(new String[] {"only one"})), "wrong width");
        Check.raises(IllegalArgumentException.class,
                () -> CsvWriter.render(HEADER, List.<String[]>of(new String[] {"a", null})), "null value");
        Check.raises(IllegalArgumentException.class,
                () -> CsvWriter.render(List.of("x", "x"), List.of()), "duplicate column name");
    }

    public void testSortedByRowIdentifierInCodePointOrder() throws Exception {
        Path file = Paths2.temp("csv").resolve("t.csv");
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"e::k::b", "1"});
        rows.add(new String[] {"e::k::B", "2"});
        rows.add(new String[] {"e::k::a", "3"});
        rows.add(new String[] {"e::k::é", "4"});
        rows.add(new String[] {"e::k::a", "0"});
        CsvWriter.writeSorted(file, HEADER, rows, 0);
        List<String[]> back = CsvReader.read(file);
        String order = "";
        for (String[] row : back.subList(1, back.size())) {
            order += row[0].substring(6) + row[1] + " ";
        }
        Check.equal("B2 a0 a3 b1 é4 ", order, "sorted by Row identifier by code point, ties by the rest of the row, duplicates kept");
    }

    /** Values that tools and spreadsheets tend to change: leading spaces, formulas, CR LF, quotes, commas. */
    public void testRoundTripKeepsEveryCharacter() {
        List<String[]> rows = new ArrayList<>();
        String[] tricky = {"  leading spaces", "trailing spaces  ", "-1 + 2", "=SUM(A1)", "a,b", "\"quoted\"",
            "cr\r\nlf", "tab\there", "", "\\ back\\slash", "multi\nline\n\n"};
        for (int i = 0; i < tricky.length; i++) {
            rows.add(new String[] {"r" + i, tricky[i]});
        }
        List<String[]> back = CsvReader.parse(CsvWriter.render(HEADER, rows));
        Check.equal(rows.size() + 1, back.size(), "row count");
        for (int i = 0; i < tricky.length; i++) {
            Check.equal(tricky[i], back.get(i + 1)[1], "value " + i + " read back exactly");
        }
    }
}
