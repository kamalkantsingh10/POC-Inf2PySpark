package inf2py.infa;

import inf2py.core.ColumnDef;
import inf2py.core.Credentials;
import inf2py.core.Kb;
import inf2py.core.Kinds;
import inf2py.core.TableDef;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Reads PowerCenter parameter files ({@code .prm}): {@code [section]} headings and {@code name=value} lines
 * (Story 1.6). Values are kept exactly, except the line ending. A value whose name looks like a credential is
 * withheld (AD-7). Comment lines and lines that are neither a heading nor name=value go to unparsed.csv.
 */
public final class ParameterFiles {

    public static final TableDef PARAMETERS = new TableDef("parameters", TableDef.INFA,
            "Parameters and variables set in the estate's parameter files (.prm), by section.",
            "One name=value line of one section of one parameter file.", List.of("parameter"), List.of(
                    ColumnDef.key("row_id", "The Row identifier: the section and the parameter's name (AD-8)."),
                    ColumnDef.of("parent_id", "Always empty: a parameter file section is not an object of the repository.").references("objects", "row_id"),
                    ColumnDef.of("position", "The line number in the file."),
                    ColumnDef.of("file", "The parameter file's path inside the estate."),
                    ColumnDef.of("section", "The section heading without brackets: Global, or folder, workflow and session names such as SALES.WF:wf_X.ST:s_Y.")
                            .note("Which sessions a section applies to follows PowerCenter's parameter file rules; the section text is kept exactly."),
                    ColumnDef.of("name", "The parameter's or variable's name, such as $$LOAD_DATE or $DBConnection_SRC."),
                    ColumnDef.of("value", "The value exactly as written after the first '=', without the line ending; empty when withheld."),
                    ColumnDef.of("withheld", "true when the value is left empty because the name looks like a credential (AD-7).")));

    private ParameterFiles() {
    }

    public static boolean isParameterFile(String lowerPath) {
        return lowerPath.endsWith(".prm");
    }

    public static void read(Kb kb, String path, byte[] bytes, Map<String, Integer> found, Map<String, Integer> written) {
        if (!kb.has(PARAMETERS.name)) {
            kb.add(PARAMETERS);
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            // Not UTF-8: read each byte as one ISO-8859-1 character, so no byte is lost, and say so.
            text = new String(bytes, StandardCharsets.ISO_8859_1);
            kb.error("not_utf8", path, "", "", "the file is not valid UTF-8; each byte was read as one ISO-8859-1"
                    + " character so nothing is lost, but a person must confirm the file's real encoding");
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1); // a byte-order mark is not part of the first line
        }
        String[] lines = text.split("\n", -1);
        String section = "";
        boolean sawSection = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].endsWith("\r") ? lines[i].substring(0, lines[i].length() - 1) : lines[i];
            String trimmed = line.trim();
            int number = i + 1;
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.startsWith("#") || trimmed.startsWith(";") || trimmed.startsWith("//")) {
                unparsed(kb, path, section, "comment", line);
                continue;
            }
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                section = trimmed.substring(1, trimmed.length() - 1);
                sawSection = true;
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                unparsed(kb, path, section, "text", line);
                continue;
            }
            found.merge("prm parameter", 1, Integer::sum);
            String name = line.substring(0, eq).trim();
            String value = line.substring(eq + 1);
            boolean withheld = Credentials.isCredentialName(name) || Credentials.looksLikeCipher(value);
            String id = Kinds.root(kb.estate, "parameter", section, name).toString();
            kb.table(PARAMETERS.name).row().set("row_id", id).set("position", number).set("file", path)
                    .set("section", section).set("name", name).set("value", withheld ? "" : value)
                    .set("withheld", withheld).add();
            written.merge("prm parameter", 1, Integer::sum);
            if (!sawSection) {
                kb.error("parameter_outside_section", path, "line " + number, id,
                        "a parameter line comes before any [section] heading; PowerCenter does not apply it");
            }
        }
    }

    private static void unparsed(Kb kb, String path, String section, String type, String line) {
        boolean secret = Credentials.isCredentialName(line);
        for (String word : line.split("[\\s=:,;]+")) {
            secret |= Credentials.looksLikeCipher(word);
        }
        String example = secret ? "(withheld)" : line.length() > 200 ? line.substring(0, 200) : line;
        kb.unparsed().row().set("file", path).set("path", "[" + section + "]").set("node_type", type).set("count", 1)
                .set("example", example).add();
    }
}
