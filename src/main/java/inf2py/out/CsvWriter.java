package inf2py.out;

import inf2py.core.Text;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * The one CSV writer (AD-9). Every CSV file a jar writes goes through here.
 *
 * <p>UTF-8 with no byte-order mark; comma delimiter; RFC 4180 quoting with every field in double quotes,
 * header and empty values included; a double quote inside a value doubled and nothing else escaped; {@code \n}
 * after every row, the last included; line breaks inside a value written as they are. Values are written
 * exactly as given: nothing is trimmed or converted. A repeated column name, a row of the wrong width and a
 * null value each raise {@link IllegalArgumentException}.
 */
public final class CsvWriter {

    private CsvWriter() {
    }

    /** Writes the rows in the order given. */
    public static void write(Path file, List<String> header, List<String[]> rows) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, render(header, rows).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Writes rows sorted by the key column (the Row identifier), then cell by cell; with no key column
     * ({@code keyIndex < 0}), cell by cell. Identical rows are all kept.
     */
    public static void writeSorted(Path file, List<String> header, List<String[]> rows, int keyIndex)
            throws IOException {
        List<String[]> sorted = new ArrayList<>(rows);
        sorted.sort(keyIndex < 0 ? Text.ROW_ORDER : Text.byColumn(keyIndex));
        write(file, header, sorted);
    }

    public static String render(List<String> header, List<String[]> rows) {
        if (new HashSet<>(header).size() != header.size()) {
            throw new IllegalArgumentException("duplicate column name in header: " + header);
        }
        StringBuilder out = new StringBuilder();
        appendRow(out, header.toArray(new String[0]), -1, header);
        int index = 0;
        for (String[] row : rows) {
            if (row.length != header.size()) {
                throw new IllegalArgumentException("row " + index + " has " + row.length + " values, expected "
                        + header.size() + " to match header " + header);
            }
            appendRow(out, row, index, header);
            index++;
        }
        return out.toString();
    }

    private static void appendRow(StringBuilder out, String[] row, int index, List<String> header) {
        for (int i = 0; i < row.length; i++) {
            String value = row[i];
            if (value == null) {
                throw new IllegalArgumentException("row " + index + ", column '" + header.get(i)
                        + "': value is null. Write an empty string for a value the source did not have.");
            }
            if (i > 0) {
                out.append(',');
            }
            out.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        out.append('\n');
    }
}
