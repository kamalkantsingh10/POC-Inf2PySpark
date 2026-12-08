package inf2py.in.kb;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads CSV written under the AD-9 contract (RFC 4180, UTF-8, {@code \n} line ends; a stray {@code \r} outside
 * quotes is ignored). Line breaks inside quoted values are kept exactly.
 */
public final class CsvReader {

    private CsvReader() {
    }

    /** All rows, the header first. */
    public static List<String[]> read(Path file) throws IOException {
        return parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    public static List<String[]> parse(String text) {
        List<String[]> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        boolean pending = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
                continue;
            }
            if (c == '"') {
                quoted = true;
                pending = true;
            } else if (c == ',') {
                row.add(cell.toString());
                cell.setLength(0);
                pending = true;
            } else if (c == '\n') {
                row.add(cell.toString());
                rows.add(row.toArray(new String[0]));
                row = new ArrayList<>();
                cell.setLength(0);
                pending = false;
            } else if (c != '\r') {
                cell.append(c);
                pending = true;
            }
        }
        if (pending || cell.length() > 0) {
            row.add(cell.toString());
            rows.add(row.toArray(new String[0]));
        }
        return rows;
    }
}
